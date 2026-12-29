package org.acme.sprint.controller;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import java.time.LocalDate;
import java.util.UUID;
import org.acme.auth.AuthTestSupport;
import org.acme.sprint.dto.SprintDto;
import org.acme.sprint.entity.Sprint;
import org.acme.sprint.entity.SprintStatus;
import org.acme.sprint.service.SprintService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@QuarkusTest
class SprintControllerTest {

  @Inject AuthTestSupport auth;

  @BeforeEach
  void signIn() {
    auth.signInAsNewUser();
  }

  @AfterEach
  void signOut() {
    auth.signOut();
  }

  @Inject SprintService sprintService;

  @Test
  void returnsSprintsInsideDataArray() {
    Sprint sprint = createSprint(uniqueName("list"));

    given()
        .accept(ContentType.JSON)
        .when()
        .get("/sprints")
        .then()
        .statusCode(200)
        .contentType(ContentType.JSON)
        .body("data", hasSize(greaterThanOrEqualTo(1)))
        .body("data.name", hasItem(sprint.getName()))
        .body("data.sprintId", hasItem(sprint.getBoardId().intValue()));
  }

  @Test
  void createsSprintFromJsonDto() {
    String name = uniqueName("create");

    given()
        .contentType(ContentType.JSON)
        .body(createSprintJson(name, SprintStatus.ACTIVE))
        .when()
        .post("/sprints")
        .then()
        .statusCode(201)
        .body("name", equalTo(name))
        .body("status", equalTo("ACTIVE"));
  }

  @Test
  void createDefaultsStatusToPlannedWhenOmitted() {
    String name = uniqueName("planned");

    given()
        .contentType(ContentType.JSON)
        .body(
            "{\"name\":\""
                + name
                + "\",\"goal\":\"goal\",\"startDate\":\"2026-12-01\",\"endDate\":\"2026-12-14\"}")
        .when()
        .post("/sprints")
        .then()
        .statusCode(201)
        .body("status", equalTo("PLANNED"));
  }

  @Test
  void rejectsCreateRequestWithoutName() {
    given()
        .contentType(ContentType.JSON)
        .body("{\"goal\":\"goal\"}")
        .when()
        .post("/sprints")
        .then()
        .statusCode(400);
  }

  @Test
  void getsSprintById() {
    Sprint sprint = createSprint(uniqueName("get"));

    given()
        .accept(ContentType.JSON)
        .when()
        .get("/sprints/" + sprint.getBoardId())
        .then()
        .statusCode(200)
        .contentType(ContentType.JSON)
        .body("sprintId", equalTo(sprint.getBoardId().intValue()))
        .body("name", equalTo(sprint.getName()))
        .body("goal", equalTo(sprint.getGoal()))
        .body("status", equalTo(sprint.getStatus().name()));
  }

  @Test
  void getSprintByIdReturnsNotFoundWhenMissing() {
    given().when().get("/sprints/" + Long.MAX_VALUE).then().statusCode(404);
  }

  @Test
  void updatesSprint() {
    Sprint existing = createSprint(uniqueName("put"));
    String updatedName = uniqueName("updated");
    String body =
        "{\"name\":\""
            + updatedName
            + "\",\"goal\":\"updated goal\",\"startDate\":\"2026-12-10\","
            + "\"endDate\":\"2026-12-20\",\"status\":\"ACTIVE\"}";

    given()
        .contentType(ContentType.JSON)
        .body(body)
        .when()
        .put("/sprints/" + existing.getBoardId())
        .then()
        .statusCode(200)
        .body("sprintId", equalTo(existing.getBoardId().intValue()))
        .body("name", equalTo(updatedName))
        .body("goal", equalTo("updated goal"))
        .body("status", equalTo("ACTIVE"));

    Sprint updated = sprintService.getSprintById(existing.getBoardId());
    assertEquals(updatedName, updated.getName());
    assertEquals(SprintStatus.ACTIVE, updated.getStatus());
  }

  @Test
  void updateReturnsNotFoundWhenSprintIsMissing() {
    given()
        .contentType(ContentType.JSON)
        .body(createSprintJson(uniqueName("missing"), SprintStatus.ACTIVE))
        .when()
        .put("/sprints/" + Long.MAX_VALUE)
        .then()
        .statusCode(404);
  }

  @Test
  void updateRejectsMissingRequiredFields() {
    given()
        .contentType(ContentType.JSON)
        .body("{\"name\":\"missing status\"}")
        .when()
        .put("/sprints/1")
        .then()
        .statusCode(400);
  }

  @Test
  void partiallyUpdatesSprintAndPreservesOmittedFields() {
    Sprint existing = createSprint(uniqueName("patch"));
    String updatedName = uniqueName("patched");

    given()
        .contentType(ContentType.JSON)
        .body("{\"name\":\"" + updatedName + "\"}")
        .when()
        .patch("/sprints/" + existing.getBoardId())
        .then()
        .statusCode(200)
        .body("name", equalTo(updatedName))
        .body("goal", equalTo(existing.getGoal()))
        .body("status", equalTo(existing.getStatus().name()));

    assertEquals(updatedName, sprintService.getSprintById(existing.getBoardId()).getName());
  }

  @Test
  void patchReturnsNotFoundWhenSprintIsMissing() {
    given()
        .contentType(ContentType.JSON)
        .body("{\"name\":\"patched\"}")
        .when()
        .patch("/sprints/" + Long.MAX_VALUE)
        .then()
        .statusCode(404);
  }

  @Test
  void rejectsEmptyPatch() {
    given()
        .contentType(ContentType.JSON)
        .body("{}")
        .when()
        .patch("/sprints/1")
        .then()
        .statusCode(400);
  }

  @Test
  void rejectsSprintWhoseEndDatePrecedesStartDate() {
    given()
        .contentType(ContentType.JSON)
        .body(
            "{\"name\":\"invalid-dates\",\"startDate\":\"2026-12-20\",\"endDate\":\"2026-12-10\"}")
        .when()
        .post("/sprints")
        .then()
        .statusCode(400);
  }

  @Test
  void deletesSprintAndReturnsNotFoundAfterward() {
    Sprint sprint = createSprint(uniqueName("delete"));

    given().when().delete("/sprints/" + sprint.getBoardId()).then().statusCode(204);
    given().when().get("/sprints/" + sprint.getBoardId()).then().statusCode(404);
  }

  @Test
  void deleteReturnsNotFoundWhenSprintIsMissing() {
    given().when().delete("/sprints/" + Long.MAX_VALUE).then().statusCode(404);
  }

  private Sprint createSprint(String name) {
    return sprintService.createSprint(
        new SprintDto(
            null,
            name,
            "goal-" + name,
            LocalDate.of(2026, 12, 1),
            LocalDate.of(2026, 12, 14),
            SprintStatus.PLANNED));
  }

  private String createSprintJson(String name, SprintStatus status) {
    return "{\"name\":\""
        + name
        + "\",\"goal\":\"goal\","
        + "\"startDate\":\"2026-12-01\",\"endDate\":\"2026-12-14\","
        + "\"status\":\""
        + status
        + "\"}";
  }

  private String uniqueName(String prefix) {
    return prefix + "-" + UUID.randomUUID();
  }
}
