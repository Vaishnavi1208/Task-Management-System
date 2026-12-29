package org.acme.task.dto;

import java.util.Map;
import org.acme.task.entity.TaskStatus;

/** Numbers of tasks. Statuses and boards without tasks are left out. */
public class TaskSummary {
  private final Map<TaskStatus, Long> byStatus;
  private final Map<Long, Long> byBoard;

  public TaskSummary(Map<TaskStatus, Long> byStatus, Map<Long, Long> byBoard) {
    this.byStatus = byStatus;
    this.byBoard = byBoard;
  }

  public Map<TaskStatus, Long> getByStatus() {
    return byStatus;
  }

  public Map<Long, Long> getByBoard() {
    return byBoard;
  }
}
