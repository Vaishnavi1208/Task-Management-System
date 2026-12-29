package org.acme.task.controller;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.acme.auth.AuthTestSupport;
import org.acme.task.dto.TaskPatchRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@QuarkusTest
class TaskControllerTest {

  @Inject AuthTestSupport auth;

  @BeforeEach
  void signIn() {
    auth.signInAsNewUser();
  }

  @AfterEach
  void signOut() {
    auth.signOut();
  }

  @Inject ObjectMapper objectMapper;

  @Test
  void rejectsInvalidBoardIdOnTaskListRoute() {
    given().when().get("/tasks/0/tasks").then().statusCode(400);
  }

  @Test
  void distinguishesOmittedPatchFieldFromExplicitNull() throws Exception {
    TaskPatchRequest omitted = objectMapper.readValue("{}", TaskPatchRequest.class);
    TaskPatchRequest explicitNull =
        objectMapper.readValue("{\"title\":null}", TaskPatchRequest.class);

    assertFalse(omitted.isTitlePresent());
    assertTrue(explicitNull.isTitlePresent());
    assertNull(explicitNull.getTitle());
  }
}
