package org.acme.task.controller;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.nullValue;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.response.ValidatableResponse;
import jakarta.inject.Inject;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.acme.auth.AuthTestSupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@QuarkusTest
class TaskFieldsTest {

  @Inject AuthTestSupport auth;

  private int sprint;

  @BeforeEach
  void setUp() {
    auth.signInAsNewUser();
    sprint = send("POST", "/sprints", Map.of("name", "fields")).extract().path("sprintId");
  }

  @AfterEach
  void signOut() {
    auth.signOut();
  }

  @Test
  void hasDefaults() {
    create(Map.of())
        .body("type", equalTo("TASK"))
        .body("priority", equalTo("MEDIUM"))
        .body("storyPoints", nullValue())
        .body("labels", empty());
  }

  @Test
  void keepsWhatIsSentAndTidiesLabels() {
    int id =
        create(
                Map.of(
                    "type",
                    "BUG",
                    "priority",
                    "HIGHEST",
                    "storyPoints",
                    0,
                    "labels",
                    List.of(" UI ", "ui", "Check out")))
            .extract()
            .path("taskId");

    given()
        .get("/tasks/" + id)
        .then()
        .body("type", equalTo("BUG"))
        .body("priority", equalTo("HIGHEST"))
        .body("storyPoints", equalTo(0))
        .body("labels", equalTo(List.of("check out", "ui")));
  }

  @Test
  void patchChangesOnlyWhatIsSent() {
    int id =
        create(Map.of("type", "STORY", "storyPoints", 5, "labels", List.of("a", "b")))
            .extract()
            .path("taskId");

    patch(id, "priority", "LOW")
        .body("type", equalTo("STORY"))
        .body("priority", equalTo("LOW"))
        .body("storyPoints", equalTo(5))
        .body("labels", equalTo(List.of("a", "b")));
    patch(id, "labels", List.of("b", "c")).body("labels", equalTo(List.of("b", "c")));
    patch(id, "labels", null).body("labels", empty()).body("storyPoints", equalTo(5));
    patch(id, "storyPoints", null).body("storyPoints", nullValue());
  }

  @Test
  void deletesATaskWithLabels() {
    int id = create(Map.of("labels", List.of("a"))).extract().path("taskId");

    given().delete("/tasks/" + id).then().statusCode(204);
    given().get("/tasks/" + id).then().statusCode(404);
  }

  private ValidatableResponse create(Map<String, Object> fields) {
    Map<String, Object> body = new HashMap<>(fields);
    body.put("title", "task");
    body.put("boardIds", List.of(sprint));
    return send("POST", "/tasks", body).statusCode(201);
  }

  private ValidatableResponse patch(int id, String field, Object value) {
    Map<String, Object> body = new HashMap<>();
    body.put(field, value);
    return send("PATCH", "/tasks/" + id, body).statusCode(200);
  }

  private ValidatableResponse send(String method, String path, Object body) {
    return given().contentType(ContentType.JSON).body(body).request(method, path).then();
  }
}
