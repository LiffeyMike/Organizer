package com.organizer.adapter.graphql.dto;

import com.organizer.adapter.graphql.id.GlobalId;
import com.organizer.adapter.graphql.node.Node;
import com.organizer.domain.task.TaskStatus;
import java.time.Instant;
import java.time.LocalDate;

public record TaskInstance(
    String id, LocalDate dueDate, TaskStatus status, Instant completedAt, Instant createdAt)
    implements Node {
  public static final String TYPE = "TaskInstance";

  public static TaskInstance from(com.organizer.domain.task.TaskInstance instance) {
    return new TaskInstance(
        GlobalId.encode(TYPE, instance.id().id()),
        instance.dueDate(),
        instance.status(),
        instance.completedAt(),
        instance.createdAt());
  }
}
