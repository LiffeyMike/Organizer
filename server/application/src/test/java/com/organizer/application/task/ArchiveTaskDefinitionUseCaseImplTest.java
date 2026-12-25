package com.organizer.application.task;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.organizer.application.port.out.TaskDefinitionRepository;
import com.organizer.application.workspace.WorkspaceAuthorizationService;
import com.organizer.coreconfig.error.ConflictException;
import com.organizer.coreconfig.error.ForbiddenException;
import com.organizer.coreconfig.error.NotFoundException;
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
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.annotation.Transactional;

@ExtendWith(MockitoExtension.class)
class ArchiveTaskDefinitionUseCaseImplTest {

  @Mock WorkspaceAuthorizationService workspaceAuthorizationService;
  @Mock TaskDefinitionRepository taskDefinitionRepository;

  private static final UserId ACTING_USER_ID = new UserId(UUID.randomUUID());
  private static final WorkspaceId WORKSPACE = new WorkspaceId(UUID.randomUUID());

  private final TaskDefinition activeTaskDefinition =
      TaskDefinition.createOneOff(
          new TaskDefinitionId(UUID.randomUUID()),
          WORKSPACE,
          "Active task!",
          "Recondiser if this is needed",
          2,
          Priority.MEDIUM,
          ACTING_USER_ID,
          FIXED_CLOCK);

  private static final Clock FIXED_CLOCK =
      Clock.fixed(Instant.parse("2026-01-01T09:00:00Z"), ZoneOffset.UTC);

  private static final Clock ARCHIVAL_CLOCK =
      Clock.fixed(Instant.parse("2026-01-05T13:00:00Z"), ZoneOffset.UTC);

  private ArchiveTaskDefinitionUseCaseImpl useCase;

  @BeforeEach
  void setup() {
    useCase =
        new ArchiveTaskDefinitionUseCaseImpl(
            workspaceAuthorizationService, taskDefinitionRepository, ARCHIVAL_CLOCK);
  }

  @Test
  void nonMemberIsForbiddenAndNothingIsRead() {
    doThrow(new ForbiddenException("Not a member"))
        .when(workspaceAuthorizationService)
        .requireMember(ACTING_USER_ID, WORKSPACE);

    assertThatThrownBy(() -> useCase.execute(ACTING_USER_ID, WORKSPACE, activeTaskDefinition.id()))
        .isInstanceOf(ForbiddenException.class)
        .hasMessage("Not a member");

    verifyNoInteractions(taskDefinitionRepository);
  }

  @Test
  void unknownDefinitionIsNotFound() {
    when(taskDefinitionRepository.findByIdAndWorkspace(activeTaskDefinition.id(), WORKSPACE))
        .thenReturn(Optional.empty());

    assertThatThrownBy(() -> useCase.execute(ACTING_USER_ID, WORKSPACE, activeTaskDefinition.id()))
        .isInstanceOf(NotFoundException.class)
        .hasMessage("Task not found");
  }

  @Test
  void archivesTheDefinitionAndItsActiveSubtasks() {
    TaskDefinition parent =
        TaskDefinition.createOneOff(
            new TaskDefinitionId(UUID.randomUUID()),
            WORKSPACE,
            "Standalone task",
            null,
            2,
            Priority.LOW,
            ACTING_USER_ID,
            FIXED_CLOCK);

    List<TaskDefinition> subtasks = getSubtasks(parent);

    when(taskDefinitionRepository.findByIdAndWorkspace(parent.id(), WORKSPACE))
        .thenReturn(Optional.of(parent));
    when(taskDefinitionRepository.findActiveSubDefinitions(parent.id(), WORKSPACE))
        .thenReturn(subtasks);
    when(taskDefinitionRepository.save(any())).thenAnswer(call -> call.getArgument(0));

    TaskDefinition archivedParent = useCase.execute(ACTING_USER_ID, WORKSPACE, parent.id());

    assertThat(archivedParent).isEqualTo(parent.archive(ARCHIVAL_CLOCK));
    verify(taskDefinitionRepository).save(parent.archive(ARCHIVAL_CLOCK));
    subtasks.forEach(
        subtask -> verify(taskDefinitionRepository).save(subtask.archive(ARCHIVAL_CLOCK)));
  }

  @Test
  void archivesARecurringParentsSubtasksToo() {
    TaskDefinition recurringParent =
        TaskDefinition.createRecurring(
            new TaskDefinitionId(UUID.randomUUID()),
            WORKSPACE,
            "Recurring Parent",
            null,
            2,
            Priority.LOW,
            new RecurrenceRule("FREQ=WEEKLY", LocalDate.parse("2026-01-15")),
            ACTING_USER_ID,
            FIXED_CLOCK);

    List<TaskDefinition> subtasks = getSubtasks(recurringParent);

    when(taskDefinitionRepository.findByIdAndWorkspace(recurringParent.id(), WORKSPACE))
        .thenReturn(Optional.of(recurringParent));
    when(taskDefinitionRepository.findActiveSubDefinitions(recurringParent.id(), WORKSPACE))
        .thenReturn(subtasks);
    when(taskDefinitionRepository.save(any())).thenAnswer(call -> call.getArgument(0));

    TaskDefinition archivedParent =
        useCase.execute(ACTING_USER_ID, WORKSPACE, recurringParent.id());

    assertThat(archivedParent).isEqualTo(recurringParent.archive(ARCHIVAL_CLOCK));
    assertThat(archivedParent.archivedAt()).isEqualTo(ARCHIVAL_CLOCK.instant());
    verify(taskDefinitionRepository).save(recurringParent.archive(ARCHIVAL_CLOCK));
    subtasks.forEach(
        subtask -> verify(taskDefinitionRepository).save(subtask.archive(ARCHIVAL_CLOCK)));
  }

  @Test
  void alreadyArchivedIsAConflictAndNothingIsSaved() {
    TaskDefinition archivedTask =
        TaskDefinition.createOneOff(
                new TaskDefinitionId(UUID.randomUUID()),
                WORKSPACE,
                "Standalone task",
                null,
                2,
                Priority.LOW,
                ACTING_USER_ID,
                FIXED_CLOCK)
            .archive(ARCHIVAL_CLOCK);

    when(taskDefinitionRepository.findByIdAndWorkspace(
            archivedTask.id(), archivedTask.workspaceId()))
        .thenReturn(Optional.of(archivedTask));

    assertThatThrownBy(() -> useCase.execute(ACTING_USER_ID, WORKSPACE, archivedTask.id()))
        .isInstanceOf(ConflictException.class)
        .hasMessage("This task has been archived");

    verify(taskDefinitionRepository, never()).save(any());
  }

  @Test
  void executeIsTransactional() throws NoSuchMethodException {
    Transactional tx =
        ArchiveTaskDefinitionUseCaseImpl.class
            .getMethod("execute", UserId.class, WorkspaceId.class, TaskDefinitionId.class)
            .getAnnotation(Transactional.class);

    assertThat(tx)
        .as("Archiving a task and its subtasks must commit or rollback together")
        .isNotNull();
  }

  private static List<TaskDefinition> getSubtasks(TaskDefinition parent) {
    return Stream.generate(() ->
            parent.createSubtask(
                new TaskDefinitionId(UUID.randomUUID()),
                "Just a subtask",
                null,
                null,
                null,
                ACTING_USER_ID,
                FIXED_CLOCK))
        .limit(3)
        .toList();
  }
}
