package org.acme.task.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.Set;
import org.acme.task.entity.TaskPriority;
import org.acme.task.entity.TaskStatus;
import org.acme.task.entity.TaskType;

public class TaskRequest {
  @Size(max = 255, message = "must not be longer than {max} characters")
  private String title;

  @Size(max = 10_000, message = "must not be longer than {max} characters")
  private String description;

  private TaskStatus status;
  private Long creatorId;
  private Long assigneeIds[];
  private Long boardIds[];
  private LocalDate dueDate;
  private TaskType type;
  private TaskPriority priority;

  @Min(value = 0, message = "must not be less than {value}")
  @Max(value = 100, message = "must not be more than {value}")
  private Integer storyPoints;

  private Set<String> labels;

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

  public TaskType getType() {
    return type;
  }

  public void setType(TaskType type) {
    this.type = type;
  }

  public TaskPriority getPriority() {
    return priority;
  }

  public void setPriority(TaskPriority priority) {
    this.priority = priority;
  }

  public Integer getStoryPoints() {
    return storyPoints;
  }

  public void setStoryPoints(Integer storyPoints) {
    this.storyPoints = storyPoints;
  }

  public Set<String> getLabels() {
    return labels;
  }

  public void setLabels(Set<String> labels) {
    this.labels = labels;
  }

  public LocalDate getDueDate() {
    return dueDate;
  }

  public void setDueDate(LocalDate dueDate) {
    this.dueDate = dueDate;
  }
}
