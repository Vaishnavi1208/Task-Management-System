package org.acme.board.controller;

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
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.List;
import java.util.Map;
import org.acme.board.dto.BacklogDto;
import org.acme.board.entity.Backlog;
import org.acme.board.service.BacklogService;

@Path("/backlogs")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
@Authenticated
public class BacklogController {

  @Inject private BacklogService backlogService;

  @POST
  public Response createBacklog(BacklogDto backlogDto) {
    if (!hasValidName(backlogDto)) {
      return Response.status(Response.Status.BAD_REQUEST).build();
    }

    backlogService.createBacklog(backlogDto.getName());
    return Response.status(Response.Status.CREATED).entity("Backlog created successfully").build();
  }

  @GET
  public Response getAllBacklogs() {
    List<BacklogDto> backlogDtos =
        backlogService.getAllBacklogs().stream()
            .map(backlog -> new BacklogDto(backlog.getBoardId(), backlog.getName()))
            .toList();
    return Response.ok(Map.of("data", backlogDtos)).build();
  }

  @GET
  @Path("/{boardId}")
  public Response getBacklogById(@PathParam("boardId") Long boardId) {
    Backlog backlog = backlogService.getBacklogById(boardId);
    if (backlog == null) {
      return Response.status(Response.Status.NOT_FOUND).build();
    }
    return Response.ok(toDto(backlog)).build();
  }

  private BacklogDto toDto(Backlog backlog) {
    return new BacklogDto(backlog.getBoardId(), backlog.getName());
  }

  @PUT
  @Path("/{boardId}")
  public Response updateBacklog(@PathParam("boardId") Long boardId, BacklogDto request) {
    if (!hasValidName(request)) {
      return Response.status(Response.Status.BAD_REQUEST).build();
    }

    return backlogService
        .updateBacklog(boardId, request)
        .map(backlog -> Response.ok(toDto(backlog)).build())
        .orElseGet(() -> Response.status(Response.Status.NOT_FOUND).build());
  }

  @PATCH
  @Path("/{boardId}")
  public Response partiallyUpdateBacklog(@PathParam("boardId") Long boardId, BacklogDto request) {
    if (!hasValidName(request)) {
      return Response.status(Response.Status.BAD_REQUEST).build();
    }

    return backlogService
        .partiallyUpdateBacklog(boardId, request)
        .map(backlog -> Response.ok(toDto(backlog)).build())
        .orElseGet(() -> Response.status(Response.Status.NOT_FOUND).build());
  }

  @DELETE
  @Path("/{boardId}")
  public Response deleteBacklog(@PathParam("boardId") Long boardId) {
    if (!backlogService.deleteBacklog(boardId)) {
      return Response.status(Response.Status.NOT_FOUND).build();
    }
    return Response.noContent().build();
  }

  private boolean hasValidName(BacklogDto request) {
    return request != null && request.getName() != null && !request.getName().isBlank();
  }
}
