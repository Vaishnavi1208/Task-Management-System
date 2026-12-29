package org.acme.users.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.acme.comments.entity.Comment;
import org.acme.task.entity.Task;

@Entity
@Table(
    name = "users",
    schema = "public",
    indexes = @Index(name = "uk_users_username", columnList = "username", unique = true))
public class User {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long userId;

  // Unique through the index above.
  @Column(nullable = false)
  private String username;

  @Column(nullable = false)
  private String password;

  @Column(nullable = false)
  private boolean active = true;

  /** Only tokens issued for the current version are valid. */
  @Column(nullable = false)
  private int tokenVersion;

  @OneToMany(mappedBy = "creator")
  private List<Task> createdTasks = new ArrayList<>();

  @ManyToMany(fetch = FetchType.LAZY, mappedBy = "assignees")
  private Set<Task> assignedTasks = new HashSet<>();

  @OneToMany(mappedBy = "author")
  private List<Comment> comments = new ArrayList<>();

  // Constructors
  public User() {}

  public User(String username, String password) {
    this.username = username;
    this.password = password;
  }

  // Getters and Setters
  public Long getUserId() {
    return userId;
  }

  public void setUserId(Long userId) {
    this.userId = userId;
  }

  public String getUsername() {
    return username;
  }

  public void setUsername(String username) {
    this.username = username;
  }

  public String getPassword() {
    return password;
  }

  public void setPassword(String password) {
    this.password = password;
  }

  /** Also ends the sessions that were started with the previous password. */
  public void changePassword(String passwordHash) {
    this.password = passwordHash;
    this.tokenVersion++;
  }

  public int getTokenVersion() {
    return tokenVersion;
  }

  public boolean isActive() {
    return active;
  }

  public void setActive(boolean active) {
    this.active = active;
  }
}
