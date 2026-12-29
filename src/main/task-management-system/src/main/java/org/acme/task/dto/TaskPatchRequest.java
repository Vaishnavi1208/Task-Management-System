package org.acme.task.dto;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.Set;
import org.acme.task.entity.TaskPriority;
import org.acme.task.entity.TaskStatus;
import org.acme.task.entity.TaskType;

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
  private LocalDate dueDate;
  private boolean dueDatePresent;
  private TaskType type;
  private boolean typePresent;
  private TaskPriority priority;
  private boolean priorityPresent;

  @Min(value = 0, message = "must not be less than {value}")
  @Max(value = 100, message = "must not be more than {value}")
  private Integer storyPoints;

  private boolean storyPointsPresent;
  private Set<String> labels;
  private boolean labelsPresent;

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

  public TaskType getType() {
    return type;
  }

  @JsonSetter(value = "type", nulls = Nulls.SET)
  public void setType(TaskType type) {
    this.type = type;
    this.typePresent = true;
  }

  public boolean isTypePresent() {
    return typePresent;
  }

  public TaskPriority getPriority() {
    return priority;
  }

  @JsonSetter(value = "priority", nulls = Nulls.SET)
  public void setPriority(TaskPriority priority) {
    this.priority = priority;
    this.priorityPresent = true;
  }

  public boolean isPriorityPresent() {
    return priorityPresent;
  }

  public Integer getStoryPoints() {
    return storyPoints;
  }

  @JsonSetter(value = "storyPoints", nulls = Nulls.SET)
  public void setStoryPoints(Integer storyPoints) {
    this.storyPoints = storyPoints;
    this.storyPointsPresent = true;
  }

  public boolean isStoryPointsPresent() {
    return storyPointsPresent;
  }

  public Set<String> getLabels() {
    return labels;
  }

  @JsonSetter(value = "labels", nulls = Nulls.SET)
  public void setLabels(Set<String> labels) {
    this.labels = labels;
    this.labelsPresent = true;
  }

  public boolean isLabelsPresent() {
    return labelsPresent;
  }

  public LocalDate getDueDate() {
    return dueDate;
  }

  @JsonSetter(value = "dueDate", nulls = Nulls.SET)
  public void setDueDate(LocalDate dueDate) {
    this.dueDate = dueDate;
    this.dueDatePresent = true;
  }

  public boolean isDueDatePresent() {
    return dueDatePresent;
  }
}
