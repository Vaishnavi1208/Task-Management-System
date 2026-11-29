package org.acme.sprint.service;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.BadRequestException;
import java.util.List;
import java.util.Optional;
import org.acme.sprint.dto.SprintDto;
import org.acme.sprint.entity.Sprint;
import org.acme.sprint.repository.SprintRepository;

@ApplicationScoped
public class SprintService {

  private final SprintRepository sprintRepository;

  public SprintService(SprintRepository sprintRepository) {
    this.sprintRepository = sprintRepository;
  }

  @Transactional
  public Sprint createSprint(SprintDto request) {
    validateDates(request);
    Sprint sprint =
        new Sprint(
            request.getName(), request.getGoal(), request.getStartDate(), request.getEndDate());
    if (request.getStatus() != null) {
      sprint.setStatus(request.getStatus());
    }
    sprintRepository.save(sprint);
    return sprint;
  }

  @Transactional
  public List<Sprint> getAllSprints() {
    return sprintRepository.findAll();
  }

  @Transactional
  public Sprint getSprintById(Long sprintId) {
    return sprintRepository.findById(sprintId);
  }

  @Transactional
  public Optional<Sprint> updateSprint(Long sprintId, SprintDto request) {
    validateDates(request);
    Sprint sprint = sprintRepository.findById(sprintId);
    if (sprint == null) {
      return Optional.empty();
    }

    sprint.setName(request.getName());
    sprint.setGoal(request.getGoal());
    sprint.setStartDate(request.getStartDate());
    sprint.setEndDate(request.getEndDate());
    sprint.setStatus(request.getStatus());
    return Optional.of(sprint);
  }

  @Transactional
  public Optional<Sprint> partiallyUpdateSprint(Long sprintId, SprintDto request) {
    if (request == null) {
      throw new BadRequestException("Sprint data is required");
    }
    Sprint sprint = sprintRepository.findById(sprintId);
    if (sprint == null) {
      return Optional.empty();
    }

    validateDates(
        request.getStartDate() == null ? sprint.getStartDate() : request.getStartDate(),
        request.getEndDate() == null ? sprint.getEndDate() : request.getEndDate());

    if (request.getName() != null) {
      sprint.setName(request.getName());
    }
    if (request.getGoal() != null) {
      sprint.setGoal(request.getGoal());
    }
    if (request.getStartDate() != null) {
      sprint.setStartDate(request.getStartDate());
    }
    if (request.getEndDate() != null) {
      sprint.setEndDate(request.getEndDate());
    }
    if (request.getStatus() != null) {
      sprint.setStatus(request.getStatus());
    }
    return Optional.of(sprint);
  }

  @Transactional
  public boolean deleteSprint(Long sprintId) {
    Sprint sprint = sprintRepository.findById(sprintId);
    if (sprint == null) {
      return false;
    }

    sprintRepository.delete(sprint);
    return true;
  }

  private void validateDates(SprintDto request) {
    if (request == null) {
      throw new BadRequestException("Sprint data is required");
    }
    validateDates(request.getStartDate(), request.getEndDate());
  }

  private void validateDates(java.time.LocalDate startDate, java.time.LocalDate endDate) {
    if (startDate != null && endDate != null && endDate.isBefore(startDate)) {
      throw new BadRequestException("Sprint end date must not be before start date");
    }
  }
}
