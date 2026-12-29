package org.acme.task.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.acme.task.entity.Task;
import org.acme.task.entity.TaskPriority;
import org.acme.task.entity.TaskStatus;
import org.acme.task.entity.TaskType;

public class TaskResponse {

  private Long taskId;
  private String title;
  private String description;
  private TaskStatus status;
  private Long creatorId;
  private Long assigneeIds[];
  private Long boardIds[];
  private Instant createdAt;
  private LocalDate dueDate;
  private TaskType type;
  private TaskPriority priority;
  private Integer storyPoints;
  private List<String> labels;

  public TaskResponse() {}

  public TaskResponse(
      Long taskId,
      String title,
      String description,
      TaskStatus status,
      Long creatorId,
      Long assigneeIds[],
      Long boardIds[],
      Instant createdAt,
      LocalDate dueDate,
      TaskType type,
      TaskPriority priority,
      Integer storyPoints,
      List<String> labels) {
    this.taskId = taskId;
    this.title = title;
    this.description = description;
    this.status = status;
    this.creatorId = creatorId;
    this.assigneeIds = assigneeIds;
    this.boardIds = boardIds;
    this.createdAt = createdAt;
    this.dueDate = dueDate;
    this.type = type;
    this.priority = priority;
    this.storyPoints = storyPoints;
    this.labels = labels;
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
        task.getDueDate(),
        task.getType(),
        task.getPriority(),
        task.getStoryPoints(),
        task.getLabels().stream().sorted().toList());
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

  public Instant getCreatedAt() {
    return createdAt;
  }

  public TaskType getType() {
    return type;
  }

  public TaskPriority getPriority() {
    return priority;
  }

  public Integer getStoryPoints() {
    return storyPoints;
  }

  public List<String> getLabels() {
    return labels;
  }

  public LocalDate getDueDate() {
    return dueDate;
  }
}
