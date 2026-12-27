package com.organizer.application.task;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.organizer.application.port.out.TaskDefinitionRepository;
import com.organizer.application.workspace.WorkspaceAuthorizationService;
import com.organizer.coreconfig.error.ForbiddenException;
import com.organizer.coreconfig.id.TaskDefinitionId;
import com.organizer.coreconfig.id.UserId;
import com.organizer.coreconfig.id.WorkspaceId;
import com.organizer.domain.task.TaskDefinition;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GetTaskDefinitionUseCaseImplTest {

  @Mock WorkspaceAuthorizationService workspaceAuthorizationService;
  @Mock TaskDefinitionRepository taskDefinitionRepository;

  private static final UserId CALLING_USER = new UserId(UUID.randomUUID());
  private static final WorkspaceId WORKSPACE_ID = new WorkspaceId(UUID.randomUUID());

  private static final Clock FIXED_CLOCK =
      Clock.fixed(Instant.parse("2026-01-01T09:00:00Z"), ZoneOffset.UTC);
  private static final TaskDefinition DEFINITION =
      TaskDefinition.createOneOff(
          new TaskDefinitionId(UUID.randomUUID()),
          WORKSPACE_ID,
          "Chore",
          null,
          null,
          null,
          CALLING_USER,
          FIXED_CLOCK);

  private GetTaskDefinitionUseCaseImpl useCase;

  @BeforeEach
  void setup() {
    this.useCase =
        new GetTaskDefinitionUseCaseImpl(workspaceAuthorizationService, taskDefinitionRepository);
  }

  @Test
  void returnsTheDefinitionForAMember() {
    when(taskDefinitionRepository.findWorkspaceIdOf(DEFINITION.id()))
        .thenReturn(Optional.of(WORKSPACE_ID));
    when(taskDefinitionRepository.findByIdAndWorkspace(DEFINITION.id(), WORKSPACE_ID))
        .thenReturn(Optional.of(DEFINITION));

    Optional<TaskDefinition> result = useCase.execute(CALLING_USER, DEFINITION.id());

    verify(workspaceAuthorizationService).requireMember(CALLING_USER, WORKSPACE_ID);
    assertThat(result).contains(DEFINITION);
  }

  @Test
  void nonMemberGetsEmptyAndContentIsNeverRead() {
    when(taskDefinitionRepository.findWorkspaceIdOf(DEFINITION.id()))
        .thenReturn(Optional.of(WORKSPACE_ID));
    doThrow(new ForbiddenException("Not a member"))
        .when(workspaceAuthorizationService)
        .requireMember(CALLING_USER, WORKSPACE_ID);

    Optional<TaskDefinition> result = useCase.execute(CALLING_USER, DEFINITION.id());

    assertThat(result).isEmpty();
    verify(taskDefinitionRepository, never()).findByIdAndWorkspace(any(), any());
  }

  @Test
  void unknownIdGetsEmptyWithoutAnAuthorizationCheck() {
    when(taskDefinitionRepository.findWorkspaceIdOf(DEFINITION.id())).thenReturn(Optional.empty());

    Optional<TaskDefinition> result = useCase.execute(CALLING_USER, DEFINITION.id());

    assertThat(result).isEmpty();

    verifyNoInteractions(workspaceAuthorizationService);
    verify(taskDefinitionRepository, never()).findByIdAndWorkspace(any(), any());
  }
}
