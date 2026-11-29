package org.acme;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.quarkus.elytron.security.common.BcryptUtil;
import java.util.Optional;
import org.acme.users.dto.UserRequest;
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

  @Test
  void createHashesPassword() {
    InMemoryUserRepository repository = new InMemoryUserRepository(null);
    UserService userService = new UserService(repository);
    UserRequest request = new UserRequest();
    request.setUsername("hashed-user");
    request.setPassword("plain-secret");

    userService.create(request);

    assertTrue(BcryptUtil.matches("plain-secret", repository.savedUser.getPassword()));
  }

  private static class InMemoryUserRepository extends UserRepository {

    private final User user;
    private User savedUser;

    private InMemoryUserRepository(User user) {
      this.user = user;
    }

    @Override
    public Optional<User> findById(Long userId) {
      return userId == 1L ? Optional.of(user) : Optional.empty();
    }

    @Override
    public void save(User user) {
      savedUser = user;
    }

    @Override
    public boolean existsByUsername(String username) {
      return false;
    }
  }
}
