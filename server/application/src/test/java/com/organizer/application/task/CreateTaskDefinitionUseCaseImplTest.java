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
import com.organizer.application.port.out.TaskDefinitionRepository;
import com.organizer.application.port.out.TaskInstanceRepository;
import com.organizer.application.workspace.WorkspaceAuthorizationService;
import com.organizer.coreconfig.error.ForbiddenException;
import com.organizer.coreconfig.error.NotFoundException;
import com.organizer.coreconfig.error.ValidationException;
import com.organizer.coreconfig.id.TaskDefinitionId;
import com.organizer.coreconfig.id.UserId;
import com.organizer.coreconfig.id.WorkspaceId;
import com.organizer.domain.event.ChangeType;
import com.organizer.domain.event.TaskInstanceChangedEvent;
import com.organizer.domain.task.Priority;
import com.organizer.domain.task.RecurrenceRule;
import com.organizer.domain.task.TaskDefinition;
import com.organizer.domain.task.TaskDefinitionType;
import com.organizer.domain.task.TaskInstance;
import com.organizer.domain.task.TaskStatus;
import com.organizer.domain.workspace.Workspace;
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
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.annotation.Transactional;

@ExtendWith(MockitoExtension.class)
class CreateTaskDefinitionUseCaseImplTest {

  @Mock WorkspaceAuthorizationService workspaceAuthorizationService;
  @Mock TaskDefinitionRepository taskDefinitionRepository;
  @Mock TaskInstanceRepository taskInstanceRepository;
  @Mock EventPublisherPort eventPublisher;

  private static final Clock FIXED_CLOCK =
      Clock.fixed(Instant.parse("2026-01-05T09:00:00Z"), ZoneOffset.UTC);

  private final UserId actingUserId = new UserId(UUID.randomUUID());
  private final Workspace workspace =
      Workspace.personalFor(new WorkspaceId(UUID.randomUUID()), actingUserId, "Agent", FIXED_CLOCK);

  private final CreateTaskDefinitionCommand oneOffNoDueDateCommand =
      new CreateTaskDefinitionCommand(
          actingUserId,
          workspace.id(),
          "Start a fight",
          "Just insult someone",
          1,
          Priority.LOW,
          TaskDefinitionType.ONE_OFF,
          null,
          null,
          null,
          null);

  private final CreateTaskDefinitionCommand oneOffCommand =
      new CreateTaskDefinitionCommand(
          actingUserId,
          workspace.id(),
          "Start a fight",
          "Just insult someone",
          1,
          Priority.LOW,
          TaskDefinitionType.ONE_OFF,
          null,
          LocalDate.parse("2026-04-01"),
          null,
          null);

  private final CreateTaskDefinitionCommand recurringCommand =
      new CreateTaskDefinitionCommand(
          actingUserId,
          workspace.id(),
          "Go for a run",
          "Just follow the road",
          5,
          Priority.MEDIUM,
          TaskDefinitionType.RECURRING,
          null,
          null,
          "FREQ=WEEKLY",
          LocalDate.parse("2026-05-15"));

  private final CreateTaskDefinitionCommand subtaskCommand =
      new CreateTaskDefinitionCommand(
          actingUserId,
          workspace.id(),
          "Pet a dog",
          "Make sure they're friendly",
          null,
          null,
          TaskDefinitionType.ONE_OFF,
          new TaskDefinitionId(UUID.randomUUID()),
          LocalDate.parse("2026-01-12"),
          null,
          null);

  private final CreateTaskDefinitionCommand recurringSubtaskCommand =
      new CreateTaskDefinitionCommand(
          actingUserId,
          workspace.id(),
          "Tie shoelaces",
          null,
          null,
          Priority.HIGH,
          TaskDefinitionType.RECURRING,
          new TaskDefinitionId(UUID.randomUUID()),
          null,
          null,
          null);

  private CreateTaskDefinitionUseCaseImpl useCase;

  @BeforeEach
  void setup() {
    useCase =
        new CreateTaskDefinitionUseCaseImpl(
            workspaceAuthorizationService,
            taskDefinitionRepository,
            taskInstanceRepository,
            eventPublisher,
            FIXED_CLOCK);
  }

  @Test
  void nonMemberIsForbiddenAndNothingIsWritten() {
    doThrow(new ForbiddenException("Not a member"))
        .when(workspaceAuthorizationService)
        .requireMember(actingUserId, workspace.id());

    assertThatThrownBy(() -> useCase.execute(oneOffCommand))
        .isInstanceOf(ForbiddenException.class)
        .hasMessage("Not a member");

    verifyNoInteractions(taskDefinitionRepository, taskInstanceRepository, eventPublisher);
  }

  @Test
  void oneOffYieldsExactlyOneInstanceAndOneCreatedEvent() {

    when(taskDefinitionRepository.save(any())).thenAnswer(call -> call.getArgument(0));
    when(taskInstanceRepository.save(any())).thenAnswer(call -> call.getArgument(0));

    useCase.execute(oneOffCommand);

    ArgumentCaptor<TaskDefinition> definitionCaptor = ArgumentCaptor.forClass(TaskDefinition.class);
    verify(taskDefinitionRepository).save(definitionCaptor.capture());
    TaskDefinition savedDefinition = definitionCaptor.getValue();

    ArgumentCaptor<TaskInstance> instanceCaptor = ArgumentCaptor.forClass(TaskInstance.class);
    verify(taskInstanceRepository).save(instanceCaptor.capture());
    TaskInstance instance = instanceCaptor.getValue();

    assertThat(instance.definitionId()).isEqualTo(savedDefinition.id());
    assertThat(instance.workspaceId()).isEqualTo(savedDefinition.workspaceId());
    assertThat(instance.dueDate()).isEqualTo(oneOffCommand.dueDate());
    assertThat(instance.status()).isEqualTo(TaskStatus.TODO);

    verify(eventPublisher).publish(TaskInstanceChangedEvent.of(ChangeType.CREATED, instance));
  }

  @Test
  void oneOffWithoutDueDateStillGetsAnInstance() {
    when(taskDefinitionRepository.save(any())).thenAnswer(call -> call.getArgument(0));
    when(taskInstanceRepository.save(any())).thenAnswer(call -> call.getArgument(0));

    useCase.execute(oneOffNoDueDateCommand);

    ArgumentCaptor<TaskDefinition> definitionCaptor = ArgumentCaptor.forClass(TaskDefinition.class);
    verify(taskDefinitionRepository).save(definitionCaptor.capture());
    TaskDefinition savedDefinition = definitionCaptor.getValue();

    ArgumentCaptor<TaskInstance> instanceCaptor = ArgumentCaptor.forClass(TaskInstance.class);
    verify(taskInstanceRepository).save(instanceCaptor.capture());
    TaskInstance instance = instanceCaptor.getValue();

    assertThat(instance.definitionId()).isEqualTo(savedDefinition.id());
    assertThat(instance.workspaceId()).isEqualTo(savedDefinition.workspaceId());
    assertThat(instance.dueDate()).isEqualTo(oneOffNoDueDateCommand.dueDate());
    assertThat(instance.status()).isEqualTo(TaskStatus.TODO);

    verify(eventPublisher).publish(TaskInstanceChangedEvent.of(ChangeType.CREATED, instance));
  }

  @Test
  void recurringYieldsNoInstanceAndNoEvent() {
    when(taskDefinitionRepository.save(any())).thenAnswer(call -> call.getArgument(0));

    useCase.execute(recurringCommand);

    ArgumentCaptor<TaskDefinition> definitionCaptor = ArgumentCaptor.forClass(TaskDefinition.class);
    verify(taskDefinitionRepository).save(definitionCaptor.capture());
    TaskDefinition savedDefinition = definitionCaptor.getValue();

    assertThat(savedDefinition.recurrenceRule().rrule())
        .isEqualTo(recurringCommand.recurrenceRule());
    assertThat(savedDefinition.recurrenceRule().dtStart())
        .isEqualTo(recurringCommand.recurrenceStart());

    verifyNoInteractions(taskInstanceRepository);
    verifyNoInteractions(eventPublisher);
  }

  @Test
  void subtaskUnderMissingOrForeignParentIsNotFound() {
    when(taskDefinitionRepository.findByIdAndWorkspace(
            subtaskCommand.parentDefinitionId(), subtaskCommand.workspaceId()))
        .thenReturn(Optional.empty());

    assertThatThrownBy(() -> useCase.execute(subtaskCommand))
        .isInstanceOf(NotFoundException.class)
        .hasMessage("Parent task not found");

    verify(taskDefinitionRepository, never()).save(any());
    verifyNoInteractions(taskInstanceRepository, eventPublisher);
  }

  @Test
  void oneOffSubtaskGetsExactlyOneInstance() {
    TaskDefinition parentDefinition =
        TaskDefinition.createOneOff(
            subtaskCommand.parentDefinitionId(),
            subtaskCommand.workspaceId(),
            "Parent!",
            null,
            null,
            null,
            new UserId(UUID.randomUUID()),
            FIXED_CLOCK);

    when(taskDefinitionRepository.findByIdAndWorkspace(
            subtaskCommand.parentDefinitionId(), subtaskCommand.workspaceId()))
        .thenReturn(Optional.of(parentDefinition));

    when(taskDefinitionRepository.save(any())).thenAnswer(call -> call.getArgument(0));
    when(taskInstanceRepository.save(any())).thenAnswer(call -> call.getArgument(0));

    TaskDefinition result = useCase.execute(subtaskCommand);

    ArgumentCaptor<TaskDefinition> definitionCaptor = ArgumentCaptor.forClass(TaskDefinition.class);
    verify(taskDefinitionRepository).save(definitionCaptor.capture());
    TaskDefinition savedDefinition = definitionCaptor.getValue();

    ArgumentCaptor<TaskInstance> instanceCaptor = ArgumentCaptor.forClass(TaskInstance.class);
    verify(taskInstanceRepository).save(instanceCaptor.capture());
    TaskInstance savedInstance = instanceCaptor.getValue();

    assertThat(result).isEqualTo(savedDefinition);
    assertThat(savedDefinition.title()).isEqualTo(subtaskCommand.title());
    assertThat(savedDefinition.description()).isEqualTo(subtaskCommand.description());
    assertThat(savedDefinition.parentDefinitionId()).isEqualTo(subtaskCommand.parentDefinitionId());

    assertThat(savedInstance.dueDate()).isEqualTo(subtaskCommand.dueDate());
    assertThat(savedInstance.definitionId()).isEqualTo(savedDefinition.id());
    assertThat(savedInstance.status()).isEqualTo(TaskStatus.TODO);

    verify(eventPublisher).publish(TaskInstanceChangedEvent.of(ChangeType.CREATED, savedInstance));
  }

  @Test
  void recurringSubtaskIsSavedWithNoRuleAndNoInstance() {
    TaskDefinition parentDefinition =
        TaskDefinition.createRecurring(
            recurringSubtaskCommand.parentDefinitionId(),
            subtaskCommand.workspaceId(),
            "Go for a run",
            null,
            null,
            null,
            new RecurrenceRule("FREQ=WEEKLY", LocalDate.parse("2026-09-01")),
            actingUserId,
            FIXED_CLOCK);

    when(taskDefinitionRepository.findByIdAndWorkspace(
            recurringSubtaskCommand.parentDefinitionId(), recurringSubtaskCommand.workspaceId()))
        .thenReturn(Optional.of(parentDefinition));

    when(taskDefinitionRepository.save(any())).thenAnswer(call -> call.getArgument(0));

    useCase.execute(recurringSubtaskCommand);

    ArgumentCaptor<TaskDefinition> definitionCaptor = ArgumentCaptor.forClass(TaskDefinition.class);
    verify(taskDefinitionRepository).save(definitionCaptor.capture());
    TaskDefinition savedDefinition = definitionCaptor.getValue();

    verifyNoInteractions(taskInstanceRepository);
    verifyNoInteractions(eventPublisher);

    assertThat(savedDefinition.type()).isEqualTo(TaskDefinitionType.RECURRING);
    assertThat(savedDefinition.createdBy()).isEqualTo(actingUserId);
    assertThat(savedDefinition.parentDefinitionId()).isEqualTo(parentDefinition.id());
    assertThat(savedDefinition.title()).isEqualTo(recurringSubtaskCommand.title());
    assertThat(savedDefinition.recurrenceRule()).isNull();
    assertThat(parentDefinition.recurrenceRule()).isNotNull();
  }

  @Test
  void subtaskTypeMustMatchParent() {
    TaskDefinition recurringParent =
        TaskDefinition.createRecurring(
            subtaskCommand.parentDefinitionId(),
            subtaskCommand.workspaceId(),
            "Go for a run",
            null,
            null,
            null,
            new RecurrenceRule("FREQ=WEEKLY", LocalDate.parse("2026-09-01")),
            actingUserId,
            FIXED_CLOCK);

    TaskDefinition oneOffParent =
        TaskDefinition.createOneOff(
            recurringSubtaskCommand.parentDefinitionId(),
            recurringSubtaskCommand.workspaceId(),
            "Parent!",
            null,
            null,
            null,
            new UserId(UUID.randomUUID()),
            FIXED_CLOCK);

    when(taskDefinitionRepository.findByIdAndWorkspace(
            oneOffParent.id(), oneOffParent.workspaceId()))
        .thenReturn(Optional.of(oneOffParent));

    when(taskDefinitionRepository.findByIdAndWorkspace(
            recurringParent.id(), recurringParent.workspaceId()))
        .thenReturn(Optional.of(recurringParent));

    assertThatThrownBy(() -> useCase.execute(subtaskCommand))
        .isInstanceOf(ValidationException.class)
        .hasMessage("A subtask must have the same type as its parent");

    assertThatThrownBy(() -> useCase.execute(recurringSubtaskCommand))
        .isInstanceOf(ValidationException.class)
        .hasMessage("A subtask must have the same type as its parent");

    verify(taskDefinitionRepository, never()).save(any());
    verifyNoInteractions(taskInstanceRepository, eventPublisher);
  }

  @Test
  void recurringSubtaskWithRuleFieldsIsRejected() {
    CreateTaskDefinitionCommand commandWithRecurrenceRule =
        new CreateTaskDefinitionCommand(
            actingUserId,
            workspace.id(),
            "Invalid",
            null,
            null,
            null,
            TaskDefinitionType.RECURRING,
            new TaskDefinitionId(UUID.randomUUID()),
            null,
            "FREQ=WEEKLY",
            LocalDate.parse("2026-04-01"));

    TaskDefinition parent =
        TaskDefinition.createRecurring(
            commandWithRecurrenceRule.parentDefinitionId(),
            subtaskCommand.workspaceId(),
            "Parent!",
            null,
            null,
            null,
            new RecurrenceRule("FREQ=WEEKLY", LocalDate.parse("2026-03-03")),
            new UserId(UUID.randomUUID()),
            FIXED_CLOCK);

    when(taskDefinitionRepository.findByIdAndWorkspace(
            commandWithRecurrenceRule.parentDefinitionId(),
            commandWithRecurrenceRule.workspaceId()))
        .thenReturn(Optional.of(parent));

    assertThatThrownBy(() -> useCase.execute(commandWithRecurrenceRule))
        .isInstanceOf(ValidationException.class)
        .hasMessage("A recurring subtask follows its parent's schedule");

    verify(taskDefinitionRepository, never()).save(any());
    verifyNoInteractions(taskInstanceRepository, eventPublisher);
  }

  @Test
  void recurringSubtaskWithDueDateIsRejected() {
    CreateTaskDefinitionCommand commandWithDueDate =
        new CreateTaskDefinitionCommand(
            actingUserId,
            workspace.id(),
            "Invalid",
            null,
            null,
            null,
            TaskDefinitionType.RECURRING,
            new TaskDefinitionId(UUID.randomUUID()),
            LocalDate.parse("2026-08-14"),
            null,
            null);

    TaskDefinition parent =
        TaskDefinition.createRecurring(
            commandWithDueDate.parentDefinitionId(),
            subtaskCommand.workspaceId(),
            "Parent!",
            null,
            null,
            null,
            new RecurrenceRule("FREQ=WEEKLY", LocalDate.parse("2026-03-03")),
            new UserId(UUID.randomUUID()),
            FIXED_CLOCK);

    when(taskDefinitionRepository.findByIdAndWorkspace(
            commandWithDueDate.parentDefinitionId(), commandWithDueDate.workspaceId()))
        .thenReturn(Optional.of(parent));
    assertThatThrownBy(() -> useCase.execute(commandWithDueDate))
        .isInstanceOf(ValidationException.class)
        .hasMessage("Recurring tasks take their dates from a schedule, not a due date");

    verify(taskDefinitionRepository, never()).save(any());
    verifyNoInteractions(taskInstanceRepository, eventPublisher);
  }

  @Test
  void subtaskOfASubtaskIsRejected() {
    TaskDefinition parent =
        new TaskDefinition(
            new TaskDefinitionId(UUID.randomUUID()),
            workspace.id(),
            "Subtask",
            null,
            null,
            null,
            TaskDefinitionType.ONE_OFF,
            null,
            new TaskDefinitionId(UUID.randomUUID()),
            actingUserId,
            FIXED_CLOCK.instant(),
            null,
            null);

    when(taskDefinitionRepository.findByIdAndWorkspace(parent.id(), parent.workspaceId()))
        .thenReturn(Optional.of(parent));

    CreateTaskDefinitionCommand command =
        new CreateTaskDefinitionCommand(
            actingUserId,
            workspace.id(),
            "A subtask of a subtask",
            null,
            null,
            null,
            TaskDefinitionType.ONE_OFF,
            parent.id(),
            null,
            null,
            null);

    assertThatThrownBy(() -> useCase.execute(command))
        .isInstanceOf(ValidationException.class)
        .hasMessage("A subtask cannot have subtasks of its own");

    verify(taskDefinitionRepository, never()).save(any());
    verifyNoInteractions(taskInstanceRepository, eventPublisher);
  }

  @Test
  void subtaskIsCreatedInTheParentsWorkspaceWithParentId() {
    TaskDefinition parent =
        TaskDefinition.createOneOff(
            new TaskDefinitionId(UUID.randomUUID()),
            workspace.id(),
            "Valid parent",
            null,
            1,
            Priority.LOW,
            actingUserId,
            FIXED_CLOCK);

    when(taskDefinitionRepository.findByIdAndWorkspace(parent.id(), parent.workspaceId()))
        .thenReturn(Optional.of(parent));

    CreateTaskDefinitionCommand command =
        new CreateTaskDefinitionCommand(
            actingUserId,
            workspace.id(),
            "A subtask of a subtask",
            null,
            null,
            null,
            TaskDefinitionType.ONE_OFF,
            parent.id(),
            null,
            null,
            null);

    when(taskDefinitionRepository.save(any())).thenAnswer(call -> call.getArgument(0));
    when(taskInstanceRepository.save(any())).thenAnswer(call -> call.getArgument(0));

    TaskDefinition subtask = useCase.execute(command);

    assertThat(subtask.parentDefinitionId()).isEqualTo(parent.id());
    assertThat(subtask.workspaceId()).isEqualTo(parent.workspaceId());
  }

  @ParameterizedTest
  @CsvSource({"FREQ=WEEKLY, 2026-03-01", "FREQ=WEEKLY,", ", 2026-03-01"})
  void oneOffWithRecurrenceFieldsIsRejected(String rrule, LocalDate recurrenceStart) {
    CreateTaskDefinitionCommand illegalCommand =
        new CreateTaskDefinitionCommand(
            actingUserId,
            workspace.id(),
            "Illegal Task",
            null,
            null,
            null,
            TaskDefinitionType.ONE_OFF,
            null,
            null,
            rrule,
            recurrenceStart);

    assertThatThrownBy(() -> useCase.execute(illegalCommand))
        .isInstanceOf(ValidationException.class)
        .hasMessage("Only recurring tasks have a recurrence rule");
  }

  @Test
  void recurringWithDueDateIsRejected() {
    CreateTaskDefinitionCommand illegalCommand =
        new CreateTaskDefinitionCommand(
            actingUserId,
            workspace.id(),
            "Illegal Task",
            null,
            null,
            null,
            TaskDefinitionType.RECURRING,
            null,
            LocalDate.parse("2026-01-05"),
            "FREQ=WEEKLY",
            LocalDate.parse("2026-04-04"));

    assertThatThrownBy(() -> useCase.execute(illegalCommand))
        .isInstanceOf(ValidationException.class)
        .hasMessage("Recurring tasks take their dates from a schedule, not a due date");
  }

  @Test
  void recurringWithBlankRuleIsRejected() {
    CreateTaskDefinitionCommand illegalCommand =
        new CreateTaskDefinitionCommand(
            actingUserId,
            workspace.id(),
            "Illegal Task",
            null,
            null,
            null,
            TaskDefinitionType.RECURRING,
            null,
            null,
            "   ",
            LocalDate.parse("2026-04-04"));

    assertThatThrownBy(() -> useCase.execute(illegalCommand))
        .isInstanceOf(ValidationException.class)
        .hasMessage("Recurrence rule required for a recurring task");
  }

  @Test
  void missingTypeIsRejected() {
    CreateTaskDefinitionCommand illegalCommand =
        new CreateTaskDefinitionCommand(
            actingUserId,
            workspace.id(),
            "Illegal Task",
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            LocalDate.parse("2026-04-04"));

    assertThatThrownBy(() -> useCase.execute(illegalCommand))
        .isInstanceOf(ValidationException.class)
        .hasMessage("Task type required");
  }

  @Test
  void executeIsTransactional() throws NoSuchMethodException {
    Transactional tx =
        CreateTaskDefinitionUseCaseImpl.class
            .getMethod("execute", CreateTaskDefinitionCommand.class)
            .getAnnotation(Transactional.class);

    assertThat(tx)
        .as("Creating task definitions and instances must commit or rollback together")
        .isNotNull();
  }
}
