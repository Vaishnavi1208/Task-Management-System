package org.acme.board.controller;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PATCH;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.MediaType;
import jakarta.inject.Inject;

import org.acme.board.service.BacklogService;

@Path("/backlogs")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class BacklogController {
    
    @Inject
    private BacklogService backlogService;

    @POST
    public Response createBacklog(String name) {
        // Logic to create a new backlog
        backlogService.createBacklog(name);
        return Response.status(Response.Status.CREATED).entity("Backlog created successfully").build();
    }

    @GET
    public Response getAllBacklogs() {
        // Logic to retrieve all backlogs
        return Response.ok().entity("List of all backlogs").build();
    }

    @PUT
    public Response updateBacklog(String name) {
        // Logic to update an existing backlog
        return Response.ok().entity("Backlog updated successfully").build();
    }

    @PATCH
    public Response partiallyUpdateBacklog(String name) {
        // Logic to partially update an existing backlog
        return Response.ok().entity("Backlog partially updated successfully").build();
    }

    @DELETE
    public Response deleteBacklog(String name) {
        // Logic to delete an existing backlog
        return Response.ok().entity("Backlog deleted successfully").build();
    }

}