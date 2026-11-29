package org.acme.comments.dto;

import java.time.LocalDateTime;
import java.util.List;
import org.acme.comments.entity.Comment;

public class CommentResponse {

  private final Long commentId;
  private final String content;
  private final Long authorId;
  private final Long taskId;
  private final LocalDateTime createdAt;
  private final Long parentCommentId;
  private final List<CommentResponse> replies;

  public CommentResponse(
      Long commentId,
      String content,
      Long authorId,
      Long taskId,
      LocalDateTime createdAt,
      Long parentCommentId,
      List<CommentResponse> replies) {
    this.commentId = commentId;
    this.content = content;
    this.authorId = authorId;
    this.taskId = taskId;
    this.createdAt = createdAt;
    this.parentCommentId = parentCommentId;
    this.replies = replies;
  }

  public static CommentResponse from(Comment comment) {
    return new CommentResponse(
        comment.getCommentId(),
        comment.getContent(),
        comment.getAuthor().getUserId(),
        comment.getTask().getTaskId(),
        comment.getCreatedAt(),
        comment.getParent() == null ? null : comment.getParent().getCommentId(),
        comment.getReplies().stream().map(CommentResponse::from).toList());
  }

  public Long getCommentId() {
    return commentId;
  }

  public String getContent() {
    return content;
  }

  public Long getAuthorId() {
    return authorId;
  }

  public Long getTaskId() {
    return taskId;
  }

  public LocalDateTime getCreatedAt() {
    return createdAt;
  }

  public Long getParentCommentId() {
    return parentCommentId;
  }

  public List<CommentResponse> getReplies() {
    return replies;
  }
}
