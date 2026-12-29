package org.acme.sprint.dto;

import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import org.acme.sprint.entity.SprintStatus;

public class SprintDto {
  private Long sprintId;

  @Size(max = 255, message = "must not be longer than {max} characters")
  private String name;

  @Size(max = 255, message = "must not be longer than {max} characters")
  private String goal;

  private LocalDate startDate;
  private LocalDate endDate;
  private SprintStatus status;

  public SprintDto() {}

  public SprintDto(
      Long sprintId,
      String name,
      String goal,
      LocalDate startDate,
      LocalDate endDate,
      SprintStatus status) {
    this.sprintId = sprintId;
    this.name = name;
    this.goal = goal;
    this.startDate = startDate;
    this.endDate = endDate;
    this.status = status;
  }

  public Long getSprintId() {
    return sprintId;
  }

  public void setSprintId(Long sprintId) {
    this.sprintId = sprintId;
  }

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public String getGoal() {
    return goal;
  }

  public void setGoal(String goal) {
    this.goal = goal;
  }

  public LocalDate getStartDate() {
    return startDate;
  }

  public void setStartDate(LocalDate startDate) {
    this.startDate = startDate;
  }

  public LocalDate getEndDate() {
    return endDate;
  }

  public void setEndDate(LocalDate endDate) {
    this.endDate = endDate;
  }

  public SprintStatus getStatus() {
    return status;
  }

  public void setStatus(SprintStatus status) {
    this.status = status;
  }
}
