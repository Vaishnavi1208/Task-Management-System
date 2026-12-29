package org.acme.sprint.dto;

public class CompleteSprintRequest {
  private Long moveTo;

  /** The sprint that takes over unfinished tasks. They return to their backlog when it is null. */
  public Long getMoveTo() {
    return moveTo;
  }

  public void setMoveTo(Long moveTo) {
    this.moveTo = moveTo;
  }
}
