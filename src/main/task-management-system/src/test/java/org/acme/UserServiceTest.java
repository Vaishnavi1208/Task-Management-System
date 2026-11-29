package org.acme;

import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.Optional;
import org.acme.users.entity.User;
import org.acme.users.repository.UserRepository;
import org.acme.users.service.UserService;
import org.junit.jupiter.api.Test;

class UserServiceTest {

  @Test
  void deleteDeactivatesUserWithoutRemovingIt() {
    User user = new User("inactive-user", "password");
    UserService userService = new UserService(new InMemoryUserRepository(user));

    userService.delete(1L);

    assertFalse(user.isActive());
  }

  private static class InMemoryUserRepository extends UserRepository {

    private final User user;

    private InMemoryUserRepository(User user) {
      this.user = user;
    }

    @Override
    public Optional<User> findById(Long userId) {
      return userId == 1L ? Optional.of(user) : Optional.empty();
    }
  }
}
