package com.organizer.application.task;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.organizer.application.port.out.TaskDefinitionRepository;
import com.organizer.coreconfig.id.TaskDefinitionId;
import com.organizer.coreconfig.id.UserId;
import com.organizer.coreconfig.id.WorkspaceId;
import com.organizer.domain.task.TaskDefinition;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ListTaskDefinitionsByIdsUseCaseImplTest {

  @Mock TaskDefinitionRepository taskDefinitionRepository;

  private ListTaskDefinitionsByIdsUseCaseImpl useCase;

  @BeforeEach
  void setup() {
    useCase = new ListTaskDefinitionsByIdsUseCaseImpl(taskDefinitionRepository);
  }

  @Test
  void delegatesToTheRepository() {
    WorkspaceId workspaceId = new WorkspaceId(UUID.randomUUID());
    UserId userId = new UserId(UUID.randomUUID());
    Clock fixedClock = Clock.fixed(Instant.parse("2026-01-01T09:00:00Z"), ZoneOffset.UTC);
    List<TaskDefinition> definitions =
        List.of(
            TaskDefinition.createOneOff(
                new TaskDefinitionId(UUID.randomUUID()),
                workspaceId,
                "A",
                null,
                null,
                null,
                userId,
                fixedClock),
            TaskDefinition.createOneOff(
                new TaskDefinitionId(UUID.randomUUID()),
                workspaceId,
                "B",
                null,
                null,
                null,
                userId,
                fixedClock));
    List<TaskDefinitionId> ids = definitions.stream().map(TaskDefinition::id).toList();
    when(taskDefinitionRepository.findAllByIdsAndWorkspace(ids, workspaceId))
        .thenReturn(definitions);

    List<TaskDefinition> result = useCase.execute(workspaceId, ids);

    assertThat(result).isSameAs(definitions);
  }
}
