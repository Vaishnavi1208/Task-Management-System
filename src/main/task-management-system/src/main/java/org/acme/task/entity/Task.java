package org.acme.task.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.acme.board.entity.Board;
import org.acme.comments.entity.Comment;
import org.acme.users.entity.User;
import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;

@Entity
@Table(name = "tasks", schema = "public")
public class Task {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long taskId;

  private String title;

  @Column(length = 10_000)
  private String description;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private TaskStatus status = TaskStatus.NEW;

  // Task owns the relationship, so that moving a task does not load every task of the board.
  @ManyToMany(fetch = FetchType.LAZY)
  @Fetch(FetchMode.SUBSELECT)
  @JoinTable(
      name = "boards_tasks",
      joinColumns = @JoinColumn(name = "tasks_taskid"),
      inverseJoinColumns = @JoinColumn(name = "boards_board_id"),
      indexes = @Index(name = "idx_boards_tasks_task", columnList = "tasks_taskid"))
  private Set<Board> boards = new HashSet<>();

  @ManyToMany(fetch = FetchType.LAZY)
  @Fetch(FetchMode.SUBSELECT)
  @JoinTable(
      name = "task_assignees",
      joinColumns = @JoinColumn(name = "task_id"),
      inverseJoinColumns = @JoinColumn(name = "user_id"),
      indexes = @Index(name = "idx_task_assignees_user", columnList = "user_id"))
  private Set<User> assignees = new HashSet<>();

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "creator_id", nullable = false)
  private User creator;

  @OneToMany(mappedBy = "task", fetch = FetchType.LAZY, cascade = CascadeType.ALL)
  private List<Comment> comments = new ArrayList<>();

  @Column(nullable = false, updatable = false)
  private Instant createdAt;

  private Instant updatedAt;

  private LocalDate dueDate;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private TaskType type = TaskType.TASK;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private TaskPriority priority = TaskPriority.MEDIUM;

  private Integer storyPoints;

  @ElementCollection
  @Fetch(FetchMode.SUBSELECT)
  @CollectionTable(
      name = "task_labels",
      schema = "public",
      joinColumns = @JoinColumn(name = "task_id"),
      indexes = @Index(name = "idx_task_labels_label", columnList = "label"))
  @Column(name = "label", nullable = false, length = 50)
  private Set<String> labels = new HashSet<>();

  // Constructors
  public Task() {}

  public Task(
      String title,
      String description,
      TaskStatus status,
      Set<User> assignees,
      User creator,
      Instant createdAt,
      Instant updatedAt,
      LocalDate dueDate) {
    this.title = title;
    this.description = description;
    this.status = Objects.requireNonNull(status, "status");
    this.assignees = assignees;
    this.creator = creator;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
    this.dueDate = dueDate;
  }

  // Getters and Setters
  public Long getTaskId() {
    return taskId;
  }

  public void setTaskId(Long taskId) {
    this.taskId = taskId;
  }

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
    this.status = Objects.requireNonNull(status, "status");
  }

  public Set<Board> getBoards() {
    return boards;
  }

  public Set<User> getAssignees() {
    return assignees;
  }

  public void setAssignees(Set<User> assignees) {
    this.assignees = assignees;
  }

  public User getCreator() {
    return creator;
  }

  public void setCreator(User creator) {
    this.creator = creator;
  }

  public List<Comment> getComments() {
    return comments;
  }

  public void setComments(List<Comment> comments) {
    this.comments = comments;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public void setCreatedAt(Instant createdAt) {
    this.createdAt = createdAt;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public void setUpdatedAt(Instant updatedAt) {
    this.updatedAt = updatedAt;
  }

  public TaskType getType() {
    return type;
  }

  public void setType(TaskType type) {
    this.type = Objects.requireNonNull(type, "type");
  }

  public TaskPriority getPriority() {
    return priority;
  }

  public void setPriority(TaskPriority priority) {
    this.priority = Objects.requireNonNull(priority, "priority");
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

  public LocalDate getDueDate() {
    return dueDate;
  }

  public void setDueDate(LocalDate dueDate) {
    this.dueDate = dueDate;
  }

  @PrePersist
  void initializeCreatedAt() {
    if (createdAt == null) {
      createdAt = Instant.now();
    }
  }
}
