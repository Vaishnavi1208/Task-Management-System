package org.acme.task.dto;

import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.QueryParam;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Collectors;
import org.acme.task.entity.TaskPriority;
import org.acme.task.entity.TaskStatus;
import org.acme.task.entity.TaskType;

/**
 * Query parameters of the task list. They are read as text, because a value of the wrong type would
 * otherwise be answered with 404 instead of an explanation.
 */
public class TaskSearch {

  public static final int MAX_PAGE_SIZE = 200;

  @QueryParam("page")
  @DefaultValue("0")
  String page;

  @QueryParam("size")
  @DefaultValue("50")
  String size;

  /** Text in the title or description, or a task ID such as #12. */
  @QueryParam("q")
  String text;

  /** A user ID, or "none" for unassigned tasks. */
  @QueryParam("assigneeId")
  String assigneeId;

  @QueryParam("boardId")
  String boardId;

  @QueryParam("status")
  String status;

  @QueryParam("type")
  String type;

  @QueryParam("priority")
  String priority;

  @QueryParam("label")
  String label;

  @QueryParam("due")
  String due;

  /** The day it is for the user, because the server may be in another time zone. */
  @QueryParam("today")
  String today;

  /** False leaves out finished tasks of completed sprints. */
  @QueryParam("archived")
  @DefaultValue("true")
  String archived;

  public int page() {
    return (int) number("page", page, 0, Integer.MAX_VALUE / MAX_PAGE_SIZE);
  }

  public int size() {
    return (int) number("size", size, 1, MAX_PAGE_SIZE);
  }

  public String text() {
    return isEmpty(text) ? null : text.trim();
  }

  public boolean unassigned() {
    return "none".equalsIgnoreCase(assigneeId);
  }

  public Long assigneeId() {
    return isEmpty(assigneeId) || unassigned() ? null : id("assigneeId", assigneeId);
  }

  public Long boardId() {
    return isEmpty(boardId) ? null : id("boardId", boardId);
  }

  public TaskStatus status() {
    return choice("status", status, TaskStatus.class);
  }

  public TaskType type() {
    return choice("type", type, TaskType.class);
  }

  public TaskPriority priority() {
    return choice("priority", priority, TaskPriority.class);
  }

  public String label() {
    return isEmpty(label) ? null : label.trim();
  }

  public DueFilter due() {
    return choice("due", due, DueFilter.class);
  }

  public LocalDate today() {
    if (isEmpty(today)) {
      return LocalDate.now();
    }
    try {
      return LocalDate.parse(today.trim());
    } catch (DateTimeParseException exception) {
      throw new BadRequestException("today must be a date such as 2026-12-31");
    }
  }

  public boolean archived() {
    if (!"true".equalsIgnoreCase(archived) && !"false".equalsIgnoreCase(archived)) {
      throw new BadRequestException("archived must be true or false");
    }
    return Boolean.parseBoolean(archived);
  }

  private static boolean isEmpty(String value) {
    return value == null || value.isBlank();
  }

  private static Long id(String name, String value) {
    return number(name, value, 1, Long.MAX_VALUE);
  }

  private static long number(String name, String value, long min, long max) {
    try {
      long number = Long.parseLong(value.trim());
      if (number >= min && number <= max) {
        return number;
      }
    } catch (NumberFormatException exception) {
      // Answered below, like a number outside the range.
    }
    throw new BadRequestException(name + " must be a number from " + min + " to " + max);
  }

  private static <E extends Enum<E>> E choice(String name, String value, Class<E> type) {
    if (isEmpty(value)) {
      return null;
    }
    try {
      return Enum.valueOf(type, value.trim().toUpperCase(Locale.ROOT));
    } catch (IllegalArgumentException exception) {
      String choices =
          Arrays.stream(type.getEnumConstants()).map(Enum::name).collect(Collectors.joining(", "));
      throw new BadRequestException(name + " must be one of " + choices);
    }
  }
}
