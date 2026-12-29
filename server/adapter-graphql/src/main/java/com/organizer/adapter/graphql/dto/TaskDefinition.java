package com.organizer.adapter.graphql.dto;

import com.organizer.adapter.graphql.id.GlobalId;
import com.organizer.adapter.graphql.node.Node;
import com.organizer.domain.task.Priority;
import com.organizer.domain.task.RecurrenceRule;
import com.organizer.domain.task.TaskDefinitionType;
import java.time.Instant;
import java.time.LocalDate;

public record TaskDefinition(
    String id,
    String title,
    String description,
    Integer effort,
    Priority priority,
    TaskDefinitionType type,
    String recurrenceRule,
    LocalDate recurrenceStart,
    Instant archivedAt,
    Instant createdAt,
    Instant updatedAt)
    implements Node {

  public static final String TYPE = "TaskDefinition";

  public static TaskDefinition from(com.organizer.domain.task.TaskDefinition definition) {
    RecurrenceRule rule = definition.recurrenceRule();
    return new TaskDefinition(
        GlobalId.encode(TYPE, definition.id().id()),
        definition.title(),
        definition.description(),
        definition.effort(),
        definition.priority(),
        definition.type(),
        rule == null ? null : rule.rrule(),
        rule == null ? null : rule.dtStart(),
        definition.archivedAt(),
        definition.createdAt(),
        definition.updatedAt());
  }
}
