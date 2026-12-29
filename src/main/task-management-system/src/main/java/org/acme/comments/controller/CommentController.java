package org.acme.comments.controller;

import io.quarkus.security.Authenticated;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PATCH;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.acme.auth.security.CurrentUser;
import org.acme.comments.dto.CommentListResponse;
import org.acme.comments.dto.CommentPatchRequest;
import org.acme.comments.dto.CommentRequest;
import org.acme.comments.service.CommentService;

@Path("/comments")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
@Authenticated
public class CommentController {

  @Inject CommentService commentService;
  @Inject CurrentUser currentUser;

  @POST
  public Response create(CommentRequest request) {
    applyAuthor(request);
    return Response.status(Response.Status.CREATED).entity(commentService.create(request)).build();
  }

  @GET
  @Path("/{commentId}")
  public Response get(@PathParam("commentId") Long commentId) {
    return Response.ok(commentService.get(commentId)).build();
  }

  @GET
  public Response getAll(@QueryParam("taskId") Long taskId) {
    var comments = taskId == null ? commentService.getAll() : commentService.getByTask(taskId);
    return Response.ok(new CommentListResponse(comments)).build();
  }

  @PUT
  @Path("/{commentId}")
  public Response update(@PathParam("commentId") Long commentId, CommentRequest request) {
    requireOwnComment(commentId);
    applyAuthor(request);
    return Response.ok(commentService.update(commentId, request)).build();
  }

  @PATCH
  @Path("/{commentId}")
  public Response patch(@PathParam("commentId") Long commentId, CommentPatchRequest request) {
    requireOwnComment(commentId);
    if (request != null && request.getAuthorId() != null) {
      requireSelfAsAuthor(request.getAuthorId());
    }
    return Response.ok(commentService.patch(commentId, request)).build();
  }

  @DELETE
  @Path("/{commentId}")
  public Response delete(@PathParam("commentId") Long commentId) {
    requireOwnComment(commentId);
    commentService.delete(commentId);
    return Response.noContent().build();
  }

  private void applyAuthor(CommentRequest request) {
    if (request == null) {
      return;
    }
    if (request.getAuthorId() == null) {
      request.setAuthorId(currentUser.getId());
    }
    requireSelfAsAuthor(request.getAuthorId());
  }

  private void requireSelfAsAuthor(Long authorId) {
    currentUser.requireId(authorId, "Comments can only be written as the signed-in user");
  }

  private void requireOwnComment(Long commentId) {
    currentUser.requireId(
        commentService.get(commentId).getAuthorId(), "Only the author can change a comment");
  }
}
