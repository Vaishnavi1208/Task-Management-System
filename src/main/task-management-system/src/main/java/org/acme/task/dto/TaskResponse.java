package org.acme.task.dto;

import java.time.LocalDateTime;

import org.acme.task.entity.Task;
import org.acme.task.entity.TaskStatus;

public class TaskResponse {

  private Long taskId;
  private String title;
  private String description;
  private TaskStatus status;
  private Long creatorId;
  private Long assigneeIds[];
  private Long boardIds[];
  private LocalDateTime createdAt;
  private LocalDateTime dueDate;

  public TaskResponse() {}

  public TaskResponse(
      Long taskId,
      String title,
      String description,
      TaskStatus status,
      Long creatorId,
      Long assigneeIds[],
      Long boardIds[],
      LocalDateTime createdAt,
      LocalDateTime dueDate) {
    this.taskId = taskId;
    this.title = title;
    this.description = description;
    this.status = status;
    this.creatorId = creatorId;
    this.assigneeIds = assigneeIds;
    this.boardIds = boardIds;
    this.createdAt = createdAt;
    this.dueDate = dueDate;
  }

  public static TaskResponse from(Task task) {
    Long assigneeIds[] =
        task.getAssignees().stream().map(user -> user.getUserId()).toArray(Long[]::new);
    Long boardIds[] =
        task.getBoards().stream().map(board -> board.getBoardId()).toArray(Long[]::new);
    return new TaskResponse(
        task.getTaskId(),
        task.getTitle(),
        task.getDescription(),
        task.getStatus(),
        task.getCreator().getUserId(),
        assigneeIds,
        boardIds,
        task.getCreatedAt(),
        task.getDueDate());
  }

  public Long getTaskId() {
    return taskId;
  }

  public String getTitle() {
    return title;
  }

  public String getDescription() {
    return description;
  }

  public TaskStatus getStatus() {
    return status;
  }

  public Long getCreatorId() {
    return creatorId;
  }

  public Long[] getAssigneeIds() {
    return assigneeIds;
  }

  public Long[] getBoardIds() {
    return boardIds;
  }

  public LocalDateTime getCreatedAt() {
    return createdAt;
  }

  public LocalDateTime getDueDate() {
    return dueDate;
  }
}
