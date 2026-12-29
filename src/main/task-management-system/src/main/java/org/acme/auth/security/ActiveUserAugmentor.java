package org.acme.auth.security;

import io.quarkus.security.AuthenticationFailedException;
import io.quarkus.security.identity.AuthenticationRequestContext;
import io.quarkus.security.identity.SecurityIdentity;
import io.quarkus.security.identity.SecurityIdentityAugmentor;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import org.acme.users.service.UserService;
import org.eclipse.microprofile.jwt.JsonWebToken;

/** Rejects tokens that were issued to a user who has since been deactivated. */
@ApplicationScoped
public class ActiveUserAugmentor implements SecurityIdentityAugmentor {

  private final UserService userService;

  public ActiveUserAugmentor(UserService userService) {
    this.userService = userService;
  }

  @Override
  public Uni<SecurityIdentity> augment(
      SecurityIdentity identity, AuthenticationRequestContext context) {
    if (!(identity.getPrincipal() instanceof JsonWebToken token)) {
      return Uni.createFrom().item(identity);
    }
    return context.runBlocking(() -> {
      if (!userService.isActive(Long.valueOf(token.getSubject()))) {
        throw new AuthenticationFailedException("User is not active");
      }
      return identity;
    });
  }
}
