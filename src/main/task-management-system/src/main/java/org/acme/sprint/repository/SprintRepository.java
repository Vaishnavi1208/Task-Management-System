package org.acme.sprint.repository;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.util.List;
import org.acme.sprint.entity.Sprint;

@ApplicationScoped
public class SprintRepository {

  @Inject EntityManager entityManager;

  public void save(Sprint sprint) {
    entityManager.persist(sprint);
  }

  public List<Sprint> findAll() {
    return entityManager.createQuery("SELECT s FROM Sprint s", Sprint.class).getResultList();
  }

  public Sprint findById(Long sprintId) {
    return entityManager.find(Sprint.class, sprintId);
  }

  public void delete(Sprint sprint) {
    entityManager
        .createNativeQuery("DELETE FROM public.boards_tasks WHERE boards_board_id = :boardId")
        .setParameter("boardId", sprint.getBoardId())
        .executeUpdate();
    entityManager.remove(sprint);
  }
}
