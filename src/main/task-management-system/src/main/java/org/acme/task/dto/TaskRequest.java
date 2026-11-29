package org.acme.task.dto;

import java.time.LocalDateTime;
import org.acme.task.entity.TaskStatus;

public class TaskRequest {
  private String title;
  private String description;
  private TaskStatus status;
  private Long creatorId;
  private Long assigneeIds[];
  private Long boardIds[];
  private LocalDateTime dueDate;

  public String getTitle() {
    return title;
  }

  public void setTitle(String title) {
    this.title = title;
  }

  public String getDescription() {
    return description;
  }

  public void setDescription(String description) {
    this.description = description;
  }

  public TaskStatus getStatus() {
    return status;
  }

  public void setStatus(TaskStatus status) {
    this.status = status;
  }

  public Long getCreatorId() {
    return creatorId;
  }

  public void setCreatorId(Long creatorId) {
    this.creatorId = creatorId;
  }

  public Long[] getAssigneeIds() {
    return assigneeIds;
  }

  public void setAssigneeIds(Long assigneeIds[]) {
    this.assigneeIds = assigneeIds;
  }

  public Long[] getBoardIds() {
    return boardIds;
  }

  public void setBoardIds(Long boardIds[]) {
    this.boardIds = boardIds;
  }

  public LocalDateTime getDueDate() {
    return dueDate;
  }

  public void setDueDate(LocalDateTime dueDate) {
    this.dueDate = dueDate;
  }
}
