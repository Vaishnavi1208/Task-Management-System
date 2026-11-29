package org.acme.comments.controller;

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
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.acme.comments.dto.CommentListResponse;
import org.acme.comments.dto.CommentPatchRequest;
import org.acme.comments.dto.CommentRequest;
import org.acme.comments.service.CommentService;

@Path("/comments")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class CommentController {

  @Inject CommentService commentService;

  @POST
  public Response create(CommentRequest request) {
    return Response.status(Response.Status.CREATED).entity(commentService.create(request)).build();
  }

  @GET
  @Path("/{commentId}")
  public Response get(@PathParam("commentId") Long commentId) {
    return Response.ok(commentService.get(commentId)).build();
  }

  @GET
  public Response getAll() {
    return Response.ok(new CommentListResponse(commentService.getAll())).build();
  }

  @PUT
  @Path("/{commentId}")
  public Response update(@PathParam("commentId") Long commentId, CommentRequest request) {
    return Response.ok(commentService.update(commentId, request)).build();
  }

  @PATCH
  @Path("/{commentId}")
  public Response patch(@PathParam("commentId") Long commentId, CommentPatchRequest request) {
    return Response.ok(commentService.patch(commentId, request)).build();
  }

  @DELETE
  @Path("/{commentId}")
  public Response delete(@PathParam("commentId") Long commentId) {
    commentService.delete(commentId);
    return Response.noContent().build();
  }
}
