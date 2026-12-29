package org.acme.sprint.controller;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.equalTo;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import jakarta.inject.Inject;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.acme.auth.AuthTestSupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@QuarkusTest
class SprintCompletionTest {

  @Inject AuthTestSupport auth;

  private int backlog;
  private int sprint;
  private int done;
  private int planned;
  private int withoutBacklog;

  @BeforeEach
  void setUp() {
    auth.signInAsNewUser();
    backlog = createBacklog();
    sprint = createSprint("ACTIVE");
    done = createTask("DONE", backlog, sprint);
    planned = createTask("OPEN", backlog, sprint);
    withoutBacklog = createTask("OPEN", sprint);
  }

  @AfterEach
  void signOut() {
    auth.signOut();
  }

  @Test
  void returnsUnfinishedTasksToTheirBacklog() {
    complete(sprint, null)
        .then()
        .statusCode(200)
        .body("status", equalTo("COMPLETED"))
        .body("name", equalTo("sprint"));

    expectBoards(done, backlog, sprint);
    expectBoards(planned, backlog);
    expectBoards(withoutBacklog, firstBacklog());
  }

  @Test
  void movesUnfinishedTasksToAnotherSprint() {
    int next = createSprint("PLANNED");
    int already = createTask("OPEN", sprint, next);

    complete(sprint, next).then().statusCode(200);

    expectBoards(done, backlog, sprint);
    expectBoards(planned, backlog, next);
    expectBoards(withoutBacklog, next);
    expectBoards(already, next);
  }

  @Test
  void changesNothingWhenTheTargetIsRefused() {
    complete(sprint, sprint).then().statusCode(400);
    complete(sprint, 999999999).then().statusCode(404);
    complete(sprint, createSprint("COMPLETED")).then().statusCode(409);
    complete(999999999, null).then().statusCode(404);

    given().get("/sprints/" + sprint).then().body("status", equalTo("ACTIVE"));
    expectBoards(planned, backlog, sprint);
  }

  @Test
  void deletingASprintLeavesNoTaskWithoutABoard() {
    given().delete("/sprints/" + sprint).then().statusCode(204);

    expectBoards(done, backlog);
    expectBoards(planned, backlog);
    expectBoards(withoutBacklog, firstBacklog());
  }

  private Response complete(int sprintId, Integer moveTo) {
    Map<String, Object> body = new HashMap<>();
    body.put("moveTo", moveTo);
    return json(body).post("/sprints/" + sprintId + "/complete");
  }

  private void expectBoards(int taskId, Integer... boardIds) {
    given().get("/tasks/" + taskId).then().body("boardIds", containsInAnyOrder(boardIds));
  }

  private int createBacklog() {
    String name = "backlog-" + UUID.randomUUID();
    json(Map.of("name", name)).post("/backlogs").then().statusCode(201);
    return given().get("/backlogs").path("data.find { it.name == '" + name + "' }.boardId");
  }

  private int firstBacklog() {
    return given().get("/backlogs").path("data.boardId.min()");
  }

  private int createSprint(String status) {
    return json(Map.of("name", "sprint", "status", status)).post("/sprints").path("sprintId");
  }

  private int createTask(String status, Integer... boardIds) {
    return json(Map.of("title", "task", "status", status, "boardIds", List.of(boardIds)))
        .post("/tasks")
        .then()
        .statusCode(201)
        .extract()
        .path("taskId");
  }

  private RequestSpecification json(Object body) {
    return given().contentType(ContentType.JSON).body(body);
  }
}
