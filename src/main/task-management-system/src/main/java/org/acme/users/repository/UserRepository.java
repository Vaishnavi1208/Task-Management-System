package org.acme.users.repository;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.acme.users.entity.User;

@ApplicationScoped
public class UserRepository {

  @Inject EntityManager entityManager;

  public void save(User user) {
    entityManager.persist(user);
  }

  public Optional<User> findById(Long userId) {
    return entityManager
        .createQuery(
            "SELECT u FROM User u WHERE u.userId = :userId AND u.active = true", User.class)
        .setParameter("userId", userId)
        .getResultStream()
        .findFirst();
  }

  public Optional<User> findActiveByUsername(String username) {
    return entityManager
        .createQuery(
            "SELECT u FROM User u WHERE u.username = :username AND u.active = true", User.class)
        .setParameter("username", username)
        .getResultStream()
        .findFirst();
  }

  public List<User> findAll() {
    return entityManager
        .createQuery("SELECT u FROM User u WHERE u.active = true ORDER BY u.userId", User.class)
        .getResultList();
  }

  public Set<User> findByIds(Set<Long> userIds) {
    if (userIds.isEmpty()) {
      return Set.of();
    }
    return entityManager
        .createQuery(
            "SELECT u FROM User u WHERE u.userId IN :userIds AND u.active = true", User.class)
        .setParameter("userIds", userIds)
        .getResultList()
        .stream()
        .collect(Collectors.toSet());
  }

  public boolean existsByUsername(String username) {
    return entityManager
            .createQuery("SELECT COUNT(u) FROM User u WHERE u.username = :username", Long.class)
            .setParameter("username", username)
            .getSingleResult()
        > 0;
  }

  public boolean existsByUsernameAndUserIdNot(String username, Long userId) {
    return entityManager
            .createQuery(
                "SELECT COUNT(u) FROM User u "
                    + "WHERE u.username = :username AND u.userId <> :userId",
                Long.class)
            .setParameter("username", username)
            .setParameter("userId", userId)
            .getSingleResult()
        > 0;
  }
}
