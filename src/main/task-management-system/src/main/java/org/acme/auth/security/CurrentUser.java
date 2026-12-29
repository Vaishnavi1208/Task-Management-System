package org.acme.auth.security;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.ForbiddenException;
import org.eclipse.microprofile.jwt.JsonWebToken;

/** The user identified by the bearer token of the current request. */
@RequestScoped
public class CurrentUser {

  @Inject JsonWebToken token;

  public Long getId() {
    return Long.valueOf(token.getSubject());
  }

  public void requireId(Long userId, String message) {
    if (!getId().equals(userId)) {
      throw new ForbiddenException(message);
    }
  }
}
