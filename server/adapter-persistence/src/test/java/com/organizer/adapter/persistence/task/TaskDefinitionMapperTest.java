package com.organizer.adapter.persistence.task;

import static org.assertj.core.api.Assertions.assertThat;

import com.organizer.coreconfig.id.TaskDefinitionId;
import com.organizer.coreconfig.id.UserId;
import com.organizer.coreconfig.id.WorkspaceId;
import com.organizer.domain.task.Priority;
import com.organizer.domain.task.RecurrenceRule;
import com.organizer.domain.task.TaskDefinition;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class TaskDefinitionMapperTest {

  private final Clock fixedClock =
      Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC);
  private final Clock laterClock =
      Clock.fixed(Instant.parse("2026-01-05T00:00:00Z"), ZoneOffset.UTC);

  private final TaskDefinitionMapper mapper = new TaskDefinitionMapper();

  @Test
  void roundTripsAOneOffTask() {
    TaskDefinition definition =
        TaskDefinition.createOneOff(
            new TaskDefinitionId(UUID.randomUUID()),
            new WorkspaceId(UUID.randomUUID()),
            "Exercise",
            "Leg day",
            9,
            Priority.HIGH,
            new UserId(UUID.randomUUID()),
            fixedClock);

    JpaTaskDefinition entity = mapper.toEntity(definition);
    TaskDefinition roundTripped = mapper.toDomain(entity);

    assertThat(roundTripped.id()).isEqualTo(definition.id());
    assertThat(roundTripped.workspaceId()).isEqualTo(definition.workspaceId());
    assertThat(roundTripped.title()).isEqualTo(definition.title());
    assertThat(roundTripped.description()).isEqualTo(definition.description());
    assertThat(roundTripped.type()).isEqualTo(definition.type());
    assertThat(roundTripped.effort()).isEqualTo(definition.effort());
    assertThat(roundTripped.priority()).isEqualTo(definition.priority());
    assertThat(roundTripped.createdBy()).isEqualTo(definition.createdBy());
    assertThat(roundTripped.createdAt()).isEqualTo(definition.createdAt());
    assertThat(roundTripped.updatedAt()).isEqualTo(definition.updatedAt());
    assertThat(roundTripped.archivedAt()).isEqualTo(definition.archivedAt());
    assertThat(roundTripped.recurrenceRule()).isEqualTo(definition.recurrenceRule());
    assertThat(roundTripped.parentDefinitionId()).isEqualTo(definition.parentDefinitionId());
  }

  @Test
  void roundTripsARecurringDefinitionWithNullOptionals() {
    TaskDefinition definition =
        TaskDefinition.createRecurring(
            new TaskDefinitionId(UUID.randomUUID()),
            new WorkspaceId(UUID.randomUUID()),
            "Water plants",
            null,
            null,
            Priority.MEDIUM,
            new RecurrenceRule("FREQ=WEEKLY", LocalDate.parse("2026-01-05")),
            new UserId(UUID.randomUUID()),
            fixedClock);

    JpaTaskDefinition entity = mapper.toEntity(definition);
    TaskDefinition roundTripped = mapper.toDomain(entity);

    assertThat(roundTripped.id()).isEqualTo(definition.id());
    assertThat(roundTripped.workspaceId()).isEqualTo(definition.workspaceId());
    assertThat(roundTripped.title()).isEqualTo(definition.title());
    assertThat(roundTripped.description()).isEqualTo(definition.description());
    assertThat(roundTripped.type()).isEqualTo(definition.type());
    assertThat(roundTripped.effort()).isEqualTo(definition.effort());
    assertThat(roundTripped.priority()).isEqualTo(definition.priority());
    assertThat(roundTripped.createdBy()).isEqualTo(definition.createdBy());
    assertThat(roundTripped.createdAt()).isEqualTo(definition.createdAt());
    assertThat(roundTripped.updatedAt()).isEqualTo(definition.updatedAt());
    assertThat(roundTripped.archivedAt()).isEqualTo(definition.archivedAt());
    assertThat(roundTripped.recurrenceRule()).isEqualTo(definition.recurrenceRule());
    assertThat(roundTripped.parentDefinitionId()).isEqualTo(definition.parentDefinitionId());
  }

  @Test
  void roundTripsARecurringSubtask() {
    TaskDefinition parent =
        TaskDefinition.createRecurring(
            new TaskDefinitionId(UUID.randomUUID()),
            new WorkspaceId(UUID.randomUUID()),
            "Water plants",
            null,
            null,
            Priority.MEDIUM,
            new RecurrenceRule("FREQ=WEEKLY", LocalDate.parse("2026-01-05")),
            new UserId(UUID.randomUUID()),
            fixedClock);

    TaskDefinition subtask =
        parent
            .createSubtask(
                new TaskDefinitionId(UUID.randomUUID()),
                "Show plant affection",
                "Tell it nice things",
                1,
                Priority.MEDIUM,
                new UserId(UUID.randomUUID()),
                fixedClock)
            .archive(laterClock);

    JpaTaskDefinition entity = mapper.toEntity(subtask);
    TaskDefinition roundTripped = mapper.toDomain(entity);

    assertThat(roundTripped.id()).isEqualTo(subtask.id());
    assertThat(roundTripped.workspaceId()).isEqualTo(subtask.workspaceId());
    assertThat(roundTripped.title()).isEqualTo(subtask.title());
    assertThat(roundTripped.description()).isEqualTo(subtask.description());
    assertThat(roundTripped.type()).isEqualTo(subtask.type());
    assertThat(roundTripped.effort()).isEqualTo(subtask.effort());
    assertThat(roundTripped.priority()).isEqualTo(subtask.priority());
    assertThat(roundTripped.createdBy()).isEqualTo(subtask.createdBy());
    assertThat(roundTripped.createdAt()).isEqualTo(subtask.createdAt());
    assertThat(roundTripped.updatedAt()).isEqualTo(subtask.updatedAt());
    assertThat(roundTripped.archivedAt()).isEqualTo(subtask.archivedAt());
    assertThat(roundTripped.recurrenceRule()).isEqualTo(subtask.recurrenceRule());
    assertThat(roundTripped.parentDefinitionId()).isEqualTo(subtask.parentDefinitionId());
  }
}
