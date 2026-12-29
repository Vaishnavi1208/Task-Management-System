package org.acme.comments.controller;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import org.acme.auth.AuthTestSupport;
import org.acme.comments.CommentTestData;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

@QuarkusTest
class CommentControllerTest {

  @Inject CommentTestData testData;
  @Inject AuthTestSupport auth;

  @AfterEach
  void signOut() {
    auth.signOut();
  }

  @Test
  void supportsCommentCrud() {
    CommentTestData.Ids ids = testData.createAuthorAndTask();
    auth.signInAs(ids.authorId());

    long commentId =
        given()
            .contentType(ContentType.JSON)
            .body(
                "{\"content\":\"first comment\",\"authorId\":"
                    + ids.authorId()
                    + ",\"taskId\":"
                    + ids.taskId()
                    + "}")
            .when()
            .post("/comments")
            .then()
            .statusCode(201)
            .body("content", equalTo("first comment"))
            .body("authorId", equalTo(ids.authorId().intValue()))
            .body("taskId", equalTo(ids.taskId().intValue()))
            .extract()
            .jsonPath()
            .getLong("commentId");

    long replyId =
        given()
            .contentType(ContentType.JSON)
            .body(
                "{\"content\":\"first reply\",\"authorId\":"
                    + ids.authorId()
                    + ",\"taskId\":"
                    + ids.taskId()
                    + ",\"parentCommentId\":"
                    + commentId
                    + "}")
            .when()
            .post("/comments")
            .then()
            .statusCode(201)
            .body("parentCommentId", equalTo((int) commentId))
            .extract()
            .jsonPath()
            .getLong("commentId");

    given()
        .when()
        .get("/comments/" + commentId)
        .then()
        .statusCode(200)
        .body("commentId", equalTo((int) commentId))
        .body("content", equalTo("first comment"))
        .body("replies[0].commentId", equalTo((int) replyId))
        .body("replies[0].content", equalTo("first reply"));

    given()
        .when()
        .get("/comments")
        .then()
        .statusCode(200)
        .body("data.content", hasItem("first comment"));

    given()
        .contentType(ContentType.JSON)
        .body(
            "{\"content\":\"replaced comment\",\"authorId\":"
                + ids.authorId()
                + ",\"taskId\":"
                + ids.taskId()
                + "}")
        .when()
        .put("/comments/" + commentId)
        .then()
        .statusCode(200)
        .body("content", equalTo("replaced comment"));

    given()
        .contentType(ContentType.JSON)
        .body("{\"content\":\"patched comment\"}")
        .when()
        .patch("/comments/" + commentId)
        .then()
        .statusCode(200)
        .body("content", equalTo("patched comment"));

    given().when().delete("/comments/" + commentId).then().statusCode(204);
    given().when().get("/comments/" + commentId).then().statusCode(404);
    given().when().get("/comments/" + replyId).then().statusCode(404);
  }

  @Test
  void rejectsInvalidCommentRequestsAndMissingRelatedRecords() {
    CommentTestData.Ids ids = testData.createAuthorAndTask();
    CommentTestData.Ids otherTaskIds = testData.createAuthorAndTask();
    auth.signInAs(ids.authorId());

    given()
        .contentType(ContentType.JSON)
        .body(
            "{\"content\":\" \",\"authorId\":"
                + ids.authorId()
                + ",\"taskId\":"
                + ids.taskId()
                + "}")
        .when()
        .post("/comments")
        .then()
        .statusCode(400);

    given()
        .contentType(ContentType.JSON)
        .body("{\"content\":\"comment\",\"taskId\":999999999}")
        .when()
        .post("/comments")
        .then()
        .statusCode(404);

    given()
        .contentType(ContentType.JSON)
        .body("{\"content\":\"comment\",\"authorId\":999999999,\"taskId\":" + ids.taskId() + "}")
        .when()
        .post("/comments")
        .then()
        .statusCode(403);

    given().when().delete("/comments/" + Long.MAX_VALUE).then().statusCode(404);

    long parentId =
        given()
            .contentType(ContentType.JSON)
            .body(
                "{\"content\":\"parent\",\"authorId\":"
                    + ids.authorId()
                    + ",\"taskId\":"
                    + ids.taskId()
                    + "}")
            .when()
            .post("/comments")
            .then()
            .statusCode(201)
            .extract()
            .jsonPath()
            .getLong("commentId");

    given()
        .contentType(ContentType.JSON)
        .body(
            "{\"content\":\"wrong task reply\",\"authorId\":"
                + ids.authorId()
                + ",\"taskId\":"
                + otherTaskIds.taskId()
                + ",\"parentCommentId\":"
                + parentId
                + "}")
        .when()
        .post("/comments")
        .then()
        .statusCode(400);

    long replyId =
        given()
            .contentType(ContentType.JSON)
            .body(
                "{\"content\":\"reply\",\"authorId\":"
                    + ids.authorId()
                    + ",\"taskId\":"
                    + ids.taskId()
                    + ",\"parentCommentId\":"
                    + parentId
                    + "}")
            .when()
            .post("/comments")
            .then()
            .statusCode(201)
            .extract()
            .jsonPath()
            .getLong("commentId");

    given()
        .contentType(ContentType.JSON)
        .body(
            "{\"content\":\"parent\",\"authorId\":"
                + ids.authorId()
                + ",\"taskId\":"
                + ids.taskId()
                + ",\"parentCommentId\":"
                + replyId
                + "}")
        .when()
        .put("/comments/" + parentId)
        .then()
        .statusCode(400);
  }
}
