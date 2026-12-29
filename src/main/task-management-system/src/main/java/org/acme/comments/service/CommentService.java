package org.acme.comments.service;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.acme.comments.dto.CommentPatchRequest;
import org.acme.comments.dto.CommentRequest;
import org.acme.comments.dto.CommentResponse;
import org.acme.comments.entity.Comment;
import org.acme.comments.repository.CommentRepository;
import org.acme.task.entity.Task;
import org.acme.users.entity.User;

@ApplicationScoped
public class CommentService {

  private final CommentRepository commentRepository;

  public CommentService(CommentRepository commentRepository) {
    this.commentRepository = commentRepository;
  }

  @Transactional
  public CommentResponse create(CommentRequest request) {
    validateRequest(request);
    User author = findAuthor(request.getAuthorId());
    Task task = findTask(request.getTaskId());
    Comment parent = findParent(request.getParentCommentId(), null, task.getTaskId());

    Comment comment = new Comment(request.getContent().trim(), author, task, null);
    comment.setParent(parent);
    commentRepository.save(comment);
    return CommentResponse.from(comment);
  }

  @Transactional
  public CommentResponse get(Long commentId) {
    return CommentResponse.from(findComment(commentId));
  }

  @Transactional
  public List<CommentResponse> getAll() {
    return toThreads(commentRepository.findAll());
  }

  @Transactional
  public List<CommentResponse> getByTask(Long taskId) {
    Task task = findTask(taskId);
    return toThreads(commentRepository.findAllByTaskId(task.getTaskId()));
  }

  @Transactional
  public CommentResponse update(Long commentId, CommentRequest request) {
    validateRequest(request);
    Comment comment = findComment(commentId);
    Task task = findTask(request.getTaskId());
    ensureTaskCanChange(comment, task.getTaskId(), request.getParentCommentId());
    Comment parent = findParent(request.getParentCommentId(), commentId, task.getTaskId());

    comment.setContent(request.getContent().trim());
    comment.setAuthor(findAuthor(request.getAuthorId()));
    comment.setTask(task);
    comment.setParent(parent);
    return CommentResponse.from(comment);
  }

  @Transactional
  public CommentResponse patch(Long commentId, CommentPatchRequest request) {
    if (request == null
        || (request.getContent() == null
            && request.getAuthorId() == null
            && request.getTaskId() == null
            && request.getParentCommentId() == null)) {
      throw new BadRequestException("At least one comment field must be provided");
    }

    Comment comment = findComment(commentId);
    Task task = request.getTaskId() == null ? comment.getTask() : findTask(request.getTaskId());
    ensureTaskCanChange(comment, task.getTaskId(), request.getParentCommentId());
    Comment parent =
        request.getParentCommentId() == null
            ? comment.getParent()
            : findParent(request.getParentCommentId(), commentId, task.getTaskId());

    if (request.getContent() != null) {
      comment.setContent(validateContent(request.getContent()));
    }
    if (request.getAuthorId() != null) {
      comment.setAuthor(findAuthor(request.getAuthorId()));
    }
    if (request.getTaskId() != null) {
      comment.setTask(task);
    }
    if (request.getParentCommentId() != null) {
      comment.setParent(parent);
    }
    return CommentResponse.from(comment);
  }

  /** Deletes the replies as well, unless someone else wrote one of them. */
  @Transactional
  public void delete(Long commentId) {
    Comment comment = findComment(commentId);
    if (hasReplyByOthers(comment, comment.getAuthor())) {
      throw new WebApplicationException(
          "Others have replied to this comment, so it cannot be deleted", Response.Status.CONFLICT);
    }
    commentRepository.delete(comment);
  }

  private boolean hasReplyByOthers(Comment comment, User author) {
    return comment.getReplies().stream()
        .anyMatch(reply ->
            !reply.getAuthor().getUserId().equals(author.getUserId())
                || hasReplyByOthers(reply, author));
  }

  /** Nests replies in memory, instead of querying the replies of every single comment. */
  private List<CommentResponse> toThreads(List<Comment> comments) {
    Map<Long, List<Comment>> repliesByParent =
        comments.stream()
            .filter(comment -> comment.getParent() != null)
            .collect(Collectors.groupingBy(comment -> comment.getParent().getCommentId()));
    return comments.stream()
        .filter(comment -> comment.getParent() == null)
        .map(comment -> CommentResponse.from(comment, repliesByParent))
        .toList();
  }

  private Comment findComment(Long commentId) {
    validateId(commentId, "Comment");
    return commentRepository
        .findById(commentId)
        .orElseThrow(() -> new NotFoundException("Comment not found"));
  }

  private User findAuthor(Long authorId) {
    validateId(authorId, "Author");
    return commentRepository
        .findActiveAuthorById(authorId)
        .orElseThrow(() -> new NotFoundException("Author not found"));
  }

  private Task findTask(Long taskId) {
    validateId(taskId, "Task");
    return commentRepository
        .findTaskById(taskId)
        .orElseThrow(() -> new NotFoundException("Task not found"));
  }

  private Comment findParent(Long parentCommentId, Long commentId, Long taskId) {
    if (parentCommentId == null) {
      return null;
    }
    validateId(parentCommentId, "Parent comment");
    Comment parent = findComment(parentCommentId);
    if (parentCommentId.equals(commentId)) {
      throw new BadRequestException("A comment cannot be its own parent");
    }
    if (!parent.getTask().getTaskId().equals(taskId)) {
      throw new BadRequestException("A reply must belong to the same task as its parent");
    }
    for (Comment ancestor = parent; ancestor != null; ancestor = ancestor.getParent()) {
      if (ancestor.getCommentId().equals(commentId)) {
        throw new BadRequestException("A comment cannot be moved under one of its replies");
      }
    }
    return parent;
  }

  private void ensureTaskCanChange(Comment comment, Long taskId, Long parentCommentId) {
    if (!comment.getTask().getTaskId().equals(taskId)
        && (comment.getParent() != null
            || !comment.getReplies().isEmpty()
            || parentCommentId != null)) {
      throw new BadRequestException("The task cannot be changed for a comment in a thread");
    }
  }

  private void validateRequest(CommentRequest request) {
    if (request == null) {
      throw new BadRequestException("Comment data is required");
    }
    validateContent(request.getContent());
    validateId(request.getAuthorId(), "Author");
    validateId(request.getTaskId(), "Task");
    if (request.getParentCommentId() != null) {
      validateId(request.getParentCommentId(), "Parent comment");
    }
  }

  private String validateContent(String content) {
    if (content == null || content.isBlank()) {
      throw new BadRequestException("Comment content must not be blank");
    }
    String trimmed = content.trim();
    if (trimmed.length() > 10_000) {
      throw new BadRequestException("Comment content must not exceed 10,000 characters");
    }
    return trimmed;
  }

  private void validateId(Long id, String resourceName) {
    if (id == null || id <= 0) {
      throw new BadRequestException(resourceName + " ID must be a positive number");
    }
  }
}
