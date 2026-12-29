package org.acme.users.controller;

import io.quarkus.security.Authenticated;
import jakarta.annotation.security.PermitAll;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PATCH;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.acme.auth.security.CurrentUser;
import org.acme.users.dto.UserListResponse;
import org.acme.users.dto.UserPatchRequest;
import org.acme.users.dto.UserRequest;
import org.acme.users.service.UserService;

@Path("/users")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
@Authenticated
public class UserController {

  @Inject UserService userService;
  @Inject CurrentUser currentUser;

  @POST
  @PermitAll
  public Response create(@Valid UserRequest request) {
    return Response.status(Response.Status.CREATED).entity(userService.create(request)).build();
  }

  @GET
  @Path("/{userId}")
  public Response get(@PathParam("userId") Long userId) {
    return Response.ok(userService.get(userId)).build();
  }

  @GET
  public Response getAll() {
    return Response.ok(new UserListResponse(userService.getAll())).build();
  }

  @PUT
  @Path("/{userId}")
  public Response update(@PathParam("userId") Long userId, @Valid UserRequest request) {
    requireSelf(userId);
    return Response.ok(userService.update(userId, request)).build();
  }

  @PATCH
  @Path("/{userId}")
  public Response patch(@PathParam("userId") Long userId, @Valid UserPatchRequest request) {
    requireSelf(userId);
    return Response.ok(userService.patch(userId, request)).build();
  }

  @DELETE
  @Path("/{userId}")
  public Response delete(@PathParam("userId") Long userId) {
    requireSelf(userId);
    userService.delete(userId);
    return Response.noContent().build();
  }

  private void requireSelf(Long userId) {
    currentUser.requireId(userId, "You can only change your own account");
  }
}
