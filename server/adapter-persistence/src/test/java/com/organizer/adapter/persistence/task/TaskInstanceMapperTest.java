package com.organizer.adapter.persistence.task;

import static org.assertj.core.api.Assertions.assertThat;

import com.organizer.coreconfig.id.TaskDefinitionId;
import com.organizer.coreconfig.id.TaskInstanceId;
import com.organizer.coreconfig.id.UserId;
import com.organizer.coreconfig.id.WorkspaceId;
import com.organizer.domain.task.TaskInstance;
import com.organizer.domain.task.TaskStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class TaskInstanceMapperTest {

  private final TaskInstanceMapper mapper = new TaskInstanceMapper();

  @Test
  void roundTripsTodoInstance() {
    TaskInstance instance =
        new TaskInstance(
            new TaskInstanceId(UUID.randomUUID()),
            new WorkspaceId(UUID.randomUUID()),
            new TaskDefinitionId(UUID.randomUUID()),
            null,
            TaskStatus.TODO,
            null,
            null,
            Instant.parse("2026-01-01T09:00:00Z"));

    TaskInstance roundTripped = mapper.toDomain(mapper.toEntity(instance));
    assertThat(roundTripped).isEqualTo(instance);
  }

  @Test
  void roundTripsDoneInstance() {
    TaskInstance instance =
        new TaskInstance(
            new TaskInstanceId(UUID.randomUUID()),
            new WorkspaceId(UUID.randomUUID()),
            new TaskDefinitionId(UUID.randomUUID()),
            LocalDate.parse("2026-01-01"),
            TaskStatus.DONE,
            new UserId(UUID.randomUUID()),
            Instant.parse("2026-01-02T12:00:00Z"),
            Instant.parse("2026-01-01T09:00:00Z"));

    TaskInstance roundTripped = mapper.toDomain(mapper.toEntity(instance));
    assertThat(roundTripped).isEqualTo(instance);
  }
}
