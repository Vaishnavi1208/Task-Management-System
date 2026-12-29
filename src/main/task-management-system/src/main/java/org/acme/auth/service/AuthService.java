package org.acme.auth.service;

import io.quarkus.elytron.security.common.BcryptUtil;
import io.smallrye.jwt.build.Jwt;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import org.acme.auth.dto.LoginRequest;
import org.acme.auth.dto.LoginResponse;
import org.acme.users.dto.UserResponse;
import org.acme.users.entity.User;
import org.acme.users.repository.UserRepository;

@ApplicationScoped
public class AuthService {

  private final UserRepository userRepository;

  public AuthService(UserRepository userRepository) {
    this.userRepository = userRepository;
  }

  /**
   * Has no transaction on purpose: checking the password is slow, and would keep a database
   * connection busy meanwhile.
   */
  public LoginResponse login(LoginRequest request) {
    if (request == null
        || request.getUsername() == null
        || request.getUsername().isBlank()
        || request.getPassword() == null
        || request.getPassword().isBlank()) {
      throw new BadRequestException("Username and password are required");
    }
    User user =
        userRepository
            .findActiveByUsername(request.getUsername().trim())
            .filter(found -> BcryptUtil.matches(request.getPassword(), found.getPassword()))
            .orElseThrow(() ->
                new WebApplicationException(
                    "Invalid username or password", Response.Status.UNAUTHORIZED));
    return new LoginResponse(createToken(user), UserResponse.from(user));
  }

  /** The issuer, lifespan and signing key come from the application configuration. */
  private String createToken(User user) {
    return Jwt.subject(user.getUserId().toString()).upn(user.getUsername()).sign();
  }
}
