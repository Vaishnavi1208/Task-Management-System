package org.acme.auth.controller;

import io.quarkus.security.Authenticated;
import jakarta.annotation.security.PermitAll;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.acme.auth.dto.LoginRequest;
import org.acme.auth.security.CurrentUser;
import org.acme.auth.service.AuthService;
import org.acme.users.service.UserService;

@Path("/auth")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
@Authenticated
public class AuthController {

  @Inject AuthService authService;
  @Inject UserService userService;
  @Inject CurrentUser currentUser;

  @POST
  @Path("/login")
  @PermitAll
  public Response login(LoginRequest request) {
    return Response.ok(authService.login(request)).build();
  }

  @GET
  @Path("/me")
  public Response me() {
    return Response.ok(userService.get(currentUser.getId())).build();
  }
}
