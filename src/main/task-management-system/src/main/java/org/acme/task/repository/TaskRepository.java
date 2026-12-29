package org.acme.task.repository;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.acme.board.entity.Board;
import org.acme.task.entity.Task;

@ApplicationScoped
public class TaskRepository {

  @Inject EntityManager entityManager;

  public void save(Task task) {
    entityManager.persist(task);
  }

  public Board findBoardById(Long boardId) {
    return entityManager.find(Board.class, boardId);
  }

  public Set<Board> findBoardsByIds(Set<Long> boardIds) {
    if (boardIds.isEmpty()) {
      return Set.of();
    }
    return new HashSet<>(
        entityManager
            .createQuery("SELECT b FROM Board b WHERE b.boardId IN :boardIds", Board.class)
            .setParameter("boardIds", boardIds)
            .getResultList());
  }

  public List<Task> findAllByBoardId(Long boardId) {
    return entityManager
        .createQuery(
            "SELECT DISTINCT t FROM Task t JOIN t.boards b WHERE b.boardId = :boardId", Task.class)
        .setParameter("boardId", boardId)
        .getResultList();
  }

  public List<Task> findAllByAssigneeId(Long assigneeId) {
    return entityManager
        .createQuery(
            "SELECT DISTINCT t FROM Task t JOIN t.assignees a WHERE a.userId = :assigneeId",
            Task.class)
        .setParameter("assigneeId", assigneeId)
        .getResultList();
  }

  public Task findById(Long taskId) {
    return entityManager.find(Task.class, taskId);
  }

  public List<Task> findAll() {
    return entityManager.createQuery("SELECT t FROM Task t", Task.class).getResultList();
  }

  public void delete(Task task) {
    entityManager.remove(task);
  }
}
