package org.acme.board.service;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import java.util.List;
import java.util.Optional;
import org.acme.board.dto.BacklogDto;
import org.acme.board.entity.Backlog;
import org.acme.board.repository.BacklogRepository;

@ApplicationScoped
public class BacklogService {

  private final BacklogRepository backlogRepository;

  public BacklogService(BacklogRepository backlogRepository) {
    this.backlogRepository = backlogRepository;
  }

  @Transactional
  public void createBacklog(String name) {
    Backlog backlog = new Backlog(name);
    backlogRepository.save(backlog);
  }

  @Transactional
  public List<Backlog> getAllBacklogs() {
    return backlogRepository.findAll();
  }

  @Transactional
  public Backlog getBacklogById(Long backlogId) {
    return backlogRepository.findById(backlogId);
  }

  @Transactional
  public Optional<Backlog> updateBacklog(Long backlogId, BacklogDto request) {
    Backlog existingBacklog = backlogRepository.findById(backlogId);
    if (existingBacklog == null) {
      return Optional.empty();
    }
    request.setBoardId(backlogId);
    existingBacklog.setName(request.getName());
    return Optional.of(existingBacklog);
  }

  @Transactional
  public Optional<Backlog> partiallyUpdateBacklog(Long backlogId, BacklogDto request) {
    Backlog existingBacklog = backlogRepository.findById(backlogId);
    if (existingBacklog == null) {
      return Optional.empty();
    }
    if (request.getName() != null && !request.getName().isBlank()) {
      existingBacklog.setName(request.getName());
    }
    return Optional.of(existingBacklog);
  }

  @Transactional
  public boolean deleteBacklog(Long backlogId) {
    Backlog existingBacklog = backlogRepository.findById(backlogId);
    if (existingBacklog == null) {
      return false;
    }

    backlogRepository.delete(existingBacklog);
    return true;
  }
}
