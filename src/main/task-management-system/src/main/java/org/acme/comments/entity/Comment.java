package org.acme.comments.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.acme.task.entity.Task;
import org.acme.users.entity.User;

@Entity
@Table(
    name = "comments",
    schema = "public",
    indexes = {
      @Index(name = "idx_comments_task", columnList = "task_id"),
      @Index(name = "idx_comments_parent", columnList = "parent_comment_id")
    })
public class Comment {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long commentId;

  @Column(nullable = false, length = 10_000)
  private String content;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "author_id", nullable = false)
  private User author;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "task_id", nullable = false)
  private Task task;

  @Column(nullable = false)
  private LocalDateTime createdAt;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "parent_comment_id")
  private Comment parent;

  @OneToMany(mappedBy = "parent", cascade = CascadeType.REMOVE)
  @OrderBy("createdAt ASC, commentId ASC")
  private List<Comment> replies = new ArrayList<>();

  // Constructors
  public Comment() {}

  public Comment(String content, User author, Task task, LocalDateTime createdAt) {
    this.content = content;
    this.author = author;
    this.task = task;
    this.createdAt = createdAt;
  }

  @PrePersist
  void setCreatedAtIfMissing() {
    if (createdAt == null) {
      createdAt = LocalDateTime.now();
    }
  }

  // Getters and Setters
  public Long getCommentId() {
    return commentId;
  }

  public void setCommentId(Long commentId) {
    this.commentId = commentId;
  }

  public String getContent() {
    return content;
  }

  public void setContent(String content) {
    this.content = content;
  }

  public User getAuthor() {
    return author;
  }

  public void setAuthor(User author) {
    this.author = author;
  }

  public Task getTask() {
    return task;
  }

  public void setTask(Task task) {
    this.task = task;
  }

  public LocalDateTime getCreatedAt() {
    return createdAt;
  }

  public void setCreatedAt(LocalDateTime createdAt) {
    this.createdAt = createdAt;
  }

  public Comment getParent() {
    return parent;
  }

  public void setParent(Comment parent) {
    this.parent = parent;
  }

  public List<Comment> getReplies() {
    return replies;
  }
}
