package org.acme;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import jakarta.inject.Inject;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.acme.auth.AuthTestSupport;
import org.acme.users.entity.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/** Refused requests have to say what is wrong, as {"message": "..."}. */
@QuarkusTest
class ValidationTest {

  private static final String TOO_LONG = "x".repeat(256);
  private static final String LONGEST_DESCRIPTION = "x".repeat(10_000);

  @Inject AuthTestSupport auth;

  private User user;
  private int sprint;
  private int task;

  @BeforeEach
  void setUp() {
    user = auth.signInAsNewUser();
    sprint = json("{\"name\":\"validation\"}").post("/sprints").then().extract().path("sprintId");
    task =
        json(Map.of("title", "task", "boardIds", List.of(sprint)))
            .post("/tasks")
            .then()
            .extract()
            .path("taskId");
  }

  @AfterEach
  void signOut() {
    auth.signOut();
  }

  static Stream<Arguments> refusedRequests() {
    String longText = "\"" + TOO_LONG + "\"";
    String longDescription = "\"" + LONGEST_DESCRIPTION + "x\"";
    String manyLabels =
        IntStream.rangeClosed(1, 21)
            .mapToObj(n -> "\"l" + n + "\"")
            .collect(Collectors.joining(",", "[", "]"));
    return Stream.of(
        refused("POST", "/tasks", "{\"boardIds\":[%s],\"title\":" + longText + "}", "title"),
        refused(
            "POST",
            "/tasks",
            "{\"boardIds\":[%s],\"description\":" + longDescription + "}",
            "description must not be longer than 10000 characters"),
        refused(
            "PUT",
            "/tasks/{task}",
            "{\"boardIds\":[%s],\"status\":\"NEW\",\"title\":" + longText + "}",
            "title"),
        refused("PATCH", "/tasks/{task}", "{\"title\":" + longText + "}", "title"),
        refused(
            "PATCH", "/tasks/{task}", "{\"description\":" + longDescription + "}", "description"),
        refused("PATCH", "/tasks/{task}", "{\"status\":\"LATER\"}", "status"),
        refused("PATCH", "/tasks/{task}", "{\"dueDate\":\"tomorrow\"}", "dueDate"),
        refused("PATCH", "/tasks/{task}", "{\"type\":\"EPIC\"}", "type"),
        refused("PATCH", "/tasks/{task}", "{\"storyPoints\":2.5}", "storyPoints"),
        refused("PATCH", "/tasks/{task}", "{\"storyPoints\":100.9}", "storyPoints"),
        refused("PATCH", "/tasks/{task}", "{\"priority\":1}", "priority"),
        refused("PATCH", "/tasks/{task}", "{\"priority\":\"1\"}", "priority"),
        refused("PATCH", "/tasks/{task}", "{\"type\":2}", "type"),
        refused("PATCH", "/tasks/{task}", "{\"status\":4}", "status"),
        refused("PATCH", "/tasks/{task}", "{\"boardIds\":[1.5]}", "boardIds"),
        refused("POST", "/tasks", "{\"boardIds\":[%s],\"storyPoints\":2.5}", "storyPoints"),
        refused("POST", "/tasks", "{\"boardIds\":[%s],\"priority\":1}", "priority"),
        refused("PATCH", "/sprints/{sprint}", "{\"status\":2}", "status"),
        refused("PATCH", "/tasks/{task}", "{\"type\":null}", "type cannot be null"),
        refused("PATCH", "/tasks/{task}", "{\"priority\":null}", "priority cannot be null"),
        refused("PATCH", "/tasks/{task}", "{\"storyPoints\":-1}", "storyPoints must not be less"),
        refused("POST", "/tasks", "{\"boardIds\":[%s],\"storyPoints\":101}", "storyPoints"),
        refused("PATCH", "/tasks/{task}", "{\"labels\":[\" \"]}", "labels must not be blank"),
        refused("PATCH", "/tasks/{task}", "{\"labels\":[\"a,b\"]}", "commas"),
        refused(
            "PATCH",
            "/tasks/{task}",
            "{\"labels\":[\"" + "x".repeat(51) + "\"]}",
            "longer than 50 characters"),
        refused("PATCH", "/tasks/{task}", "{\"labels\":" + manyLabels + "}", "more than 20"),
        refused("PATCH", "/tasks/{task}", "{\"title\":", "JSON"),
        refused("POST", "/backlogs", "{\"name\":" + longText + "}", "name"),
        refused("POST", "/backlogs", "{\"name\":\" \"}", "name"),
        refused("POST", "/sprints", "{\"name\":" + longText + "}", "name"),
        refused("POST", "/sprints", "{}", "name"),
        refused("POST", "/sprints", "{\"name\":\"s\",\"goal\":" + longText + "}", "goal"),
        refused("PUT", "/sprints/{sprint}", "{\"name\":\"s\"}", "status"),
        refused("PATCH", "/sprints/{sprint}", "{\"goal\":" + longText + "}", "goal"),
        refused("PATCH", "/sprints/{sprint}", "{}", "field"),
        refused("PATCH", "/users/{user}", "{\"username\":" + longText + "}", "username"),
        refused("PATCH", "/tasks/{task}", "{\"title\":\"nul \\u0000\"}", "cannot be stored"),
        refused("PATCH", "/tasks/{task}", "[]", "structure"),
        refused("PATCH", "/tasks/{task}", "{\"boardIds\":[\"x\"]}", "boardIds"),
        refused("POST", "/comments", "{\"taskId\":1}", "content"),
        refused("GET", "/tasks?page=x", "", "page must be a number"),
        refused("GET", "/tasks?page=-1", "", "page"),
        refused("GET", "/tasks?size=201", "", "from 1 to 200"),
        refused("GET", "/tasks?status=LATER", "", "NEW, OPEN, IN_PROGRESS, IN_REVIEW, DONE"),
        refused("GET", "/tasks?type=epic", "", "TASK, STORY, BUG"),
        refused("GET", "/tasks?priority=urgent", "", "priority must be one of"),
        refused("GET", "/tasks?due=soon", "", "due must be one of"),
        refused("GET", "/tasks?assigneeId=me", "", "assigneeId"),
        refused("GET", "/tasks?boardId=0", "", "boardId"),
        refused("GET", "/tasks?today=now", "", "today must be a date"),
        refused("GET", "/tasks?archived=maybe", "", "archived"),
        refused("GET", "/comments?taskId=0", "", "Task ID"),
        refused(
            "POST", "/users", "{\"username\":" + longText + ",\"password\":\"p\"}", "username"));
  }

  private static Arguments refused(String method, String path, String body, String mentions) {
    return Arguments.of(method, path, body, mentions);
  }

  @ParameterizedTest(name = "{index} {0} {1} mentions {3}")
  @MethodSource("refusedRequests")
  void saysWhatIsWrongWithARequest(String method, String path, String body, String mentions) {
    json(body.replace("%s", String.valueOf(sprint)))
        .request(
            method,
            path.replace("{task}", String.valueOf(task))
                .replace("{sprint}", String.valueOf(sprint))
                .replace("{user}", String.valueOf(user.getUserId())))
        .then()
        .statusCode(400)
        .contentType(ContentType.JSON)
        .body("message", containsString(mentions));
  }

  @ParameterizedTest
  @MethodSource("missing")
  void saysWhatIsMissing(String path, String message) {
    given().get(path).then().statusCode(404).body("message", equalTo(message));
    given().delete(path).then().statusCode(404).body("message", equalTo(message));
  }

  static Stream<Arguments> missing() {
    return Stream.of(
        Arguments.of("/backlogs/999999999", "Backlog not found"),
        Arguments.of("/sprints/999999999", "Sprint not found"),
        Arguments.of("/tasks/999999999", "Task not found"));
  }

  @Test
  void keepsTheLongestAllowedTexts() {
    String title = "x".repeat(255);
    json(Map.of("title", title, "description", LONGEST_DESCRIPTION))
        .patch("/tasks/" + task)
        .then()
        .statusCode(200);
    given()
        .get("/tasks/" + task)
        .then()
        .body("title", equalTo(title))
        .body("description", equalTo(LONGEST_DESCRIPTION));
  }

  @Test
  void acceptsAPasswordLongerThanBcryptUses() {
    String username = "long-password-" + UUID.randomUUID();
    Map<String, String> credentials = Map.of("username", username, "password", "p".repeat(200));
    json(credentials).post("/users").then().statusCode(201);
    json(credentials).post("/auth/login").then().statusCode(200);
  }

  private RequestSpecification json(Object body) {
    return given().contentType(ContentType.JSON).body(body);
  }
}
