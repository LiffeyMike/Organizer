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
import com.organizer.coreconfig.error.ValidationException;
import com.organizer.coreconfig.id.TaskDefinitionId;
import com.organizer.coreconfig.id.UserId;
import com.organizer.coreconfig.id.WorkspaceId;
import com.organizer.domain.task.Priority;
import com.organizer.domain.task.RecurrenceRule;
import com.organizer.domain.task.TaskDefinition;
import com.organizer.domain.task.TaskDefinitionType;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UpdateTaskDefinitionUseCaseImplTest {

  @Mock WorkspaceAuthorizationService workspaceAuthorizationService;
  @Mock TaskDefinitionRepository taskDefinitionRepository;

  private static final Clock FIXED_CLOCK =
      Clock.fixed(Instant.parse("2026-02-01T09:00:00Z"), ZoneOffset.UTC);

  private UpdateTaskDefinitionUseCaseImpl useCase;

  private static final UserId ACTING_USER_ID = new UserId(UUID.randomUUID());
  private static final WorkspaceId WORKSPACE = new WorkspaceId(UUID.randomUUID());

  private final TaskDefinition existingDefinition =
      new TaskDefinition(
          new TaskDefinitionId(UUID.randomUUID()),
          WORKSPACE,
          "Old title",
          "Old description",
          3,
          Priority.HIGH,
          TaskDefinitionType.ONE_OFF,
          null,
          null,
          new UserId(UUID.randomUUID()),
          FIXED_CLOCK.instant().minusSeconds(300),
          FIXED_CLOCK.instant().minusSeconds(300),
          null);

  private final UpdateTaskDefinitionCommand command =
      new UpdateTaskDefinitionCommand(
          ACTING_USER_ID,
          WORKSPACE,
          existingDefinition.id(),
          "Test the code",
          "Try Mockito",
          9,
          Priority.LOW,
          null,
          null);

  @BeforeEach
  void setup() {
    useCase =
        new UpdateTaskDefinitionUseCaseImpl(
            workspaceAuthorizationService, taskDefinitionRepository, FIXED_CLOCK);
  }

  @Test
  void nonMemberIsForbiddenAndNothingIsRead() {
    doThrow(new ForbiddenException("Not a member"))
        .when(workspaceAuthorizationService)
        .requireMember(ACTING_USER_ID, WORKSPACE);

    assertThatThrownBy(() -> useCase.execute(command))
        .isInstanceOf(ForbiddenException.class)
        .hasMessage("Not a member");

    verifyNoInteractions(taskDefinitionRepository);
  }

  @Test
  void unknownOrForeignDefinitionIsNotFound() {
    when(taskDefinitionRepository.findByIdAndWorkspace(
            command.taskDefinitionId(), command.workspaceId()))
        .thenReturn(Optional.empty());

    assertThatThrownBy(() -> useCase.execute(command))
        .isInstanceOf(NotFoundException.class)
        .hasMessage("Task not found");

    verify(taskDefinitionRepository, never()).save(any());
  }

  @Test
  void replacesEditableFieldsAndSaves() {

    when(taskDefinitionRepository.findByIdAndWorkspace(
            command.taskDefinitionId(), command.workspaceId()))
        .thenReturn(Optional.of(existingDefinition));

    when(taskDefinitionRepository.save(any())).thenAnswer(call -> call.getArgument(0));

    TaskDefinition updated = useCase.execute(command);

    assertThat(updated.title()).isEqualTo(command.title());
    assertThat(updated.description()).isEqualTo(command.description());
    assertThat(updated.effort()).isEqualTo(command.effort());
    assertThat(updated.updatedAt()).isEqualTo(FIXED_CLOCK.instant());
    assertThat(updated.priority()).isEqualTo(command.priority());

    verify(taskDefinitionRepository).save(updated);
  }

  @Test
  void archivedDefinitionIsAConflict() {
    TaskDefinition archivedDefinition = existingDefinition.archive(FIXED_CLOCK);

    when(taskDefinitionRepository.findByIdAndWorkspace(
            command.taskDefinitionId(), command.workspaceId()))
        .thenReturn(Optional.of(archivedDefinition));

    assertThatThrownBy(() -> useCase.execute(command))
        .isInstanceOf(ConflictException.class)
        .hasMessage("This task has been archived");

    verify(taskDefinitionRepository, never()).save(any());
  }

  @ParameterizedTest
  @CsvSource({"FREQ=WEEKLY, 2026-01-01", "FREQ=WEEKLY,", ", 2026-01-01"})
  void oneOffWithRuleFieldsIsRejected(String rrule, LocalDate recurrenceStart) {
    TaskDefinition oneOffDefinition =
        TaskDefinition.createOneOff(
            new TaskDefinitionId(UUID.randomUUID()),
            WORKSPACE,
            "anything",
            null,
            null,
            null,
            ACTING_USER_ID,
            FIXED_CLOCK);

    UpdateTaskDefinitionCommand illegalUpdateCommand =
        new UpdateTaskDefinitionCommand(
            ACTING_USER_ID,
            WORKSPACE,
            oneOffDefinition.id(),
            "Title",
            null,
            4,
            Priority.LOW,
            rrule,
            recurrenceStart);

    when(taskDefinitionRepository.findByIdAndWorkspace(
            illegalUpdateCommand.taskDefinitionId(), illegalUpdateCommand.workspaceId()))
        .thenReturn(Optional.of(oneOffDefinition));

    assertThatThrownBy(() -> useCase.execute(illegalUpdateCommand))
        .isInstanceOf(ValidationException.class)
        .hasMessage("Only recurring tasks have a recurrence rule");

    verify(taskDefinitionRepository, never()).save(any());
  }

  @Test
  void recurringWithoutRuleIsRejected() {
    TaskDefinition recurringDefinition =
        TaskDefinition.createRecurring(
            new TaskDefinitionId(UUID.randomUUID()),
            WORKSPACE,
            "anything",
            null,
            null,
            null,
            new RecurrenceRule("FREQ=WEEKLY", LocalDate.parse("2026-02-01")),
            ACTING_USER_ID,
            FIXED_CLOCK);

    UpdateTaskDefinitionCommand illegalUpdateCommand =
        new UpdateTaskDefinitionCommand(
            ACTING_USER_ID,
            WORKSPACE,
            recurringDefinition.id(),
            "Title",
            null,
            4,
            Priority.LOW,
            null,
            LocalDate.parse("2026-06-01"));

    when(taskDefinitionRepository.findByIdAndWorkspace(
            illegalUpdateCommand.taskDefinitionId(), illegalUpdateCommand.workspaceId()))
        .thenReturn(Optional.of(recurringDefinition));

    assertThatThrownBy(() -> useCase.execute(illegalUpdateCommand))
        .isInstanceOf(ValidationException.class)
        .hasMessage("Recurrence rule required for a recurring task");

    verify(taskDefinitionRepository, never()).save(any());
  }

  @Test
  void recurringRuleIsReplaced() {
    TaskDefinition recurringDefinition =
        TaskDefinition.createRecurring(
            new TaskDefinitionId(UUID.randomUUID()),
            WORKSPACE,
            "anything",
            null,
            null,
            null,
            new RecurrenceRule("FREQ=WEEKLY", LocalDate.parse("2026-02-01")),
            ACTING_USER_ID,
            FIXED_CLOCK);

    UpdateTaskDefinitionCommand updateCommand =
        new UpdateTaskDefinitionCommand(
            ACTING_USER_ID,
            WORKSPACE,
            recurringDefinition.id(),
            "Title",
            null,
            4,
            Priority.LOW,
            "FREQ=DAILY",
            LocalDate.parse("2026-06-01"));

    when(taskDefinitionRepository.findByIdAndWorkspace(
            updateCommand.taskDefinitionId(), updateCommand.workspaceId()))
        .thenReturn(Optional.of(recurringDefinition));

    when(taskDefinitionRepository.save(any())).thenAnswer(call -> call.getArgument(0));

    TaskDefinition updatedDefinition = useCase.execute(updateCommand);

    assertThat(updatedDefinition.recurrenceRule().rrule())
        .isEqualTo(updateCommand.recurrenceRule());
    assertThat(updatedDefinition.recurrenceRule().dtStart())
        .isEqualTo(updateCommand.recurrenceStart());

    verify(taskDefinitionRepository).save(updatedDefinition);
  }

  @Test
  void recurringSubtaskWithRuleFieldsIsRejected() {
    TaskDefinition recurringSubtask =
        new TaskDefinition(
            new TaskDefinitionId(UUID.randomUUID()),
            WORKSPACE,
            "Recurring Subtask",
            "this should not have a rrule. The parent has it",
            null,
            Priority.LOW,
            TaskDefinitionType.RECURRING,
            null,
            new TaskDefinitionId(UUID.randomUUID()),
            ACTING_USER_ID,
            FIXED_CLOCK.instant(),
            FIXED_CLOCK.instant(),
            null);

    UpdateTaskDefinitionCommand illegalUpdate =
        new UpdateTaskDefinitionCommand(
            ACTING_USER_ID,
            WORKSPACE,
            recurringSubtask.id(),
            "Updated title",
            null,
            4,
            Priority.MEDIUM,
            "FREQ=WEEKLY",
            LocalDate.parse("2026-01-02"));

    when(taskDefinitionRepository.findByIdAndWorkspace(
            illegalUpdate.taskDefinitionId(), illegalUpdate.workspaceId()))
        .thenReturn(Optional.of(recurringSubtask));

    assertThatThrownBy(() -> useCase.execute(illegalUpdate))
        .isInstanceOf(ValidationException.class)
        .hasMessage("A recurring subtask follows its parent's schedule");

    verify(taskDefinitionRepository, never()).save(any());
  }

  @Test
  void recurringSubtaskUpdatesWithoutARule() {
    TaskDefinition recurringSubtask =
        new TaskDefinition(
            new TaskDefinitionId(UUID.randomUUID()),
            WORKSPACE,
            "Recurring Subtask",
            "Perfectly legal",
            8,
            Priority.HIGH,
            TaskDefinitionType.RECURRING,
            null,
            new TaskDefinitionId(UUID.randomUUID()),
            ACTING_USER_ID,
            FIXED_CLOCK.instant(),
            FIXED_CLOCK.instant(),
            null);

    UpdateTaskDefinitionCommand updateCommand =
        new UpdateTaskDefinitionCommand(
            ACTING_USER_ID,
            WORKSPACE,
            recurringSubtask.id(),
            "Updated title",
            null,
            4,
            Priority.MEDIUM,
            null,
            null);

    when(taskDefinitionRepository.findByIdAndWorkspace(
            updateCommand.taskDefinitionId(), updateCommand.workspaceId()))
        .thenReturn(Optional.of(recurringSubtask));

    when(taskDefinitionRepository.save(any())).thenAnswer(call -> call.getArgument(0));

    TaskDefinition updatedDefinition = useCase.execute(updateCommand);

    assertThat(updatedDefinition.title()).isEqualTo(updateCommand.title());
    assertThat(updatedDefinition.description()).isNull();
    assertThat(updatedDefinition.recurrenceRule()).isNull();
    assertThat(updatedDefinition.effort()).isEqualTo(updateCommand.effort());
    assertThat(updatedDefinition.priority()).isEqualTo(updateCommand.priority());

    verify(taskDefinitionRepository).save(updatedDefinition);
  }
}
