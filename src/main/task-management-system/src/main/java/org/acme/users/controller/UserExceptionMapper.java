package org.acme.users.controller;

import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import org.acme.common.error.InvalidJson;
import org.acme.users.dto.ErrorResponse;

@Provider
public class UserExceptionMapper implements ExceptionMapper<WebApplicationException> {

  @Override
  public Response toResponse(WebApplicationException exception) {
    int status = exception.getResponse().getStatus();
    String message = InvalidJson.describe(exception.getCause());
    if (message == null) {
      message = exception.getMessage();
    }
    if (message == null || message.isBlank()) {
      message = exception.getResponse().getStatusInfo().getReasonPhrase();
    }

    return Response.status(status)
        .type(MediaType.APPLICATION_JSON_TYPE)
        .entity(new ErrorResponse(message))
        .build();
  }
}
