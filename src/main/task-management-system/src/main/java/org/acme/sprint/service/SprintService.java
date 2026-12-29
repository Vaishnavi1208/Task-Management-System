package org.acme.sprint.service;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.acme.sprint.dto.SprintDto;
import org.acme.sprint.entity.Sprint;
import org.acme.sprint.entity.SprintStatus;
import org.acme.sprint.repository.SprintRepository;

@ApplicationScoped
public class SprintService {

  private final SprintRepository sprintRepository;

  public SprintService(SprintRepository sprintRepository) {
    this.sprintRepository = sprintRepository;
  }

  @Transactional
  public Sprint createSprint(SprintDto request) {
    validateDates(request);
    Sprint sprint =
        new Sprint(
            request.getName(), request.getGoal(), request.getStartDate(), request.getEndDate());
    if (request.getStatus() != null) {
      sprint.setStatus(request.getStatus());
    }
    sprintRepository.save(sprint);
    return sprint;
  }

  @Transactional
  public List<Sprint> getAllSprints() {
    return sprintRepository.findAll();
  }

  @Transactional
  public Sprint getSprintById(Long sprintId) {
    return sprintRepository.findById(sprintId);
  }

  @Transactional
  public Optional<Sprint> updateSprint(Long sprintId, SprintDto request) {
    validateDates(request);
    Sprint sprint = sprintRepository.findById(sprintId);
    if (sprint == null) {
      return Optional.empty();
    }

    sprint.setName(request.getName());
    sprint.setGoal(request.getGoal());
    sprint.setStartDate(request.getStartDate());
    sprint.setEndDate(request.getEndDate());
    sprint.setStatus(request.getStatus());
    return Optional.of(sprint);
  }

  @Transactional
  public Optional<Sprint> partiallyUpdateSprint(Long sprintId, SprintDto request) {
    if (request == null) {
      throw new BadRequestException("Sprint data is required");
    }
    Sprint sprint = sprintRepository.findById(sprintId);
    if (sprint == null) {
      return Optional.empty();
    }

    validateDates(
        request.getStartDate() == null ? sprint.getStartDate() : request.getStartDate(),
        request.getEndDate() == null ? sprint.getEndDate() : request.getEndDate());

    if (request.getName() != null) {
      sprint.setName(request.getName());
    }
    if (request.getGoal() != null) {
      sprint.setGoal(request.getGoal());
    }
    if (request.getStartDate() != null) {
      sprint.setStartDate(request.getStartDate());
    }
    if (request.getEndDate() != null) {
      sprint.setEndDate(request.getEndDate());
    }
    if (request.getStatus() != null) {
      sprint.setStatus(request.getStatus());
    }
    return Optional.of(sprint);
  }

  /**
   * Closes the sprint. Its unfinished tasks move to the given sprint, or return to their backlog
   * when that is null.
   */
  @Transactional
  public Optional<Sprint> completeSprint(Long sprintId, Long moveTo) {
    sprintRepository.lock(
        moveTo == null ? Set.of(sprintId) : new HashSet<>(List.of(sprintId, moveTo)));
    Sprint sprint = sprintRepository.findById(sprintId);
    if (sprint == null) {
      return Optional.empty();
    }
    if (moveTo == null) {
      returnToBacklog(sprintId, true);
    } else {
      requireOpenTarget(sprint, moveTo);
      sprintRepository.addUnfinishedTasksTo(moveTo, sprintId);
    }
    sprintRepository.removeTasks(sprintId, true);
    sprint.setStatus(SprintStatus.COMPLETED);
    return Optional.of(sprint);
  }

  /** Returns the tasks to their backlog, so that none is left without a board. */
  @Transactional
  public boolean deleteSprint(Long sprintId) {
    sprintRepository.lock(Set.of(sprintId));
    Sprint sprint = sprintRepository.findById(sprintId);
    if (sprint == null) {
      return false;
    }
    returnToBacklog(sprintId, false);
    sprintRepository.removeTasks(sprintId, false);
    sprintRepository.delete(sprint);
    return true;
  }

  /** Tasks that only ever were in sprints go to the first backlog. */
  private void returnToBacklog(Long sprintId, boolean onlyUnfinished) {
    if (sprintRepository.hasTasksWithoutBacklog(sprintId, onlyUnfinished)) {
      Long backlogId =
          sprintRepository
              .findFirstBacklogId()
              .orElseThrow(() -> conflict("Create a backlog first, for the tasks of this sprint"));
      sprintRepository.addTasksWithoutBacklogTo(backlogId, sprintId, onlyUnfinished);
    }
  }

  private void requireOpenTarget(Sprint sprint, Long moveTo) {
    if (moveTo.equals(sprint.getBoardId())) {
      throw new BadRequestException("moveTo must be another sprint");
    }
    Sprint target = sprintRepository.findById(moveTo);
    if (target == null) {
      throw new NotFoundException("The sprint to move tasks to was not found");
    }
    if (target.getStatus() == SprintStatus.COMPLETED) {
      throw conflict("The sprint to move tasks to is already completed");
    }
  }

  private static WebApplicationException conflict(String message) {
    return new WebApplicationException(message, Response.Status.CONFLICT);
  }

  private void validateDates(SprintDto request) {
    if (request == null) {
      throw new BadRequestException("Sprint data is required");
    }
    validateDates(request.getStartDate(), request.getEndDate());
  }

  private void validateDates(java.time.LocalDate startDate, java.time.LocalDate endDate) {
    if (startDate != null && endDate != null && endDate.isBefore(startDate)) {
      throw new BadRequestException("Sprint end date must not be before start date");
    }
  }
}
