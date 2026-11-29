package org.acme.users.dto;

import org.acme.users.entity.User;

public class UserResponse {

  private final Long userId;
  private final String username;

  public UserResponse(Long userId, String username) {
    this.userId = userId;
    this.username = username;
  }

  public static UserResponse from(User user) {
    return new UserResponse(user.getUserId(), user.getUsername());
  }

  public Long getUserId() {
    return userId;
  }

  public String getUsername() {
    return username;
  }
}
