package com.organizer.application.task;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.organizer.application.port.out.TaskInstanceRepository;
import com.organizer.application.workspace.WorkspaceAuthorizationService;
import com.organizer.coreconfig.error.ForbiddenException;
import com.organizer.coreconfig.id.TaskDefinitionId;
import com.organizer.coreconfig.id.TaskInstanceId;
import com.organizer.coreconfig.id.UserId;
import com.organizer.coreconfig.id.WorkspaceId;
import com.organizer.domain.task.TaskInstance;
import com.organizer.domain.task.TaskStatus;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GetTaskInstanceUseCaseImplTest {

  @Mock WorkspaceAuthorizationService workspaceAuthorizationService;
  @Mock TaskInstanceRepository taskInstanceRepository;

  private static final UserId CALLING_USER = new UserId(UUID.randomUUID());
  private static final WorkspaceId WORKSPACE_ID = new WorkspaceId(UUID.randomUUID());

  private static final TaskInstance TASK_INSTANCE =
      new TaskInstance(
          new TaskInstanceId(UUID.randomUUID()),
          WORKSPACE_ID,
          new TaskDefinitionId(UUID.randomUUID()),
          null,
          TaskStatus.TODO,
          null,
          null,
          Instant.parse("2026-01-01T09:00:00Z"));

  private GetTaskInstanceUseCaseImpl useCase;

  @BeforeEach
  void setup() {
    this.useCase =
        new GetTaskInstanceUseCaseImpl(workspaceAuthorizationService, taskInstanceRepository);
  }

  @Test
  void returnsTheInstanceForAMember() {
    when(taskInstanceRepository.findWorkspaceIdOf(TASK_INSTANCE.id()))
        .thenReturn(Optional.of(WORKSPACE_ID));
    when(taskInstanceRepository.findByIdAndWorkspace(TASK_INSTANCE.id(), WORKSPACE_ID))
        .thenReturn(Optional.of(TASK_INSTANCE));

    Optional<TaskInstance> result = useCase.execute(CALLING_USER, TASK_INSTANCE.id());

    verify(workspaceAuthorizationService).requireMember(CALLING_USER, WORKSPACE_ID);
    assertThat(result).contains(TASK_INSTANCE);
  }

  @Test
  void nonMemberGetsEmptyAndContentIsNeverRead() {
    when(taskInstanceRepository.findWorkspaceIdOf(TASK_INSTANCE.id()))
        .thenReturn(Optional.of(WORKSPACE_ID));

    doThrow(new ForbiddenException("Not a member"))
        .when(workspaceAuthorizationService)
        .requireMember(CALLING_USER, WORKSPACE_ID);

    Optional<TaskInstance> result = useCase.execute(CALLING_USER, TASK_INSTANCE.id());

    assertThat(result).isEmpty();

    verify(taskInstanceRepository, never()).findByIdAndWorkspace(any(), any());
  }

  @Test
  void unknownIdGetsEmptyWithoutAnAuthorizationCheck() {
    when(taskInstanceRepository.findWorkspaceIdOf(TASK_INSTANCE.id())).thenReturn(Optional.empty());

    Optional<TaskInstance> result = useCase.execute(CALLING_USER, TASK_INSTANCE.id());

    assertThat(result).isEmpty();

    verifyNoInteractions(workspaceAuthorizationService);
    verify(taskInstanceRepository, never()).findByIdAndWorkspace(any(), any());
  }
}
