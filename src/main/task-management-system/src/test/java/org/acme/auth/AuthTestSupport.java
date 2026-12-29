package org.acme.auth;

import io.quarkus.elytron.security.common.BcryptUtil;
import io.restassured.RestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.smallrye.jwt.build.Jwt;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.util.UUID;
import org.acme.users.entity.User;

/** Signs REST Assured requests in with a bearer token. */
@ApplicationScoped
public class AuthTestSupport {

  @Inject EntityManager entityManager;

  @Transactional
  public User createUser(String password) {
    User user = new User("auth-test-" + UUID.randomUUID(), BcryptUtil.bcryptHash(password));
    entityManager.persist(user);
    return user;
  }

  @Transactional
  public void storePassword(Long userId, String storedValue) {
    entityManager.find(User.class, userId).setPassword(storedValue);
  }

  public User signInAsNewUser() {
    User user = createUser("password");
    signInAs(user.getUserId());
    return user;
  }

  public void signInAs(Long userId) {
    // The builder starts from the global specification, so drop the previous token first.
    signOut();
    String token = Jwt.subject(userId.toString()).upn("test-user").claim("ver", 0).sign();
    RestAssured.requestSpecification =
        new RequestSpecBuilder().addHeader("Authorization", "Bearer " + token).build();
  }

  public void signOut() {
    RestAssured.requestSpecification = null;
  }
}
