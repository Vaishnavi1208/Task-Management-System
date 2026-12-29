package org.acme.task.service;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.NotFoundException;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.acme.board.entity.Backlog;
import org.acme.board.entity.Board;
import org.acme.sprint.entity.Sprint;
import org.acme.task.dto.TaskPage;
import org.acme.task.dto.TaskPatchRequest;
import org.acme.task.dto.TaskRequest;
import org.acme.task.dto.TaskResponse;
import org.acme.task.dto.TaskSearch;
import org.acme.task.dto.TaskSummary;
import org.acme.task.entity.Task;
import org.acme.task.entity.TaskStatus;
import org.acme.task.repository.TaskRepository;
import org.acme.users.entity.User;
import org.acme.users.repository.UserRepository;
import org.hibernate.Hibernate;

@ApplicationScoped
public class TaskService {

  private final TaskRepository taskRepository;
  private final UserRepository userRepository;

  public TaskService(TaskRepository taskRepository, UserRepository userRepository) {
    this.taskRepository = taskRepository;
    this.userRepository = userRepository;
  }

  @Transactional
  public TaskResponse create(TaskRequest taskRequest) {
    User creator = findCreator(taskRequest);
    Set<User> assignees = findAssignees(taskRequest.getAssigneeIds());
    Set<Board> boards = findTaskBoards(taskRequest.getBoardIds());

    Task task = new Task();
    task.setTitle(taskRequest.getTitle());
    task.setDescription(taskRequest.getDescription());
    task.setStatus(taskRequest.getStatus() == null ? TaskStatus.NEW : taskRequest.getStatus());
    task.setCreator(creator);
    task.setCreatedAt(LocalDateTime.now());
    task.setDueDate(taskRequest.getDueDate());
    task.getAssignees().addAll(assignees);
    associateBoards(task, boards);

    taskRepository.save(task);
    return TaskResponse.from(task);
  }

  @Transactional
  public List<TaskResponse> getAll(Long boardId) {
    validateTaskBoardId(boardId);
    return taskRepository.findAllByBoardId(boardId).stream().map(TaskResponse::from).toList();
  }

  @Transactional
  public TaskPage search(TaskSearch search) {
    LocalDateTime now = LocalDateTime.now();
    List<TaskResponse> tasks =
        taskRepository.search(search, now).stream().map(TaskResponse::from).toList();
    return new TaskPage(tasks, search.page(), search.size(), taskRepository.count(search, now));
  }

  @Transactional
  public TaskSummary summarize() {
    return new TaskSummary(taskRepository.countByStatus(), taskRepository.countByBoard());
  }

  @Transactional
  public TaskResponse getById(Long taskId) {
    return TaskResponse.from(findTaskById(taskId));
  }

  @Transactional
  public TaskResponse update(Long taskId, TaskRequest taskRequest) {
    Task task = findTaskById(taskId);
    validateUpdateRequest(taskRequest);
    Set<User> assignees = findAssignees(taskRequest.getAssigneeIds());
    Set<Board> boards = findTaskBoards(taskRequest.getBoardIds());

    task.setTitle(taskRequest.getTitle());
    task.setDescription(taskRequest.getDescription());
    task.setStatus(taskRequest.getStatus());
    task.setDueDate(taskRequest.getDueDate());
    replaceAssignees(task, assignees);
    replaceBoards(task, boards);
    task.setUpdatedAt(LocalDateTime.now());
    return TaskResponse.from(task);
  }

  @Transactional
  public TaskResponse partiallyUpdate(Long taskId, TaskPatchRequest taskRequest) {
    Task task = findTaskById(taskId);
    validatePatchRequest(taskRequest);
    applyPatch(task, taskRequest);
    task.setUpdatedAt(LocalDateTime.now());
    return TaskResponse.from(task);
  }

  @Transactional
  public TaskResponse delete(Long taskId) {
    Task task = findTaskById(taskId);
    TaskResponse response = TaskResponse.from(task);
    removeFromBoards(task);
    taskRepository.delete(task);
    return response;
  }

  private void requireTaskRequest(TaskRequest taskRequest) {
    if (taskRequest == null) {
      throw new BadRequestException("Task data is required");
    }
  }

  private User findCreator(TaskRequest taskRequest) {
    requireTaskRequest(taskRequest);
    validateId(taskRequest.getCreatorId(), "creatorId");
    return userRepository
        .findById(taskRequest.getCreatorId())
        .orElseThrow(() -> new NotFoundException("Creator user not found"));
  }

  private void validateUpdateRequest(TaskRequest taskRequest) {
    requireTaskRequest(taskRequest);
    if (taskRequest.getStatus() == null) {
      throw new BadRequestException("A status is required when updating a task");
    }
  }

  private void validatePatchRequest(TaskPatchRequest taskRequest) {
    if (taskRequest == null) {
      throw new BadRequestException("Task patch data is required");
    }
  }

  private void validateTaskBoardId(Long boardId) {
    validateId(boardId, "boardId");
    Board board = taskRepository.findBoardById(boardId);
    if (board == null) {
      throw new NotFoundException("Board not found");
    }
    validateTaskBoard(board);
  }

  private Set<Long> validateIds(Long[] ids, String fieldName, boolean required) {
    if (ids == null || ids.length == 0) {
      if (required) {
        throw new BadRequestException("At least one " + fieldName + " value is required");
      }
      return Set.of();
    }

    Set<Long> validatedIds = new HashSet<>();
    for (Long id : ids) {
      validateId(id, fieldName);
      validatedIds.add(id);
    }
    return validatedIds;
  }

  private void validateId(Long id, String fieldName) {
    if (id == null || id <= 0) {
      throw new BadRequestException("All " + fieldName + " values must be positive numbers");
    }
  }

  private Set<User> findAssignees(Set<Long> assigneeIds) {
    if (assigneeIds.isEmpty()) {
      return new HashSet<>();
    }

    Set<User> assignees = userRepository.findByIds(assigneeIds);
    if (assignees.size() != assigneeIds.size()) {
      throw new NotFoundException("One or more assignees were not found");
    }
    return assignees;
  }

  private Set<User> findAssignees(Long[] assigneeIds) {
    return findAssignees(validateIds(assigneeIds, "assigneeIds", false));
  }

  private Set<Board> findTaskBoards(Set<Long> boardIds) {
    Set<Board> boards = taskRepository.findBoardsByIds(boardIds);
    if (boards.size() != boardIds.size()) {
      throw new NotFoundException("One or more boards were not found");
    }
    boards.forEach(this::validateTaskBoard);
    return boards;
  }

  private Set<Board> findTaskBoards(Long[] boardIds) {
    return findTaskBoards(validateIds(boardIds, "boardIds", true));
  }

  private void applyPatch(Task task, TaskPatchRequest taskRequest) {
    if (taskRequest.isTitlePresent()) {
      task.setTitle(taskRequest.getTitle());
    }
    if (taskRequest.isDescriptionPresent()) {
      task.setDescription(taskRequest.getDescription());
    }
    if (taskRequest.isStatusPresent()) {
      if (taskRequest.getStatus() == null) {
        throw new BadRequestException("status cannot be null");
      }
      task.setStatus(taskRequest.getStatus());
    }
    if (taskRequest.isDueDatePresent()) {
      task.setDueDate(taskRequest.getDueDate());
    }
    if (taskRequest.isAssigneeIdsPresent()) {
      replaceAssignees(task, findAssignees(taskRequest.getAssigneeIds()));
    }
    if (taskRequest.isBoardIdsPresent()) {
      replaceBoards(task, findTaskBoards(taskRequest.getBoardIds()));
    }
  }

  private void validateTaskBoard(Board board) {
    if (!(board instanceof Backlog) && !(board instanceof Sprint)) {
      throw new BadRequestException("Tasks can only be associated with a backlog or sprint");
    }
  }

  private void replaceBoards(Task task, Set<Board> boards) {
    removeFromBoards(task);
    associateBoards(task, boards);
  }

  // The board side only mirrors the relationship. Keep it in step when it is in memory already, but
  // do not load a whole board for it.
  private void removeFromBoards(Task task) {
    for (Board previousBoard : task.getBoards()) {
      if (Hibernate.isInitialized(previousBoard.getTasks())) {
        previousBoard.getTasks().remove(task);
      }
    }
    task.getBoards().clear();
  }

  private void associateBoards(Task task, Set<Board> boards) {
    for (Board board : boards) {
      if (Hibernate.isInitialized(board.getTasks())) {
        board.getTasks().add(task);
      }
      task.getBoards().add(board);
    }
  }

  private void replaceAssignees(Task task, Set<User> assignees) {
    task.getAssignees().clear();
    task.getAssignees().addAll(assignees);
  }

  private Task findTaskById(Long taskId) {
    validateId(taskId, "taskId");
    Task task = taskRepository.findById(taskId);
    if (task == null) {
      throw new NotFoundException("Task not found");
    }
    return task;
  }
}
