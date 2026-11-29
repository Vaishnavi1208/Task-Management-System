package org.acme.comments;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.util.UUID;
import org.acme.task.entity.Task;
import org.acme.users.entity.User;

@ApplicationScoped
public class CommentTestData {

  @Inject EntityManager entityManager;

  @Transactional
  public Ids createAuthorAndTask() {
    User author = new User("comment-test-" + UUID.randomUUID(), "password");
    entityManager.persist(author);

    Task task = new Task();
    task.setCreator(author);
    task.setTitle("Comment test task");
    entityManager.persist(task);

    return new Ids(author.getUserId(), task.getTaskId());
  }

  public record Ids(Long authorId, Long taskId) {}
}
