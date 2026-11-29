package org.acme.comments.dto;

import java.util.List;

public class CommentListResponse {

  private final List<CommentResponse> data;

  public CommentListResponse(List<CommentResponse> data) {
    this.data = data;
  }

  public List<CommentResponse> getData() {
    return data;
  }
}
