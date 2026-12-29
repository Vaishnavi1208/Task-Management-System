package org.acme.task.controller;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItems;
import static org.junit.jupiter.api.Assertions.assertEquals;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import jakarta.inject.Inject;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.acme.auth.AuthTestSupport;
import org.acme.users.entity.User;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@QuarkusTest
class TaskSearchTest {

  @Inject AuthTestSupport auth;
  @Inject SessionFactory sessionFactory;

  private User user;
  private int sprint;

  @BeforeEach
  void setUp() {
    user = auth.signInAsNewUser();
    sprint = createSprint();
  }

  @AfterEach
  void signOut() {
    auth.signOut();
  }

  @Test
  void returnsOnePageAndTheTotal() {
    List<Integer> tasks = List.of(create("a"), create("b"), create("c"));

    given()
        .get("/tasks?size=2&boardId=" + sprint)
        .then()
        .statusCode(200)
        .body("data.taskId", equalTo(tasks.subList(0, 2)))
        .body("page", equalTo(0))
        .body("size", equalTo(2))
        .body("total", equalTo(3));
    given()
        .get("/tasks?size=2&page=1&boardId=" + sprint)
        .then()
        .body("data.taskId", equalTo(tasks.subList(2, 3)))
        .body("total", equalTo(3));
    find("size=2&page=9", List.of());
  }

  @Test
  void loadsOnlyWhatIsOnThePage() {
    for (int i = 0; i < 30; i++) {
      json(Map.of(
              "title",
              "task",
              "boardIds",
              List.of(sprint),
              "assigneeIds",
              List.of(auth.createUser("password").getUserId())))
          .post("/tasks")
          .then()
          .statusCode(201);
    }
    var statistics = sessionFactory.getStatistics();
    statistics.clear();
    given().get("/tasks?size=2&boardId=" + sprint).then().statusCode(200);

    // Two tasks, their two assignees, their sprint, and the user who is signed in.
    assertEquals(6, statistics.getEntityLoadCount());
  }

  @Test
  void searchesTitleDescriptionAndId() {
    int title = create("Fix the LOGIN page");
    int description = create("Other", Map.of("description", "Affects login too"));
    int percent = create("Give a 50% discount");
    create("Give 500 discounts");

    find("q=login", List.of(title, description));
    find("q=%23" + percent, List.of(percent));
    find("q=50%25", List.of(percent));
    find("q=nothing", List.of());
  }

  @Test
  void filtersByStatusAssigneeAndDueDate() {
    LocalDate now = LocalDate.now();
    int mine = create("mine", Map.of("assigneeIds", List.of(user.getUserId())));
    int late = create("late", Map.of("dueDate", now.minusDays(1).toString()));
    int lateButDone =
        create("done", Map.of("dueDate", now.minusDays(1).toString(), "status", "DONE"));
    int soon = create("soon", Map.of("dueDate", now.plusDays(6).toString()));
    int later = create("later", Map.of("dueDate", now.plusDays(8).toString()));

    find("assigneeId=" + user.getUserId(), List.of(mine));
    find("assigneeId=none", List.of(late, lateButDone, soon, later));
    find("status=DONE", List.of(lateButDone));
    find("due=overdue", List.of(late));
    find("due=week", List.of(soon));
    find("due=none", List.of(mine));
    find("due=overdue&today=" + now.minusDays(1), List.of());
    find("due=week&today=" + now.plusDays(1), List.of(soon, later));
    find("due=overdue&archived=false&q=late&status=NEW&assigneeId=none", List.of(late));
  }

  @Test
  void filtersByTypePriorityAndLabel() {
    String label = "label-" + UUID.randomUUID();
    int bug =
        create("bug", Map.of("type", "BUG", "priority", "HIGHEST", "labels", List.of(label, "ui")));
    int story = create("story", Map.of("type", "STORY", "labels", List.of(label)));
    int plain = create("plain");

    find("type=bug", List.of(bug));
    find("type=task", List.of(plain));
    find("priority=HIGHEST", List.of(bug));
    find("priority=MEDIUM", List.of(story, plain));
    find("label=" + label.toUpperCase(Locale.ROOT), List.of(bug, story));
    find("label=" + label + "&type=STORY", List.of(story));
    find("label=label", List.of());
    given().get("/tasks/labels").then().statusCode(200).body("data", hasItems(label, "ui"));
  }

  @Test
  void leavesOutFinishedTasksOfCompletedSprintsOnRequest() {
    int open = create("open");
    int done = create("done", Map.of("status", "DONE"));
    find("archived=false", List.of(open, done));

    json(Map.of("status", "COMPLETED")).patch("/sprints/" + sprint).then().statusCode(200);

    find("archived=false", List.of(open));
    find("archived=true", List.of(open, done));
  }

  @Test
  void countsTasksByStatusAndBoard() {
    int before =
        given().get("/tasks/summary").path("byStatus.IN_REVIEW") instanceof Integer n ? n : 0;
    create("one", Map.of("status", "IN_REVIEW"));
    create("two");

    given()
        .get("/tasks/summary")
        .then()
        .statusCode(200)
        .body("byStatus.IN_REVIEW", equalTo(before + 1))
        .body("byBoard.'" + sprint + "'", equalTo(2));
  }

  private void find(String query, List<Integer> expected) {
    given()
        .urlEncodingEnabled(false)
        .get("/tasks?boardId=" + sprint + "&" + query)
        .then()
        .statusCode(200)
        .body("data.taskId", equalTo(expected));
  }

  private int createSprint() {
    return json(Map.of("name", "search")).post("/sprints").then().extract().path("sprintId");
  }

  private int create(String title) {
    return create(title, Map.of());
  }

  private int create(String title, Map<String, Object> more) {
    Map<String, Object> body = new HashMap<>(more);
    body.put("title", title);
    body.put("boardIds", List.of(sprint));
    return json(body).post("/tasks").then().statusCode(201).extract().path("taskId");
  }

  private RequestSpecification json(Object body) {
    return given().contentType(ContentType.JSON).body(body);
  }
}
