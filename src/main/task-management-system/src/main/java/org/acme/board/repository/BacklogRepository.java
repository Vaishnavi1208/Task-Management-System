package org.acme.board.repository;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.util.List;
import org.acme.board.entity.Backlog;

@ApplicationScoped
public class BacklogRepository {

  @Inject EntityManager entityManager;

  public void save(Backlog backlog) {
    // Logic to save the backlog to the database
    entityManager.persist(backlog);
  }

  public List<Backlog> findAll() {
    return entityManager.createQuery("SELECT b FROM Backlog b", Backlog.class).getResultList();
  }

  public Backlog findById(Long backlogId) {
    return entityManager.find(Backlog.class, backlogId);
  }

  public void delete(Backlog backlog) {
    entityManager.remove(backlog);
  }
}
