package org.acme.common.error;

import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import org.acme.users.dto.ErrorResponse;
import org.hibernate.exception.ConstraintViolationException;
import org.hibernate.exception.DataException;
import org.jboss.logging.Logger;

/**
 * Handles what no other mapper does. Values that only the database refuses are the client's
 * mistake. Anything else is logged, and answered without internal details.
 */
@Provider
public class UnexpectedExceptionMapper implements ExceptionMapper<Exception> {

  private static final Logger LOG = Logger.getLogger(UnexpectedExceptionMapper.class);

  @Override
  public Response toResponse(Exception exception) {
    // The database may complain as late as on commit, which wraps its exception several times.
    for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
      if (cause instanceof DataException) {
        return response(Response.Status.BAD_REQUEST, "A value cannot be stored");
      }
      if (cause instanceof ConstraintViolationException) {
        return response(Response.Status.CONFLICT, "The change conflicts with existing data");
      }
    }
    LOG.error("Request failed", exception);
    return response(Response.Status.INTERNAL_SERVER_ERROR, "Something went wrong on the server");
  }

  private Response response(Response.Status status, String message) {
    return Response.status(status)
        .type(MediaType.APPLICATION_JSON_TYPE)
        .entity(new ErrorResponse(message))
        .build();
  }
}
