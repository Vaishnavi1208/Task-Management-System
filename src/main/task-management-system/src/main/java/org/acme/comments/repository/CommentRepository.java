package org.acme.comments.repository;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Optional;
import org.acme.comments.entity.Comment;
import org.acme.task.entity.Task;
import org.acme.users.entity.User;

@ApplicationScoped
public class CommentRepository {

  @Inject EntityManager entityManager;

  public void save(Comment comment) {
    entityManager.persist(comment);
  }

  public Optional<Comment> findById(Long commentId) {
    return Optional.ofNullable(entityManager.find(Comment.class, commentId));
  }

  public List<Comment> findRootComments() {
    return entityManager
        .createQuery(
            "SELECT c FROM Comment c WHERE c.parent IS NULL ORDER BY c.commentId", Comment.class)
        .getResultList();
  }

  public List<Comment> findRootCommentsByTaskId(Long taskId) {
    return entityManager
        .createQuery(
            "SELECT c FROM Comment c WHERE c.parent IS NULL AND c.task.taskId = :taskId "
                + "ORDER BY c.commentId",
            Comment.class)
        .setParameter("taskId", taskId)
        .getResultList();
  }

  public Optional<User> findActiveAuthorById(Long authorId) {
    return entityManager
        .createQuery(
            "SELECT u FROM User u WHERE u.userId = :authorId AND u.active = true", User.class)
        .setParameter("authorId", authorId)
        .getResultStream()
        .findFirst();
  }

  public Optional<Task> findTaskById(Long taskId) {
    return Optional.ofNullable(entityManager.find(Task.class, taskId));
  }

  public void delete(Comment comment) {
    entityManager.remove(comment);
  }
}
