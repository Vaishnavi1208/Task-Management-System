package org.acme.task.dto;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import org.acme.task.entity.TaskStatus;

public class TaskPatchRequest {
  @Size(max = 255, message = "must not be longer than {max} characters")
  private String title;

  private boolean titlePresent;

  @Size(max = 10_000, message = "must not be longer than {max} characters")
  private String description;

  private boolean descriptionPresent;
  private TaskStatus status;
  private boolean statusPresent;
  private Long[] assigneeIds;
  private boolean assigneeIdsPresent;
  private Long[] boardIds;
  private boolean boardIdsPresent;
  private LocalDateTime dueDate;
  private boolean dueDatePresent;

  public String getTitle() {
    return title;
  }

  @JsonSetter(value = "title", nulls = Nulls.SET)
  public void setTitle(String title) {
    this.title = title;
    this.titlePresent = true;
  }

  public boolean isTitlePresent() {
    return titlePresent;
  }

  public String getDescription() {
    return description;
  }

  @JsonSetter(value = "description", nulls = Nulls.SET)
  public void setDescription(String description) {
    this.description = description;
    this.descriptionPresent = true;
  }

  public boolean isDescriptionPresent() {
    return descriptionPresent;
  }

  public TaskStatus getStatus() {
    return status;
  }

  @JsonSetter(value = "status", nulls = Nulls.SET)
  public void setStatus(TaskStatus status) {
    this.status = status;
    this.statusPresent = true;
  }

  public boolean isStatusPresent() {
    return statusPresent;
  }

  public Long[] getAssigneeIds() {
    return assigneeIds;
  }

  @JsonSetter(value = "assigneeIds", nulls = Nulls.SET)
  public void setAssigneeIds(Long[] assigneeIds) {
    this.assigneeIds = assigneeIds;
    this.assigneeIdsPresent = true;
  }

  public boolean isAssigneeIdsPresent() {
    return assigneeIdsPresent;
  }

  public Long[] getBoardIds() {
    return boardIds;
  }

  @JsonSetter(value = "boardIds", nulls = Nulls.SET)
  public void setBoardIds(Long[] boardIds) {
    this.boardIds = boardIds;
    this.boardIdsPresent = true;
  }

  public boolean isBoardIdsPresent() {
    return boardIdsPresent;
  }

  public LocalDateTime getDueDate() {
    return dueDate;
  }

  @JsonSetter(value = "dueDate", nulls = Nulls.SET)
  public void setDueDate(LocalDateTime dueDate) {
    this.dueDate = dueDate;
    this.dueDatePresent = true;
  }

  public boolean isDueDatePresent() {
    return dueDatePresent;
  }
}
