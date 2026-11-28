package org.acme.board.repository;


import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;

import org.acme.board.entity.Backlog;

@ApplicationScoped
public class BacklogRepository {

    @Inject
    EntityManager entityManager;
    
    public void save(Backlog backlog) {
        // Logic to save the backlog to the database
        entityManager.persist(backlog);

    }
}
