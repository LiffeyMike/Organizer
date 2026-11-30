package com.organizer.domain.task;

import com.organizer.coreconfig.error.ConflictException;
import com.organizer.coreconfig.error.ValidationException;
import com.organizer.coreconfig.id.TaskDefinitionId;
import com.organizer.coreconfig.id.UserId;
import com.organizer.coreconfig.id.WorkspaceId;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;

public record TaskDefinition(
    TaskDefinitionId id,
    WorkspaceId workspaceId,
    String title,
    String description,
    Integer effort,
    Priority priority,
    TaskDefinitionType type,
    RecurrenceRule recurrenceRule,
    TaskDefinitionId parentDefinitionId,
    UserId createdBy,
    Instant createdAt,
    Instant updatedAt,
    Instant archivedAt) {

  static final int MAX_TITLE_LENGTH = 255;

  public static TaskDefinition createOneOff(
      TaskDefinitionId id,
      WorkspaceId workspaceId,
      String title,
      String description,
      Integer effort,
      Priority priority,
      UserId createdBy,
      Clock clock) {
    return create(
        id,
        workspaceId,
        title,
        description,
        effort,
        priority,
        TaskDefinitionType.ONE_OFF,
        null,
        null,
        createdBy,
        clock);
  }

  public static TaskDefinition createSubtask(
      TaskDefinition parent,
      TaskDefinitionId id,
      String title,
      String description,
      Integer effort,
      Priority priority,
      UserId createdBy,
      Clock clock) {
    Objects.requireNonNull(parent, "parent");
    if (parent.isSubtask()) {
      throw new ValidationException("A subtask cannot have subtasks of its own");
    }

    if (!parent.isActive()) {
      throw new ConflictException("Cannot add a subtask to an archived task");
    }

    return create(
        id,
        parent.workspaceId(),
        title,
        description,
        effort,
        priority,
        parent.type(),
        null,
        parent.id(),
        createdBy,
        clock);
  }

  public static TaskDefinition createRecurring(
      TaskDefinitionId id,
      WorkspaceId workspaceId,
      String title,
      String description,
      Integer effort,
      Priority priority,
      RecurrenceRule rule,
      UserId createdBy,
      Clock clock) {
    return create(
        id,
        workspaceId,
        title,
        description,
        effort,
        priority,
        TaskDefinitionType.RECURRING,
        rule,
        null,
        createdBy,
        clock);
  }

  public TaskDefinition update(
      String title,
      String description,
      Integer effort,
      Priority priority,
      RecurrenceRule rule,
      Clock clock) {
    Objects.requireNonNull(clock, "clock");
    requireActive();
    requireRuleFits(type, parentDefinitionId, rule);
    return new TaskDefinition(
        id,
        workspaceId,
        validTitle(title),
        description,
        validateEffort(effort),
        priorityOrDefault(priority),
        type,
        rule,
        parentDefinitionId,
        createdBy,
        createdAt,
        clock.instant(),
        null);
  }

  public TaskDefinition archive(Clock clock) {
    Objects.requireNonNull(clock, "clock");
    requireActive();
    Instant now = clock.instant();
    return new TaskDefinition(
        id,
        workspaceId,
        title,
        description,
        effort,
        priority,
        type,
        recurrenceRule,
        parentDefinitionId,
        createdBy,
        createdAt,
        now,
        now);
  }

  public boolean isActive() {
    return archivedAt() == null;
  }

  public boolean isSubtask() {
    return parentDefinitionId() != null;
  }

  public boolean canHaveSubtasks() {
    return isActive() && !isSubtask();
  }

  public boolean followsParentSchedule() {
    return isSubtask() && type == TaskDefinitionType.RECURRING;
  }

  private void requireActive() {
    if (!isActive()) {
      throw new ConflictException("This task has been archived");
    }
  }

  private static TaskDefinition create(
      TaskDefinitionId id,
      WorkspaceId workspaceId,
      String title,
      String description,
      Integer effort,
      Priority priority,
      TaskDefinitionType type,
      RecurrenceRule rule,
      TaskDefinitionId parentDefinitionId,
      UserId createdBy,
      Clock clock) {
    Objects.requireNonNull(id, "id");
    Objects.requireNonNull(workspaceId, "workspaceId");
    Objects.requireNonNull(createdBy, "createdBy");
    Objects.requireNonNull(clock, "clock");
    requireRuleFits(type, parentDefinitionId, rule);
    Instant now = clock.instant();

    return new TaskDefinition(
        id,
        workspaceId,
        validTitle(title),
        description,
        validateEffort(effort),
        priorityOrDefault(priority),
        type,
        rule,
        parentDefinitionId,
        createdBy,
        now,
        now,
        null);
  }

  private static void requireRuleFits(
      TaskDefinitionType type, TaskDefinitionId parentDefinitionId, RecurrenceRule rule) {
    boolean needsRule = type == TaskDefinitionType.RECURRING && parentDefinitionId == null;
    if (needsRule && rule == null) {
      throw new ValidationException("Recurrence rule required for a recurring task");
    }

    if (!needsRule && rule != null) {
      String message =
          type == TaskDefinitionType.RECURRING
              ? "A recurring subtask follows its parent's schedule"
              : "Only recurring tasks have a recurrence rule";

      throw new ValidationException(message);
    }
  }

  private static String validTitle(String title) {
    if (title == null || title.isBlank()) {
      throw new ValidationException("Task title required");
    }

    String trimmed = title.trim();
    if (trimmed.codePointCount(0, trimmed.length()) > MAX_TITLE_LENGTH) {
      throw new ValidationException(
          "Task title must be at most " + MAX_TITLE_LENGTH + " characters");
    }

    return trimmed;
  }

  private static Integer validateEffort(Integer effort) {
    if (effort != null && (effort < 1 || effort > 10)) {
      throw new ValidationException("Effort must be between 1 and 10");
    }
    return effort;
  }

  private static Priority priorityOrDefault(Priority priority) {
    return priority == null ? Priority.LOW : priority;
  }
}
