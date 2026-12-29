package org.acme.task.repository;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.acme.board.entity.Board;
import org.acme.sprint.entity.SprintStatus;
import org.acme.task.dto.TaskSearch;
import org.acme.task.entity.Task;
import org.acme.task.entity.TaskStatus;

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

  public Task findById(Long taskId) {
    return entityManager.find(Task.class, taskId);
  }

  /** One page of the matching tasks, oldest first. */
  public List<Task> search(TaskSearch search) {
    // Finds the IDs first: assignees and boards load by repeating the query they belong to, and
    // that repetition would ignore the page limits.
    List<Long> ids =
        createSearch("SELECT t.taskId", " ORDER BY t.taskId", Long.class, search)
            .setFirstResult(search.page() * search.size())
            .setMaxResults(search.size())
            .getResultList();
    if (ids.isEmpty()) {
      return List.of();
    }
    return entityManager
        .createQuery("SELECT t FROM Task t WHERE t.taskId IN :ids ORDER BY t.taskId", Task.class)
        .setParameter("ids", ids)
        .getResultList();
  }

  public long count(TaskSearch search) {
    return createSearch("SELECT COUNT(t)", "", Long.class, search).getSingleResult();
  }

  public List<String> findLabels() {
    return entityManager
        .createQuery("SELECT DISTINCT l FROM Task t JOIN t.labels l ORDER BY l", String.class)
        .getResultList();
  }

  public Map<TaskStatus, Long> countByStatus() {
    return entityManager
        .createQuery("SELECT t.status, COUNT(t) FROM Task t GROUP BY t.status", Object[].class)
        .getResultStream()
        .collect(Collectors.toMap(row -> (TaskStatus) row[0], row -> (Long) row[1]));
  }

  public Map<Long, Long> countByBoard() {
    return entityManager
        .createQuery(
            "SELECT b.boardId, COUNT(t) FROM Task t JOIN t.boards b GROUP BY b.boardId",
            Object[].class)
        .getResultStream()
        .collect(Collectors.toMap(row -> (Long) row[0], row -> (Long) row[1]));
  }

  private <T> TypedQuery<T> createSearch(
      String select, String order, Class<T> resultType, TaskSearch search) {
    LocalDate today = search.today();
    List<String> conditions = new ArrayList<>();
    Map<String, Object> parameters = new HashMap<>();
    if (search.text() != null) {
      String condition =
          "LOWER(t.title) LIKE :text ESCAPE '!' OR LOWER(t.description) LIKE :text ESCAPE '!'";
      parameters.put("text", "%" + escapeLike(search.text().toLowerCase(Locale.ROOT)) + "%");
      if (search.text().matches("#?\\d{1,18}")) {
        condition += " OR t.taskId = :id";
        parameters.put("id", Long.valueOf(search.text().replace("#", "")));
      }
      conditions.add("(" + condition + ")");
    }
    if (search.unassigned()) {
      conditions.add("t.assignees IS EMPTY");
    }
    if (search.assigneeId() != null) {
      conditions.add("EXISTS (SELECT 1 FROM t.assignees a WHERE a.userId = :assigneeId)");
      parameters.put("assigneeId", search.assigneeId());
    }
    if (search.boardId() != null) {
      conditions.add("EXISTS (SELECT 1 FROM t.boards b WHERE b.boardId = :boardId)");
      parameters.put("boardId", search.boardId());
    }
    if (search.status() != null) {
      conditions.add("t.status = :status");
      parameters.put("status", search.status());
    }
    if (search.type() != null) {
      conditions.add("t.type = :type");
      parameters.put("type", search.type());
    }
    if (search.priority() != null) {
      conditions.add("t.priority = :priority");
      parameters.put("priority", search.priority());
    }
    if (search.label() != null) {
      conditions.add(":label MEMBER OF t.labels");
      parameters.put("label", search.label().toLowerCase(Locale.ROOT));
    }
    if (!search.archived()) {
      conditions.add(
          "(t.status <> :done OR NOT EXISTS ("
              + "SELECT 1 FROM Sprint s JOIN s.tasks st "
              + "WHERE st.taskId = t.taskId AND s.status = :completed))");
      parameters.put("done", TaskStatus.DONE);
      parameters.put("completed", SprintStatus.COMPLETED);
    }
    switch (search.due()) {
      case null -> {}
      case OVERDUE -> {
        conditions.add("t.dueDate < :today AND t.status <> :done");
        parameters.put("today", today);
        parameters.put("done", TaskStatus.DONE);
      }
      case WEEK -> {
        conditions.add("t.dueDate BETWEEN :today AND :weekAhead");
        parameters.put("today", today);
        parameters.put("weekAhead", today.plusDays(7));
      }
      case NONE -> conditions.add("t.dueDate IS NULL");
    }
    String where = conditions.isEmpty() ? "" : " WHERE " + String.join(" AND ", conditions);
    TypedQuery<T> query =
        entityManager.createQuery(select + " FROM Task t" + where + order, resultType);
    parameters.forEach(query::setParameter);
    return query;
  }

  private String escapeLike(String text) {
    return text.replace("!", "!!").replace("%", "!%").replace("_", "!_");
  }

  public void delete(Task task) {
    entityManager.remove(task);
  }
}
