package org.acme.users.service;

import io.quarkus.elytron.security.common.BcryptUtil;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import java.util.List;
import org.acme.users.dto.UserPatchRequest;
import org.acme.users.dto.UserRequest;
import org.acme.users.dto.UserResponse;
import org.acme.users.entity.User;
import org.acme.users.repository.UserRepository;
import org.hibernate.exception.ConstraintViolationException;

@ApplicationScoped
public class UserService {

  private final UserRepository userRepository;

  public UserService(UserRepository userRepository) {
    this.userRepository = userRepository;
  }

  @Transactional
  public UserResponse create(UserRequest request) {
    validateRequest(request);
    String username = request.getUsername().trim();
    ensureUsernameAvailable(username);

    User user = new User(username, BcryptUtil.bcryptHash(request.getPassword()));
    try {
      userRepository.save(user);
    } catch (ConstraintViolationException exception) {
      // Someone else took the name since the check above.
      throw usernameInUse();
    }
    return UserResponse.from(user);
  }

  public UserResponse get(Long userId) {
    return UserResponse.from(findUser(userId));
  }

  public List<UserResponse> getAll() {
    return userRepository.findAll().stream().map(UserResponse::from).toList();
  }

  @Transactional
  public boolean isTokenValid(Long userId, String tokenVersion) {
    return userRepository
        .findById(userId)
        .filter(user -> String.valueOf(user.getTokenVersion()).equals(tokenVersion))
        .isPresent();
  }

  @Transactional
  public UserResponse update(Long userId, UserRequest request) {
    validateRequest(request);
    User user = findUser(userId);
    String username = request.getUsername().trim();
    ensureUsernameAvailable(username, user);

    user.setUsername(username);
    user.changePassword(BcryptUtil.bcryptHash(request.getPassword()));
    return UserResponse.from(user);
  }

  @Transactional
  public UserResponse patch(Long userId, UserPatchRequest request) {
    if (request == null || (request.getUsername() == null && request.getPassword() == null)) {
      throw new BadRequestException("At least one user field must be provided");
    }

    User user = findUser(userId);
    if (request.getUsername() != null) {
      String username = request.getUsername().trim();
      validateField(username, "username");
      ensureUsernameAvailable(username, user);
      user.setUsername(username);
    }
    if (request.getPassword() != null) {
      validateField(request.getPassword(), "password");
      user.changePassword(BcryptUtil.bcryptHash(request.getPassword()));
    }
    return UserResponse.from(user);
  }

  @Transactional
  public void delete(Long userId) {
    User user = findUser(userId);
    user.setActive(false);
  }

  private User findUser(Long userId) {
    if (userId == null || userId <= 0) {
      throw new BadRequestException("User ID must be a positive number");
    }
    return userRepository
        .findById(userId)
        .orElseThrow(() -> new NotFoundException("User not found"));
  }

  private void validateRequest(UserRequest request) {
    if (request == null) {
      throw new BadRequestException("User data is required");
    }
    validateField(request.getUsername(), "username");
    validateField(request.getPassword(), "password");
  }

  private void validateField(String value, String fieldName) {
    if (value == null || value.isBlank()) {
      throw new BadRequestException(fieldName + " must not be blank");
    }
  }

  private void ensureUsernameAvailable(String username) {
    if (userRepository.existsByUsername(username)) {
      throw usernameInUse();
    }
  }

  private static WebApplicationException usernameInUse() {
    return new WebApplicationException("Username is already in use", Response.Status.CONFLICT);
  }

  private void ensureUsernameAvailable(String username, User currentUser) {
    if (!username.equals(currentUser.getUsername())
        && userRepository.existsByUsernameAndUserIdNot(username, currentUser.getUserId())) {
      throw usernameInUse();
    }
  }
}
