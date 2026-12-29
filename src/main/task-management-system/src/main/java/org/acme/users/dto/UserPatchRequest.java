package org.acme.users.dto;

import jakarta.validation.constraints.Size;

public class UserPatchRequest {

  @Size(max = 255, message = "must not be longer than {max} characters")
  private String username;

  private String password;

  public UserPatchRequest() {}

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
}
