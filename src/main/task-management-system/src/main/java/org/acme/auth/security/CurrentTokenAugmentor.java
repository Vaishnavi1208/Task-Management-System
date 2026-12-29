package org.acme.auth.security;

import io.quarkus.security.AuthenticationFailedException;
import io.quarkus.security.identity.AuthenticationRequestContext;
import io.quarkus.security.identity.SecurityIdentity;
import io.quarkus.security.identity.SecurityIdentityAugmentor;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.Objects;
import org.acme.users.service.UserService;
import org.eclipse.microprofile.jwt.JsonWebToken;

/** Rejects tokens of users who have since been deactivated or have changed their password. */
@ApplicationScoped
public class CurrentTokenAugmentor implements SecurityIdentityAugmentor {

  /** Claim that holds the version of the user's tokens. */
  public static final String VERSION_CLAIM = "ver";

  private final UserService userService;

  public CurrentTokenAugmentor(UserService userService) {
    this.userService = userService;
  }

  @Override
  public Uni<SecurityIdentity> augment(
      SecurityIdentity identity, AuthenticationRequestContext context) {
    if (!(identity.getPrincipal() instanceof JsonWebToken token)) {
      return Uni.createFrom().item(identity);
    }
    return context.runBlocking(() -> {
      String version = Objects.toString(token.getClaim(VERSION_CLAIM), null);
      if (!userService.isTokenValid(Long.valueOf(token.getSubject()), version)) {
        throw new AuthenticationFailedException("The token is no longer valid");
      }
      return identity;
    });
  }
}
