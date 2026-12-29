package org.acme.sprint.controller;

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
import org.acme.sprint.dto.SprintDto;
import org.acme.sprint.entity.Sprint;
import org.acme.sprint.service.SprintService;

@Path("/sprints")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
@Authenticated
public class SprintController {

  @Inject SprintService sprintService;

  @GET
  public Response getAllSprints() {
    List<SprintDto> sprintDtos = sprintService.getAllSprints().stream().map(this::toDto).toList();
    return Response.ok(Map.of("data", sprintDtos)).build();
  }

  @GET
  @Path("/{sprintId}")
  public Response getSprintById(@PathParam("sprintId") Long sprintId) {
    Sprint sprint = sprintService.getSprintById(sprintId);
    if (sprint == null) {
      return Response.status(Response.Status.NOT_FOUND).build();
    }
    return Response.ok(toDto(sprint)).build();
  }

  @POST
  public Response createSprint(SprintDto request) {
    if (!hasValidName(request)) {
      return Response.status(Response.Status.BAD_REQUEST).build();
    }

    Sprint sprint = sprintService.createSprint(request);
    return Response.status(Response.Status.CREATED).entity(toDto(sprint)).build();
  }

  @PUT
  @Path("/{sprintId}")
  public Response updateSprint(@PathParam("sprintId") Long sprintId, SprintDto request) {
    if (!hasValidReplacement(request)) {
      return Response.status(Response.Status.BAD_REQUEST).build();
    }

    return sprintService
        .updateSprint(sprintId, request)
        .map(sprint -> Response.ok(toDto(sprint)).build())
        .orElseGet(() -> Response.status(Response.Status.NOT_FOUND).build());
  }

  @PATCH
  @Path("/{sprintId}")
  public Response partiallyUpdateSprint(@PathParam("sprintId") Long sprintId, SprintDto request) {
    if (!hasValidPatch(request)) {
      return Response.status(Response.Status.BAD_REQUEST).build();
    }

    return sprintService
        .partiallyUpdateSprint(sprintId, request)
        .map(sprint -> Response.ok(toDto(sprint)).build())
        .orElseGet(() -> Response.status(Response.Status.NOT_FOUND).build());
  }

  @DELETE
  @Path("/{sprintId}")
  public Response deleteSprint(@PathParam("sprintId") Long sprintId) {
    if (!sprintService.deleteSprint(sprintId)) {
      return Response.status(Response.Status.NOT_FOUND).build();
    }
    return Response.noContent().build();
  }

  private boolean hasValidName(SprintDto request) {
    return request != null && request.getName() != null && !request.getName().isBlank();
  }

  private boolean hasValidReplacement(SprintDto request) {
    return hasValidName(request) && request.getStatus() != null;
  }

  private boolean hasValidPatch(SprintDto request) {
    if (request == null || (request.getName() != null && request.getName().isBlank())) {
      return false;
    }
    return request.getName() != null
        || request.getGoal() != null
        || request.getStartDate() != null
        || request.getEndDate() != null
        || request.getStatus() != null;
  }

  private SprintDto toDto(Sprint sprint) {
    return new SprintDto(
        sprint.getBoardId(),
        sprint.getName(),
        sprint.getGoal(),
        sprint.getStartDate(),
        sprint.getEndDate(),
        sprint.getStatus());
  }
}
