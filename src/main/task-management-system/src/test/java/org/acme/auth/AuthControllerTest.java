package org.acme.auth;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;

import db.migration.V4__HashPlaintextPasswords;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import jakarta.inject.Inject;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.sql.DataSource;
import org.acme.comments.CommentTestData;
import org.acme.users.entity.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@QuarkusTest
class AuthControllerTest {

  @Inject AuthTestSupport auth;
  @Inject CommentTestData testData;
  @Inject DataSource dataSource;

  @AfterEach
  void signOut() {
    auth.signOut();
  }

  @Test
  void signedUpUserCanLogInAndUseTheToken() {
    String username = "signup-" + UUID.randomUUID();
    Map<String, String> credentials = Map.of("username", username, "password", "secret-pass");

    json(credentials).post("/users").then().statusCode(201);
    String token =
        json(credentials)
            .post("/auth/login")
            .then()
            .statusCode(200)
            .body("user.username", equalTo(username))
            .extract()
            .path("token");

    given()
        .header("Authorization", "Bearer " + token)
        .get("/auth/me")
        .then()
        .statusCode(200)
        .body("username", equalTo(username));
  }

  @Test
  void rejectsBadCredentials() {
    User user = auth.createUser("right-password");

    json(Map.of("username", user.getUsername(), "password", "wrong-password"))
        .post("/auth/login")
        .then()
        .statusCode(401)
        .body("message", equalTo("Invalid username or password"));
    json(Map.of("username", "nobody-" + UUID.randomUUID(), "password", "right-password"))
        .post("/auth/login")
        .then()
        .statusCode(401)
        .body("message", equalTo("Invalid username or password"));
    json(Map.of("username", user.getUsername())).post("/auth/login").then().statusCode(400);
  }

  @ParameterizedTest
  @ValueSource(strings = {"/auth/me", "/users", "/backlogs", "/sprints", "/tasks", "/comments"})
  void requiresAToken(String path) {
    given().get(path).then().statusCode(401);
    given().header("Authorization", "Bearer not-a-token").get(path).then().statusCode(401);
  }

  @Test
  void deactivatedUserLosesAccess() {
    User user = auth.signInAsNewUser();

    given().get("/auth/me").then().statusCode(200);
    given().delete("/users/" + user.getUserId()).then().statusCode(204);
    given().get("/tasks").then().statusCode(401);
  }

  @Test
  void aStaleTokenDoesNotGetInTheWayOfSigningIn() {
    User user = auth.createUser("password");

    json(Map.of("username", user.getUsername(), "password", "password"))
        .header("Authorization", "Bearer stale")
        .post("/auth/login")
        .then()
        .statusCode(200);
    json(Map.of("username", "signup-" + UUID.randomUUID(), "password", "password"))
        .header("Authorization", "Bearer stale")
        .post("/users")
        .then()
        .statusCode(201);
  }

  @Test
  void changingThePasswordEndsEarlierSessions() {
    User user = auth.signInAsNewUser();
    String account = "/users/" + user.getUserId();

    json(Map.of("username", user.getUsername())).patch(account).then().statusCode(200);
    given().get("/auth/me").then().statusCode(200);
    json(Map.of("password", "new-password")).patch(account).then().statusCode(200);
    given().get("/auth/me").then().statusCode(401);

    auth.signOut();
    String token =
        json(Map.of("username", user.getUsername(), "password", "new-password"))
            .post("/auth/login")
            .then()
            .statusCode(200)
            .extract()
            .path("token");
    given().header("Authorization", "Bearer " + token).get("/auth/me").then().statusCode(200);
  }

  @Test
  void hashesPasswordsThatWereStoredAsTyped() throws SQLException {
    User old = auth.createUser("unused");
    User current = auth.createUser("password");
    auth.storePassword(old.getUserId(), "typed-password");
    RequestSpecification login =
        json(Map.of("username", old.getUsername(), "password", "typed-password"));
    login.post("/auth/login").then().statusCode(401);

    try (Connection connection = dataSource.getConnection()) {
      V4__HashPlaintextPasswords.hashPlaintextPasswords(connection);
    }

    login.post("/auth/login").then().statusCode(200);
    json(Map.of("username", current.getUsername(), "password", "password"))
        .post("/auth/login")
        .then()
        .statusCode(200);
  }

  @Test
  void commentsThatOthersRepliedToCannotBeDeleted() {
    CommentTestData.Ids ids = testData.createAuthorAndTask();
    auth.signInAs(ids.authorId());
    int comment = comment(ids.taskId(), null);
    int ownReply = comment(ids.taskId(), comment);
    User other = auth.signInAsNewUser();
    int othersReply = comment(ids.taskId(), ownReply);

    auth.signInAs(ids.authorId());
    given()
        .delete("/comments/" + comment)
        .then()
        .statusCode(409)
        .body("message", containsString("Others have replied"));
    given().get("/comments/" + othersReply).then().statusCode(200);

    auth.signInAs(other.getUserId());
    given().delete("/comments/" + othersReply).then().statusCode(204);
    auth.signInAs(ids.authorId());
    given().delete("/comments/" + comment).then().statusCode(204);
  }

  private int comment(Long taskId, Integer parentId) {
    Map<String, Object> body = new HashMap<>(Map.of("content", "text", "taskId", taskId));
    body.put("parentCommentId", parentId);
    return json(body).post("/comments").then().statusCode(201).extract().path("commentId");
  }

  @Test
  void usersCanOnlyChangeTheirOwnAccount() {
    User other = auth.createUser("password");
    auth.signInAsNewUser();

    json(Map.of("password", "hijacked"))
        .patch("/users/" + other.getUserId())
        .then()
        .statusCode(403);
    json(Map.of("username", "hijacked", "password", "hijacked"))
        .put("/users/" + other.getUserId())
        .then()
        .statusCode(403);
    given().delete("/users/" + other.getUserId()).then().statusCode(403);
  }

  @Test
  void onlyTheAuthorCanChangeAComment() {
    CommentTestData.Ids ids = testData.createAuthorAndTask();
    auth.signInAs(ids.authorId());
    int commentId =
        json(Map.of("content", "mine", "taskId", ids.taskId()))
            .post("/comments")
            .then()
            .statusCode(201)
            .body("authorId", equalTo(ids.authorId().intValue()))
            .extract()
            .path("commentId");

    auth.signInAsNewUser();
    json(Map.of("content", "changed")).patch("/comments/" + commentId).then().statusCode(403);
    json(Map.of("content", "changed", "taskId", ids.taskId()))
        .put("/comments/" + commentId)
        .then()
        .statusCode(403);
    given().delete("/comments/" + commentId).then().statusCode(403);
  }

  @Test
  void filtersCommentsByTask() {
    CommentTestData.Ids first = testData.createAuthorAndTask();
    CommentTestData.Ids second = testData.createAuthorAndTask();
    auth.signInAs(first.authorId());
    json(Map.of("content", "on first", "taskId", first.taskId())).post("/comments");
    json(Map.of("content", "on second", "taskId", second.taskId())).post("/comments");

    given()
        .get("/comments?taskId=" + first.taskId())
        .then()
        .statusCode(200)
        .body("data", hasSize(1))
        .body("data[0].content", equalTo("on first"));
  }

  @Test
  void listsFiltersAndDeletesTasksThatAreOnABoard() {
    User user = auth.signInAsNewUser();
    int boardId =
        json(Map.of("name", "task-board"))
            .post("/sprints")
            .then()
            .statusCode(201)
            .extract()
            .path("sprintId");
    int assigned =
        createTask(
            Map.of(
                "title",
                "mine",
                "boardIds",
                new int[] {boardId},
                "assigneeIds",
                new Long[] {user.getUserId()}));
    int unassigned = createTask(Map.of("title", "open", "boardIds", new int[] {boardId}));
    json(Map.of("content", "goes with the task", "taskId", assigned))
        .post("/comments")
        .then()
        .statusCode(201);

    given().get("/tasks?boardId=" + boardId).then().body("data.taskId", hasItem(unassigned));
    given()
        .get("/tasks?assigneeId=" + user.getUserId())
        .then()
        .statusCode(200)
        .body("data.taskId", equalTo(List.of(assigned)));

    given().delete("/tasks/" + assigned).then().statusCode(204);
    given().get("/tasks/" + assigned).then().statusCode(404);
    given()
        .get("/tasks/" + boardId + "/tasks")
        .then()
        .statusCode(200)
        .body("taskId", not(hasItem(assigned)))
        .body("taskId", hasItem(unassigned));
  }

  @Test
  void rejectsCreatingATaskAsSomeoneElse() {
    User other = auth.createUser("password");
    auth.signInAsNewUser();

    json(Map.of("title", "forged", "creatorId", other.getUserId(), "boardIds", new int[] {1}))
        .post("/tasks")
        .then()
        .statusCode(403);
  }

  @Test
  void answersCorsPreflightForTheFrontendOnly() {
    preflight("http://localhost:4200")
        .then()
        .statusCode(200)
        .header("Access-Control-Allow-Origin", equalTo("http://localhost:4200"));
    preflight("http://evil.example").then().statusCode(403);
  }

  private Response preflight(String origin) {
    return given()
        .header("Origin", origin)
        .header("Access-Control-Request-Method", "PATCH")
        .header("Access-Control-Request-Headers", "authorization,content-type")
        .options("/tasks/1");
  }

  private int createTask(Map<String, Object> body) {
    return json(body).post("/tasks").then().statusCode(201).extract().path("taskId");
  }

  private RequestSpecification json(Object body) {
    return given().contentType(ContentType.JSON).body(body);
  }
}
