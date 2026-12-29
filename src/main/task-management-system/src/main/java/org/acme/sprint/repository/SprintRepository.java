package org.acme.sprint.repository;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.acme.sprint.entity.Sprint;

@ApplicationScoped
public class SprintRepository {

  private static final String WITHOUT_BACKLOG =
      " AND NOT EXISTS (SELECT 1 FROM public.boards_tasks other "
          + "JOIN public.backlogs b ON b.board_id = other.boards_board_id "
          + "WHERE other.tasks_taskid = t.taskid)";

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

  /** Keeps others from adding tasks to these sprints until the transaction ends. */
  public void lock(Set<Long> sprintIds) {
    entityManager
        .createNativeQuery(
            "SELECT board_id FROM public.boards WHERE board_id IN (:ids) "
                + "ORDER BY board_id FOR UPDATE",
            Long.class)
        .setParameter("ids", sprintIds)
        .getResultList();
  }

  /** Whether the sprint has tasks to move that are in no backlog. */
  public boolean hasTasksWithoutBacklog(Long sprintId, boolean onlyUnfinished) {
    return !entityManager
        .createNativeQuery(
            "SELECT t.taskid " + tasksOf(onlyUnfinished) + WITHOUT_BACKLOG + " LIMIT 1", Long.class)
        .setParameter("sprintId", sprintId)
        .getResultList()
        .isEmpty();
  }

  public Optional<Long> findFirstBacklogId() {
    return entityManager
        .createQuery("SELECT b.boardId FROM Backlog b ORDER BY b.boardId", Long.class)
        .setMaxResults(1)
        .getResultStream()
        .findFirst();
  }

  public void addTasksWithoutBacklogTo(Long backlogId, Long sprintId, boolean onlyUnfinished) {
    entityManager
        .createNativeQuery(
            "INSERT INTO public.boards_tasks (boards_board_id, tasks_taskid) "
                + "SELECT :backlogId, t.taskid "
                + tasksOf(onlyUnfinished)
                + WITHOUT_BACKLOG)
        .setParameter("backlogId", backlogId)
        .setParameter("sprintId", sprintId)
        .executeUpdate();
  }

  public void addUnfinishedTasksTo(Long targetId, Long sprintId) {
    entityManager
        .createNativeQuery(
            "INSERT INTO public.boards_tasks (boards_board_id, tasks_taskid) "
                + "SELECT :targetId, t.taskid "
                + tasksOf(true)
                + " ON CONFLICT DO NOTHING")
        .setParameter("targetId", targetId)
        .setParameter("sprintId", sprintId)
        .executeUpdate();
  }

  public void removeTasks(Long sprintId, boolean onlyUnfinished) {
    entityManager
        .createNativeQuery(
            "DELETE FROM public.boards_tasks WHERE boards_board_id = :sprintId "
                + "AND tasks_taskid IN (SELECT t.taskid "
                + tasksOf(onlyUnfinished)
                + ")")
        .setParameter("sprintId", sprintId)
        .executeUpdate();
  }

  public void delete(Sprint sprint) {
    entityManager.remove(sprint);
  }

  private static String tasksOf(boolean onlyUnfinished) {
    return "FROM public.tasks t JOIN public.boards_tasks bt ON bt.tasks_taskid = t.taskid "
        + "WHERE bt.boards_board_id = :sprintId"
        + (onlyUnfinished ? " AND t.status <> 'DONE'" : "");
  }
}
