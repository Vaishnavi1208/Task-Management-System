package org.acme.users.dto;

import java.util.List;

public class UserListResponse {

  private final List<UserResponse> data;

  public UserListResponse(List<UserResponse> data) {
    this.data = data;
  }

  public List<UserResponse> getData() {
    return data;
  }
}
