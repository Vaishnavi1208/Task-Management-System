package org.acme.sprint.controller;

import io.quarkus.security.Authenticated;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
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
import org.acme.sprint.dto.CompleteSprintRequest;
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
      throw notFound();
    }
    return Response.ok(toDto(sprint)).build();
  }

  @POST
  public Response createSprint(@Valid SprintDto request) {
    requireName(request);

    Sprint sprint = sprintService.createSprint(request);
    return Response.status(Response.Status.CREATED).entity(toDto(sprint)).build();
  }

  @PUT
  @Path("/{sprintId}")
  public Response updateSprint(@PathParam("sprintId") Long sprintId, @Valid SprintDto request) {
    requireName(request);
    if (request.getStatus() == null) {
      throw new BadRequestException("status is required when replacing a sprint");
    }

    return sprintService
        .updateSprint(sprintId, request)
        .map(sprint -> Response.ok(toDto(sprint)).build())
        .orElseThrow(() -> notFound());
  }

  @PATCH
  @Path("/{sprintId}")
  public Response partiallyUpdateSprint(
      @PathParam("sprintId") Long sprintId, @Valid SprintDto request) {
    requireAnyField(request);

    return sprintService
        .partiallyUpdateSprint(sprintId, request)
        .map(sprint -> Response.ok(toDto(sprint)).build())
        .orElseThrow(() -> notFound());
  }

  @POST
  @Path("/{sprintId}/complete")
  public Response completeSprint(
      @PathParam("sprintId") Long sprintId, CompleteSprintRequest request) {
    return sprintService
        .completeSprint(sprintId, request == null ? null : request.getMoveTo())
        .map(sprint -> Response.ok(toDto(sprint)).build())
        .orElseThrow(() -> notFound());
  }

  @DELETE
  @Path("/{sprintId}")
  public Response deleteSprint(@PathParam("sprintId") Long sprintId) {
    if (!sprintService.deleteSprint(sprintId)) {
      throw notFound();
    }
    return Response.noContent().build();
  }

  private void requireName(SprintDto request) {
    if (request == null || request.getName() == null || request.getName().isBlank()) {
      throw new BadRequestException("name must not be blank");
    }
  }

  private void requireAnyField(SprintDto request) {
    if (request == null
        || (request.getName() == null
            && request.getGoal() == null
            && request.getStartDate() == null
            && request.getEndDate() == null
            && request.getStatus() == null)) {
      throw new BadRequestException("At least one sprint field must be provided");
    }
    if (request.getName() != null) {
      requireName(request);
    }
  }

  private NotFoundException notFound() {
    return new NotFoundException("Sprint not found");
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
