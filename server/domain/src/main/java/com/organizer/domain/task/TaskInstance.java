package com.organizer.domain.task;

import com.organizer.coreconfig.error.ConflictException;
import com.organizer.coreconfig.id.TaskDefinitionId;
import com.organizer.coreconfig.id.TaskInstanceId;
import com.organizer.coreconfig.id.UserId;
import com.organizer.coreconfig.id.WorkspaceId;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

public record TaskInstance(
    TaskInstanceId id,
    WorkspaceId workspaceId,
    TaskDefinitionId definitionId,
    LocalDate dueDate,
    TaskStatus status,
    UserId completedBy,
    Instant completedAt,
    Instant createdAt) {

  public static TaskInstance createFor(
      TaskInstanceId id, TaskDefinition definition, LocalDate dueDate, Clock clock) {
    Objects.requireNonNull(id, "id");
    Objects.requireNonNull(definition, "definition");
    Objects.requireNonNull(clock, "clock");

    if (!definition.isActive()) {
      throw new ConflictException("Cannot add an occurrence to an archived task");
    }

    if (definition.type() == TaskDefinitionType.RECURRING && dueDate == null) {
      throw new IllegalArgumentException("A recurring occurrence needs a due date");
    }

    return new TaskInstance(
        id,
        definition.workspaceId(),
        definition.id(),
        dueDate,
        TaskStatus.TODO,
        null,
        null,
        clock.instant());
  }

  public TaskInstance complete(UserId completedBy, Clock clock) {
    Objects.requireNonNull(completedBy, "completedBy");
    Objects.requireNonNull(clock, "clock");

    if (isDone()) {
      throw new ConflictException("This task is already complete");
    }

    return new TaskInstance(
        id,
        workspaceId,
        definitionId,
        dueDate,
        TaskStatus.DONE,
        completedBy,
        clock.instant(),
        createdAt);
  }

  public TaskInstance reopen() {
    if (!isDone()) {
      throw new ConflictException("Only a completed task can be reopened");
    }

    return new TaskInstance(
        id, workspaceId, definitionId, dueDate, TaskStatus.TODO, null, null, createdAt);
  }

  public boolean isDone() {
    return status == TaskStatus.DONE;
  }
}
