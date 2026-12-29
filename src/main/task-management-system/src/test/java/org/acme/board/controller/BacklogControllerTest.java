package org.acme.board.controller;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import java.util.UUID;
import org.acme.auth.AuthTestSupport;
import org.acme.board.service.BacklogService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@QuarkusTest
class BacklogControllerTest {

  @Inject AuthTestSupport auth;

  @BeforeEach
  void signIn() {
    auth.signInAsNewUser();
  }

  @AfterEach
  void signOut() {
    auth.signOut();
  }

  @Inject BacklogService backlogService;

  @Test
  void returnsBacklogsInsideDataArray() {
    String name = uniqueName("list");
    Long boardId = createBacklog(name);

    given()
        .accept(ContentType.JSON)
        .when()
        .get("/backlogs")
        .then()
        .statusCode(200)
        .contentType(ContentType.JSON)
        .body("data", hasSize(greaterThanOrEqualTo(1)))
        .body("data.name", hasItem(name))
        .body("data.boardId", hasItem(boardId.intValue()));
  }

  @Test
  void createsBacklogFromJsonDto() {
    String name = uniqueName("create");

    given()
        .contentType(ContentType.JSON)
        .body("{\"name\":\"" + name + "\"}")
        .when()
        .post("/backlogs")
        .then()
        .statusCode(201);

    assertNotNull(findBacklogId(name));
  }

  @Test
  void rejectsCreateRequestWithoutOrWithBlankName() {
    given()
        .contentType(ContentType.JSON)
        .body("{}")
        .when()
        .post("/backlogs")
        .then()
        .statusCode(400);

    given()
        .contentType(ContentType.JSON)
        .body("{\"name\":\" \"}")
        .when()
        .post("/backlogs")
        .then()
        .statusCode(400);
  }

  @Test
  void getsBacklogById() {
    String name = uniqueName("get");
    Long boardId = createBacklog(name);

    given()
        .accept(ContentType.JSON)
        .when()
        .get("/backlogs/" + boardId)
        .then()
        .statusCode(200)
        .contentType(ContentType.JSON)
        .body("boardId", equalTo(boardId.intValue()))
        .body("name", equalTo(name));
  }

  @Test
  void getBacklogByIdReturnsNotFoundWhenMissing() {
    given().when().get("/backlogs/" + Long.MAX_VALUE).then().statusCode(404);
  }

  @Test
  void updatesBacklogName() {
    Long boardId = createBacklog(uniqueName("put"));
    String updatedName = uniqueName("updated");

    given()
        .contentType(ContentType.JSON)
        .body("{\"name\":\"" + updatedName + "\"}")
        .when()
        .put("/backlogs/" + boardId)
        .then()
        .statusCode(200)
        .body("boardId", equalTo(boardId.intValue()))
        .body("name", equalTo(updatedName));

    assertEquals(updatedName, backlogService.getBacklogById(boardId).getName());
  }

  @Test
  void updateReturnsNotFoundWhenBacklogIsMissing() {
    given()
        .contentType(ContentType.JSON)
        .body("{\"name\":\"updated\"}")
        .when()
        .put("/backlogs/" + Long.MAX_VALUE)
        .then()
        .statusCode(404);
  }

  @Test
  void updateRejectsMissingOrBlankName() {
    given()
        .contentType(ContentType.JSON)
        .body("{}")
        .when()
        .put("/backlogs/1")
        .then()
        .statusCode(400);

    given()
        .contentType(ContentType.JSON)
        .body("{\"name\":\" \"}")
        .when()
        .put("/backlogs/1")
        .then()
        .statusCode(400);
  }

  @Test
  void partiallyUpdatesBacklogName() {
    Long boardId = createBacklog(uniqueName("patch"));
    String updatedName = uniqueName("patched");

    given()
        .contentType(ContentType.JSON)
        .body("{\"name\":\"" + updatedName + "\"}")
        .when()
        .patch("/backlogs/" + boardId)
        .then()
        .statusCode(200)
        .body("boardId", equalTo(boardId.intValue()))
        .body("name", equalTo(updatedName));

    assertEquals(updatedName, backlogService.getBacklogById(boardId).getName());
  }

  @Test
  void patchReturnsNotFoundWhenBacklogIsMissing() {
    given()
        .contentType(ContentType.JSON)
        .body("{\"name\":\"patched\"}")
        .when()
        .patch("/backlogs/" + Long.MAX_VALUE)
        .then()
        .statusCode(404);
  }

  @Test
  void rejectsPatchRequestWithoutOrWithBlankName() {
    given()
        .contentType(ContentType.JSON)
        .body("{}")
        .when()
        .patch("/backlogs/1")
        .then()
        .statusCode(400);

    given()
        .contentType(ContentType.JSON)
        .body("{\"name\":\" \"}")
        .when()
        .patch("/backlogs/1")
        .then()
        .statusCode(400);
  }

  @Test
  void deleteReturnsNotFoundForMissingBacklog() {
    given().when().delete("/backlogs/" + Long.MAX_VALUE).then().statusCode(404);
  }

  @Test
  void deleteReturnsNoContentForExistingBacklog() {
    Long boardId = createBacklog(uniqueName("delete"));

    given().when().delete("/backlogs/" + boardId).then().statusCode(204);
    given().when().get("/backlogs/" + boardId).then().statusCode(404);
  }

  private Long createBacklog(String name) {
    backlogService.createBacklog(name);
    return findBacklogId(name);
  }

  private Long findBacklogId(String name) {
    return backlogService.getAllBacklogs().stream()
        .filter(backlog -> name.equals(backlog.getName()))
        .map(backlog -> backlog.getBoardId())
        .findFirst()
        .orElseThrow();
  }

  private String uniqueName(String prefix) {
    return prefix + "-" + UUID.randomUUID();
  }
}
