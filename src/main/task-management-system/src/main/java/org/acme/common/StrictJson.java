package org.acme.common;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.jackson.ObjectMapperCustomizer;
import jakarta.inject.Singleton;

/** Refuses values that Jackson would otherwise turn into something else than was sent. */
@Singleton
public class StrictJson implements ObjectMapperCustomizer {

  @Override
  public void customize(ObjectMapper objectMapper) {
    // 2.5 is not 2, and an enum has no numbers.
    objectMapper.disable(DeserializationFeature.ACCEPT_FLOAT_AS_INT);
    objectMapper.enable(DeserializationFeature.FAIL_ON_NUMBERS_FOR_ENUMS);
  }
}
