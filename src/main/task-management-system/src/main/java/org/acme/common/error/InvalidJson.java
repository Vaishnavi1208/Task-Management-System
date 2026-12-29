package org.acme.common.error;

import com.fasterxml.jackson.core.JsonParseException;
import com.fasterxml.jackson.databind.JsonMappingException;

/** Explains why a request body could not be read. */
public final class InvalidJson {

  private InvalidJson() {}

  /** Null if the exception is not about an unreadable request body. */
  public static String describe(Throwable exception) {
    if (exception instanceof JsonParseException
        || (exception instanceof JsonMappingException
            && exception.getCause() instanceof JsonParseException)) {
      return "The request is not valid JSON";
    }
    if (exception instanceof JsonMappingException mapping) {
      for (JsonMappingException.Reference reference : mapping.getPath().reversed()) {
        if (reference.getFieldName() != null) {
          return reference.getFieldName() + " has an invalid value";
        }
      }
      return "The request does not have the expected structure";
    }
    return null;
  }
}
