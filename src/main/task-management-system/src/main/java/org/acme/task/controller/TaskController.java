package org.acme.task.controller;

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
import org.acme.task.dto.TaskPatchRequest;
import org.acme.task.dto.TaskRequest;
import org.acme.task.service.TaskService;

@Path("/tasks")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
@Authenticated
public class TaskController {

  @Inject private TaskService taskService;
  @Inject CurrentUser currentUser;

  @POST
  public Response createTask(TaskRequest taskRequest) {
    if (taskRequest != null) {
      if (taskRequest.getCreatorId() == null) {
        taskRequest.setCreatorId(currentUser.getId());
      }
      currentUser.requireId(
          taskRequest.getCreatorId(), "Tasks can only be created as the signed-in user");
    }
    return Response.status(Response.Status.CREATED).entity(taskService.create(taskRequest)).build();
  }

  @GET
  public Response findTasks(@QueryParam("assigneeId") Long assigneeId) {
    return Response.ok(taskService.find(assigneeId)).build();
  }

  @GET
  @Path("/{boardId}/tasks")
  public Response getAllTasks(@PathParam("boardId") Long boardId) {
    return Response.ok(taskService.getAll(boardId)).build();
  }

  @GET
  @Path("/{taskId}")
  public Response getTaskById(@PathParam("taskId") Long taskId) {
    return Response.ok(taskService.getById(taskId)).build();
  }

  @PUT
  @Path("/{taskId}")
  public Response updateTask(@PathParam("taskId") Long taskId, TaskRequest taskRequest) {
    return Response.ok(taskService.update(taskId, taskRequest)).build();
  }

  @PATCH
  @Path("/{taskId}")
  public Response partiallyUpdateTask(
      @PathParam("taskId") Long taskId, TaskPatchRequest taskRequest) {
    return Response.ok(taskService.partiallyUpdate(taskId, taskRequest)).build();
  }

  @DELETE
  @Path("/{taskId}")
  public Response deleteTask(@PathParam("taskId") Long taskId) {
    taskService.delete(taskId);
    return Response.noContent().build();
  }
}
