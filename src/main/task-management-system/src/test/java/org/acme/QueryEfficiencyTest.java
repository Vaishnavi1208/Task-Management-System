package org.acme;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Map;
import org.acme.auth.AuthTestSupport;
import org.acme.users.entity.User;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Guards against requests whose number of SQL statements grows with the amount of data. */
@QuarkusTest
class QueryEfficiencyTest {

  /** More than Hibernate's default batch size of 16, so that batching cannot hide the growth. */
  private static final int MANY = 40;

  @Inject AuthTestSupport auth;
  @Inject SessionFactory sessionFactory;
  @Inject EntityManager entityManager;

  private User user;

  @BeforeEach
  void signIn() {
    user = auth.signInAsNewUser();
  }

  @AfterEach
  void signOut() {
    auth.signOut();
  }

  @Test
  void listingTasksTakesTheSameNumberOfStatementsForAnyNumberOfTasks() {
    int small = createSprint();
    int large = createSprint();
    createTask(small);
    for (int i = 0; i < MANY; i++) {
      createTask(large);
    }

    long forOne = statementsOf(() -> list("/tasks/" + small + "/tasks", 1));
    long forMany = statementsOf(() -> list("/tasks/" + large + "/tasks", MANY));

    assertEquals(forOne, forMany);
  }

  @Test
  void listingCommentsTakesTheSameNumberOfStatementsForAnyThread() {
    int sprint = createSprint();
    int quiet = createTask(sprint);
    int busy = createTask(sprint);
    createComment(quiet, null);
    int parent = createComment(busy, null);
    for (int i = 0; i < 5; i++) {
      parent = createComment(busy, parent);
    }
    for (int i = 0; i < MANY; i++) {
      createComment(busy, null);
    }

    long forOne = statementsOf(() -> list("/comments?taskId=" + quiet, "data", 1));
    long forMany = statementsOf(() -> list("/comments?taskId=" + busy, "data", MANY + 1));

    assertEquals(forOne, forMany);
    given()
        .get("/comments?taskId=" + busy)
        .then()
        .body("data[0].replies[0].replies[0].replies[0].replies[0].replies[0].replies", hasSize(0))
        .body("data[0].replies[0].parentCommentId", equalTo(firstCommentOf(busy)));
  }

  @Test
  void movingATaskDoesNotLoadTheOtherTasksOfTheBoard() {
    int from = createSprint();
    int to = createSprint();
    int task = createTask(from);
    for (int i = 0; i < MANY; i++) {
      createTask(from);
      createTask(to);
    }

    var statistics = sessionFactory.getStatistics();
    statistics.clear();
    json(Map.of("boardIds", List.of(to)))
        .patch("/tasks/" + task)
        .then()
        .statusCode(200)
        .body("boardIds", equalTo(List.of(to)));

    long loaded = statistics.getEntityLoadCount();
    assertTrue(loaded < 10, "Loaded " + loaded + " entities");
    list("/tasks/" + from + "/tasks", MANY);
    list("/tasks/" + to + "/tasks", MANY + 1);
  }

  @Test
  void deletingASprintOrBacklogKeepsItsTasks() {
    int sprint = createSprint();
    json(Map.of("name", "doomed-" + sprint)).post("/backlogs").then().statusCode(201);
    int backlog =
        given()
            .get("/backlogs")
            .then()
            .extract()
            .path("data.find { it.name == 'doomed-" + sprint + "' }.boardId");
    int task = createTask(sprint, backlog);

    given().delete("/sprints/" + sprint).then().statusCode(204);
    given().get("/tasks/" + task).then().body("boardIds", equalTo(List.of(backlog)));
    given().delete("/backlogs/" + backlog).then().statusCode(204);
    given().get("/tasks/" + task).then().statusCode(200).body("boardIds", hasSize(0));
  }

  @Test
  void lookupColumnsAreIndexed() {
    @SuppressWarnings("unchecked")
    List<String> definitions =
        entityManager
            .createNativeQuery(
                "SELECT indexdef FROM pg_indexes WHERE schemaname = 'public'", String.class)
            .getResultList();
    for (String column :
        List.of(
            "boards_tasks USING btree (tasks_taskid)",
            "task_assignees USING btree (user_id)",
            "task_labels USING btree (label)",
            "comments USING btree (task_id)",
            "comments USING btree (parent_comment_id)")) {
      assertTrue(definitions.stream().anyMatch(d -> d.endsWith(column)), column);
    }
    assertTrue(
        definitions.stream()
            .anyMatch(
                d -> d.startsWith("CREATE UNIQUE") && d.endsWith("users USING btree (username)")));
  }

  private long statementsOf(Runnable request) {
    var statistics = sessionFactory.getStatistics();
    statistics.clear();
    request.run();
    return statistics.getPrepareStatementCount();
  }

  private void list(String path, int size) {
    list(path, "$", size);
  }

  private void list(String path, String field, int size) {
    given().get(path).then().statusCode(200).body(field, hasSize(size));
  }

  private int firstCommentOf(int task) {
    return given().get("/comments?taskId=" + task).then().extract().path("data[0].commentId");
  }

  private int createSprint() {
    return json(Map.of("name", "efficiency"))
        .post("/sprints")
        .then()
        .statusCode(201)
        .extract()
        .path("sprintId");
  }

  private int createTask(Integer... boards) {
    return json(Map.of(
            "title",
            "task",
            "boardIds",
            boards,
            "labels",
            List.of("a", "b"),
            "assigneeIds",
            List.of(user.getUserId())))
        .post("/tasks")
        .then()
        .statusCode(201)
        .extract()
        .path("taskId");
  }

  private int createComment(int task, Integer parent) {
    Map<String, Object> body =
        parent == null
            ? Map.of("content", "comment", "taskId", task)
            : Map.of("content", "reply", "taskId", task, "parentCommentId", parent);
    return json(body).post("/comments").then().statusCode(201).extract().path("commentId");
  }

  private RequestSpecification json(Object body) {
    return given().contentType(ContentType.JSON).body(body);
  }
}
