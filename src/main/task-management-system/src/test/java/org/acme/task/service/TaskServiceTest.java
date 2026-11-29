package org.acme.task.service;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.NotFoundException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import org.acme.board.entity.Backlog;
import org.acme.board.entity.Board;
import org.acme.sprint.entity.Sprint;
import org.acme.task.dto.TaskPatchRequest;
import org.acme.task.dto.TaskRequest;
import org.acme.task.dto.TaskResponse;
import org.acme.task.entity.Task;
import org.acme.task.entity.TaskStatus;
import org.acme.users.entity.User;
import org.junit.jupiter.api.Test;

@QuarkusTest
class TaskServiceTest {

  @Inject EntityManager entityManager;

  @Inject TaskService taskService;

  @Test
  @TestTransaction
  void createsTaskWithOptionalFieldsNullAndDefaultsStatusToNew() {
    User creator = persistUser("creator-default");
    Backlog backlog = persistBacklog("backlog-default");
    TaskRequest request = new TaskRequest();
    request.setCreatorId(creator.getUserId());
    request.setBoardIds(new Long[] {backlog.getBoardId()});

    LocalDateTime beforeCreate = LocalDateTime.now();
    TaskResponse response = taskService.create(request);

    assertNotNull(response.getTaskId());
    assertNull(response.getTitle());
    assertNull(response.getDescription());
    assertEquals(TaskStatus.NEW, response.getStatus());
    assertEquals(creator.getUserId(), response.getCreatorId());
    assertArrayEquals(new Long[0], response.getAssigneeIds());
    assertArrayEquals(new Long[] {backlog.getBoardId()}, response.getBoardIds());
    assertNotNull(response.getCreatedAt());
    assertFalse(response.getCreatedAt().isBefore(beforeCreate));
    assertFalse(response.getCreatedAt().isAfter(LocalDateTime.now()));
    assertNull(response.getDueDate());

    Task persistedTask = entityManager.find(Task.class, response.getTaskId());
    assertTrue(backlog.getTasks().contains(persistedTask));
  }

  @Test
  @TestTransaction
  void createsTaskWithMultipleAssigneesAndBacklogAndSprintBoards() {
    User creator = persistUser("creator-multiple");
    User firstAssignee = persistUser("assignee-first");
    User secondAssignee = persistUser("assignee-second");
    Backlog backlog = persistBacklog("backlog-multiple");
    Sprint sprint =
        new Sprint("sprint-multiple", "sprint goal", LocalDate.now(), LocalDate.now().plusDays(7));
    entityManager.persist(sprint);
    entityManager.flush();

    LocalDateTime dueDate = LocalDateTime.of(2026, 12, 15, 17, 30);
    TaskRequest request = new TaskRequest();
    request.setTitle("Implement task creation");
    request.setDescription("Persist the task and its relationships");
    request.setStatus(TaskStatus.IN_PROGRESS);
    request.setCreatorId(creator.getUserId());
    request.setAssigneeIds(new Long[] {firstAssignee.getUserId(), secondAssignee.getUserId()});
    request.setBoardIds(new Long[] {backlog.getBoardId(), sprint.getBoardId()});
    request.setDueDate(dueDate);

    TaskResponse response = taskService.create(request);

    assertEquals("Implement task creation", response.getTitle());
    assertEquals("Persist the task and its relationships", response.getDescription());
    assertEquals(TaskStatus.IN_PROGRESS, response.getStatus());
    assertEquals(creator.getUserId(), response.getCreatorId());
    assertEquals(2, response.getAssigneeIds().length);
    assertTrue(Arrays.asList(response.getAssigneeIds()).contains(firstAssignee.getUserId()));
    assertTrue(Arrays.asList(response.getAssigneeIds()).contains(secondAssignee.getUserId()));
    assertEquals(2, response.getBoardIds().length);
    assertTrue(Arrays.asList(response.getBoardIds()).contains(backlog.getBoardId()));
    assertTrue(Arrays.asList(response.getBoardIds()).contains(sprint.getBoardId()));
    assertEquals(dueDate, response.getDueDate());
    assertTrue(
        backlog.getTasks().stream()
            .anyMatch(task -> task.getTaskId().equals(response.getTaskId())));
    assertTrue(
        sprint.getTasks().stream().anyMatch(task -> task.getTaskId().equals(response.getTaskId())));
  }

  @Test
  @TestTransaction
  void rejectsCreateRequestWithoutCreatorOrBoards() {
    assertThrows(BadRequestException.class, () -> taskService.create(new TaskRequest()));
  }

  @Test
  @TestTransaction
  void rejectsUnknownCreator() {
    Backlog backlog = persistBacklog("backlog-unknown-creator");
    TaskRequest request = createRequest(Long.MAX_VALUE, backlog.getBoardId());

    assertThrows(NotFoundException.class, () -> taskService.create(request));
  }

  @Test
  @TestTransaction
  void rejectsUnknownAssigneeInsteadOfSilentlyDroppingIt() {
    User creator = persistUser("creator-unknown-assignee");
    Backlog backlog = persistBacklog("backlog-unknown-assignee");
    TaskRequest request = createRequest(creator.getUserId(), backlog.getBoardId());
    request.setAssigneeIds(new Long[] {Long.MAX_VALUE});

    assertThrows(NotFoundException.class, () -> taskService.create(request));
  }

  @Test
  @TestTransaction
  void rejectsPartiallyUnknownBoardIds() {
    User creator = persistUser("creator-unknown-board");
    Backlog backlog = persistBacklog("backlog-known-board");
    TaskRequest request = createRequest(creator.getUserId(), backlog.getBoardId(), Long.MAX_VALUE);

    assertThrows(NotFoundException.class, () -> taskService.create(request));
  }

  @Test
  @TestTransaction
  void rejectsGenericBoard() {
    User creator = persistUser("creator-generic-board");
    Board board = new Board("generic-board");
    entityManager.persist(board);
    entityManager.flush();

    assertThrows(
        BadRequestException.class,
        () -> taskService.create(createRequest(creator.getUserId(), board.getBoardId())));
  }

  @Test
  @TestTransaction
  void getAllReturnsOnlyTasksForRequestedBoard() {
    User creator = persistUser("creator-filter");
    Backlog requestedBoard = persistBacklog("backlog-filter-requested");
    Backlog otherBoard = persistBacklog("backlog-filter-other");
    TaskResponse expected =
        taskService.create(createRequest(creator.getUserId(), requestedBoard.getBoardId()));
    taskService.create(createRequest(creator.getUserId(), otherBoard.getBoardId()));

    var tasks = taskService.getAll(requestedBoard.getBoardId());

    assertEquals(1, tasks.size());
    assertEquals(expected.getTaskId(), tasks.get(0).getTaskId());
  }

  @Test
  @TestTransaction
  void partiallyUpdatesSingleFieldWithoutRequiringCreatorOrBoardIds() {
    User creator = persistUser("creator-patch");
    Backlog backlog = persistBacklog("backlog-patch");
    TaskRequest createRequest = createRequest(creator.getUserId(), backlog.getBoardId());
    createRequest.setTitle("Before");
    createRequest.setDescription("Keep this description");
    createRequest.setStatus(TaskStatus.IN_PROGRESS);
    createRequest.setDueDate(LocalDateTime.of(2026, 12, 15, 17, 30));
    TaskResponse created = taskService.create(createRequest);

    TaskPatchRequest patch = new TaskPatchRequest();
    patch.setTitle("After");
    TaskResponse updated = taskService.partiallyUpdate(created.getTaskId(), patch);

    assertEquals("After", updated.getTitle());
    assertEquals("Keep this description", updated.getDescription());
    assertEquals(TaskStatus.IN_PROGRESS, updated.getStatus());
    assertEquals(createRequest.getDueDate(), updated.getDueDate());
    assertArrayEquals(new Long[] {backlog.getBoardId()}, updated.getBoardIds());
  }

  @Test
  @TestTransaction
  void explicitlyNullPatchValuesClearNullableFields() {
    User creator = persistUser("creator-null-patch");
    User assignee = persistUser("assignee-null-patch");
    Backlog backlog = persistBacklog("backlog-null-patch");
    TaskRequest createRequest = createRequest(creator.getUserId(), backlog.getBoardId());
    createRequest.setTitle("Clear title");
    createRequest.setDescription("Clear description");
    createRequest.setAssigneeIds(new Long[] {assignee.getUserId()});
    createRequest.setDueDate(LocalDateTime.of(2026, 12, 15, 17, 30));
    TaskResponse created = taskService.create(createRequest);

    TaskPatchRequest patch = new TaskPatchRequest();
    patch.setTitle(null);
    patch.setDescription(null);
    patch.setAssigneeIds(null);
    patch.setDueDate(null);
    TaskResponse updated = taskService.partiallyUpdate(created.getTaskId(), patch);

    assertNull(updated.getTitle());
    assertNull(updated.getDescription());
    assertArrayEquals(new Long[0], updated.getAssigneeIds());
    assertNull(updated.getDueDate());
  }

  @Test
  @TestTransaction
  void rejectsExplicitNullStatusPatch() {
    User creator = persistUser("creator-null-status-patch");
    Backlog backlog = persistBacklog("backlog-null-status-patch");
    TaskResponse created =
        taskService.create(createRequest(creator.getUserId(), backlog.getBoardId()));
    TaskPatchRequest patch = new TaskPatchRequest();
    patch.setStatus(null);

    assertThrows(
        BadRequestException.class, () -> taskService.partiallyUpdate(created.getTaskId(), patch));
  }

  @Test
  @TestTransaction
  void updateReplacesBoardAndAssigneeAssociations() {
    User creator = persistUser("creator-update");
    User assignee = persistUser("assignee-update");
    Backlog oldBoard = persistBacklog("backlog-update-old");
    Backlog newBoard = persistBacklog("backlog-update-new");
    TaskRequest createRequest = createRequest(creator.getUserId(), oldBoard.getBoardId());
    createRequest.setAssigneeIds(new Long[] {assignee.getUserId()});
    TaskResponse created = taskService.create(createRequest);

    TaskRequest update = createRequest(creator.getUserId(), newBoard.getBoardId());
    update.setTitle("Updated");
    update.setStatus(TaskStatus.DONE);
    TaskResponse updated = taskService.update(created.getTaskId(), update);

    assertEquals("Updated", updated.getTitle());
    assertEquals(TaskStatus.DONE, updated.getStatus());
    assertArrayEquals(new Long[] {newBoard.getBoardId()}, updated.getBoardIds());
    assertArrayEquals(new Long[0], updated.getAssigneeIds());
    assertFalse(
        oldBoard.getTasks().stream().anyMatch(t -> t.getTaskId().equals(created.getTaskId())));
    assertTrue(
        newBoard.getTasks().stream().anyMatch(t -> t.getTaskId().equals(created.getTaskId())));
  }

  @Test
  @TestTransaction
  void rejectsUpdateWithoutStatus() {
    User creator = persistUser("creator-status-required");
    Backlog backlog = persistBacklog("backlog-status-required");
    TaskResponse created =
        taskService.create(createRequest(creator.getUserId(), backlog.getBoardId()));
    TaskRequest update = createRequest(creator.getUserId(), backlog.getBoardId());

    assertThrows(BadRequestException.class, () -> taskService.update(created.getTaskId(), update));
  }

  @Test
  @TestTransaction
  void missingTasksReturnNotFoundForUpdateAndPatch() {
    User creator = persistUser("creator-missing-task");
    Backlog backlog = persistBacklog("backlog-missing-task");
    TaskRequest request = createRequest(creator.getUserId(), backlog.getBoardId());
    request.setStatus(TaskStatus.NEW);
    TaskPatchRequest patch = new TaskPatchRequest();
    patch.setTitle("Update missing task");

    assertThrows(NotFoundException.class, () -> taskService.update(Long.MAX_VALUE, request));
    assertThrows(NotFoundException.class, () -> taskService.partiallyUpdate(Long.MAX_VALUE, patch));
  }

  @Test
  @TestTransaction
  void rejectsEmptyBoardListInPatch() {
    User creator = persistUser("creator-empty-board-patch");
    Backlog backlog = persistBacklog("backlog-empty-board-patch");
    TaskResponse created =
        taskService.create(createRequest(creator.getUserId(), backlog.getBoardId()));
    TaskPatchRequest patch = new TaskPatchRequest();
    patch.setBoardIds(new Long[0]);

    assertThrows(
        BadRequestException.class, () -> taskService.partiallyUpdate(created.getTaskId(), patch));
  }

  private TaskRequest createRequest(Long creatorId, Long... boardIds) {
    TaskRequest request = new TaskRequest();
    request.setCreatorId(creatorId);
    request.setBoardIds(boardIds);
    return request;
  }

  private User persistUser(String username) {
    User user = new User(username, "test-password");
    entityManager.persist(user);
    entityManager.flush();
    return user;
  }

  private Backlog persistBacklog(String name) {
    Backlog backlog = new Backlog(name);
    entityManager.persist(backlog);
    entityManager.flush();
    return backlog;
  }
}
