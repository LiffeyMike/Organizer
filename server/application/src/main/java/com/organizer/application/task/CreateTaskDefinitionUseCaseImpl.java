package com.organizer.application.task;

import com.organizer.application.port.out.EventPublisherPort;
import com.organizer.application.port.out.TaskDefinitionRepository;
import com.organizer.application.port.out.TaskInstanceRepository;
import com.organizer.application.workspace.WorkspaceAuthorizationService;
import com.organizer.coreconfig.error.NotFoundException;
import com.organizer.coreconfig.error.ValidationException;
import com.organizer.coreconfig.id.TaskDefinitionId;
import com.organizer.coreconfig.id.TaskInstanceId;
import com.organizer.domain.event.ChangeType;
import com.organizer.domain.event.TaskInstanceChangedEvent;
import com.organizer.domain.task.RecurrenceRule;
import com.organizer.domain.task.TaskDefinition;
import com.organizer.domain.task.TaskDefinitionType;
import com.organizer.domain.task.TaskInstance;
import java.time.Clock;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CreateTaskDefinitionUseCaseImpl implements CreateTaskDefinitionUseCase {

  private final WorkspaceAuthorizationService workspaceAuthorizationService;
  private final TaskDefinitionRepository taskDefinitionRepository;
  private final TaskInstanceRepository taskInstanceRepository;
  private final EventPublisherPort eventPublisher;
  private final Clock clock;

  public CreateTaskDefinitionUseCaseImpl(
      WorkspaceAuthorizationService workspaceAuthorizationService,
      TaskDefinitionRepository taskDefinitionRepository,
      TaskInstanceRepository taskInstanceRepository,
      EventPublisherPort eventPublisher,
      Clock clock) {
    this.workspaceAuthorizationService = workspaceAuthorizationService;
    this.taskDefinitionRepository = taskDefinitionRepository;
    this.taskInstanceRepository = taskInstanceRepository;
    this.eventPublisher = eventPublisher;
    this.clock = clock;
  }

  @Override
  @Transactional
  public TaskDefinition execute(CreateTaskDefinitionCommand command) {
    workspaceAuthorizationService.requireMember(command.actingUserId(), command.workspaceId());

    if (command.type() == null) {
      throw new ValidationException("Task type required");
    }

    if (command.parentDefinitionId() != null) {
      return createSubtask(command);
    }

    return switch (command.type()) {
      case ONE_OFF -> createOneOff(command);
      case RECURRING -> createRecurring(command);
    };
  }

  private TaskDefinition createOneOff(CreateTaskDefinitionCommand command) {
    rejectRecurrenceFields(command, "Only recurring tasks have a recurrence rule");

    TaskDefinition saved =
        taskDefinitionRepository.save(
            TaskDefinition.createOneOff(
                newId(),
                command.workspaceId(),
                command.title(),
                command.description(),
                command.effort(),
                command.priority(),
                command.actingUserId(),
                clock));

    return withItsInstance(saved, command.dueDate());
  }

  private TaskDefinition createRecurring(CreateTaskDefinitionCommand command) {
    rejectDueDate(command);

    return taskDefinitionRepository.save(
        TaskDefinition.createRecurring(
            newId(),
            command.workspaceId(),
            command.title(),
            command.description(),
            command.effort(),
            command.priority(),
            new RecurrenceRule(command.recurrenceRule(), command.recurrenceStart()),
            command.actingUserId(),
            clock));
  }

  private TaskDefinition createSubtask(CreateTaskDefinitionCommand command) {
    TaskDefinition parent = loadParent(command);
    if (command.type() != parent.type()) {
      throw new ValidationException("A subtask must have the same type as its parent");
    }

    boolean recurring = parent.type() == TaskDefinitionType.RECURRING;
    rejectRecurrenceFields(
        command,
        recurring
            ? "A recurring subtask follows its parent's schedule"
            : "Only recurring tasks have a recurrence rule");

    if (recurring) {
      rejectDueDate(command);
    }

    TaskDefinition saved =
        taskDefinitionRepository.save(
            parent.createSubtask(
                newId(),
                command.title(),
                command.description(),
                command.effort(),
                command.priority(),
                command.actingUserId(),
                clock));

    return recurring ? saved : withItsInstance(saved, command.dueDate());
  }

  private TaskDefinition withItsInstance(TaskDefinition saved, LocalDate dueDate) {
    TaskInstance instance =
        taskInstanceRepository.save(
            TaskInstance.createFor(new TaskInstanceId(UUID.randomUUID()), saved, dueDate, clock));
    eventPublisher.publish(TaskInstanceChangedEvent.of(ChangeType.CREATED, instance));
    return saved;
  }

  private TaskDefinition loadParent(CreateTaskDefinitionCommand command) {
    return taskDefinitionRepository
        .findByIdAndWorkspace(command.parentDefinitionId(), command.workspaceId())
        .orElseThrow(() -> new NotFoundException("Parent task not found"));
  }

  private static void rejectRecurrenceFields(CreateTaskDefinitionCommand command, String message) {
    if (command.recurrenceRule() != null || command.recurrenceStart() != null) {
      throw new ValidationException(message);
    }
  }

  private static void rejectDueDate(CreateTaskDefinitionCommand command) {
    if (command.dueDate() != null) {
      throw new ValidationException(
          "Recurring tasks take their dates from a schedule, not a due date");
    }
  }

  private static TaskDefinitionId newId() {
    return new TaskDefinitionId(UUID.randomUUID());
  }
}
