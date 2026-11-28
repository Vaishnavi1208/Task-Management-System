package org.acme.board.service;

import org.acme.board.entity.Backlog;
import org.acme.board.repository.BacklogRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;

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
}
