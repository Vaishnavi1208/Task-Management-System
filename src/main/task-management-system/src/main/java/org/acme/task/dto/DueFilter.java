package org.acme.task.dto;

public enum DueFilter {
  /** Past the due date and not done. */
  OVERDUE,
  /** Due within the next seven days. */
  WEEK,
  /** Without a due date. */
  NONE
}
