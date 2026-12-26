package com.organizer.application.task;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.organizer.application.port.out.EventPublisherPort;
import com.organizer.application.port.out.TaskInstanceRepository;
import com.organizer.application.workspace.WorkspaceAuthorizationService;
import com.organizer.coreconfig.error.ConflictException;
import com.organizer.coreconfig.error.ForbiddenException;
import com.organizer.coreconfig.error.NotFoundException;
import com.organizer.coreconfig.id.TaskDefinitionId;
import com.organizer.coreconfig.id.TaskInstanceId;
import com.organizer.coreconfig.id.UserId;
import com.organizer.coreconfig.id.WorkspaceId;
import com.organizer.domain.event.ChangeType;
import com.organizer.domain.event.TaskInstanceChangedEvent;
import com.organizer.domain.task.TaskInstance;
import com.organizer.domain.task.TaskStatus;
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
class ReopenTaskInstanceUseCaseImplTest {

  @Mock WorkspaceAuthorizationService workspaceAuthorizationService;
  @Mock TaskInstanceRepository taskInstanceRepository;
  @Mock EventPublisherPort eventPublisher;

  private static final UserId ACTING_USER_ID = new UserId(UUID.randomUUID());
  private static final WorkspaceId WORKSPACE_ID = new WorkspaceId(UUID.randomUUID());
  private static final Clock FIXED_CLOCK =
      Clock.fixed(Instant.parse("2026-01-01T09:00:00Z"), ZoneOffset.UTC);
  private static final Clock LATER_FIXED_CLOCK =
      Clock.fixed(Instant.parse("2026-01-01T18:00:00Z"), ZoneOffset.UTC);

  private static final TaskInstance TODO_TASK_INSTANCE =
      new TaskInstance(
          new TaskInstanceId(UUID.randomUUID()),
          WORKSPACE_ID,
          new TaskDefinitionId(UUID.randomUUID()),
          null,
          TaskStatus.TODO,
          null,
          null,
          FIXED_CLOCK.instant());

  private static final TaskInstance DONE_TASK_INSTANCE =
      new TaskInstance(
          new TaskInstanceId(UUID.randomUUID()),
          WORKSPACE_ID,
          new TaskDefinitionId(UUID.randomUUID()),
          null,
          TaskStatus.DONE,
          ACTING_USER_ID,
          LATER_FIXED_CLOCK.instant(),
          FIXED_CLOCK.instant());

  private ReopenTaskInstanceUseCaseImpl useCase;

  @BeforeEach
  void setup() {
    useCase =
        new ReopenTaskInstanceUseCaseImpl(
            workspaceAuthorizationService, taskInstanceRepository, eventPublisher);
  }

  @Test
  void nonMemberIsForbiddenAndNothingIsRead() {
    doThrow(new ForbiddenException("Not a member"))
        .when(workspaceAuthorizationService)
        .requireMember(ACTING_USER_ID, WORKSPACE_ID);

    assertThatThrownBy(() -> useCase.execute(ACTING_USER_ID, WORKSPACE_ID, TODO_TASK_INSTANCE.id()))
        .isInstanceOf(ForbiddenException.class)
        .hasMessage("Not a member");

    verifyNoInteractions(taskInstanceRepository);
    verifyNoInteractions(eventPublisher);
  }

  @Test
  void crossWorkspaceInstanceIsNotFound() {
    when(taskInstanceRepository.findByIdAndWorkspace(TODO_TASK_INSTANCE.id(), WORKSPACE_ID))
        .thenReturn(Optional.empty());

    assertThatThrownBy(() -> useCase.execute(ACTING_USER_ID, WORKSPACE_ID, TODO_TASK_INSTANCE.id()))
        .isInstanceOf(NotFoundException.class)
        .hasMessage("Task instance not found");

    verify(taskInstanceRepository, never()).save(any());
    verifyNoInteractions(eventPublisher);
  }

  @Test
  void reopenClearsCompletionAndPublishesUpdated() {
    when(taskInstanceRepository.findByIdAndWorkspace(DONE_TASK_INSTANCE.id(), WORKSPACE_ID))
        .thenReturn(Optional.of(DONE_TASK_INSTANCE));

    when(taskInstanceRepository.save(any())).thenAnswer(call -> call.getArgument(0));

    TaskInstance uncompletedTask =
        useCase.execute(ACTING_USER_ID, WORKSPACE_ID, DONE_TASK_INSTANCE.id());

    assertThat(uncompletedTask.status()).isEqualTo(TaskStatus.TODO);
    assertThat(uncompletedTask.completedAt()).isNull();
    assertThat(uncompletedTask.completedBy()).isNull();

    verify(taskInstanceRepository).save(uncompletedTask);
    verify(eventPublisher)
        .publish(TaskInstanceChangedEvent.of(ChangeType.UPDATED, uncompletedTask));
  }

  @Test
  void reopeningANotDoneInstanceIsAConflict() {
    when(taskInstanceRepository.findByIdAndWorkspace(TODO_TASK_INSTANCE.id(), WORKSPACE_ID))
        .thenReturn(Optional.of(TODO_TASK_INSTANCE));

    assertThatThrownBy(() -> useCase.execute(ACTING_USER_ID, WORKSPACE_ID, TODO_TASK_INSTANCE.id()))
        .isInstanceOf(ConflictException.class)
        .hasMessage("Only a completed task can be reopened");

    verify(taskInstanceRepository, never()).save(any());
    verifyNoInteractions(eventPublisher);
  }
}
