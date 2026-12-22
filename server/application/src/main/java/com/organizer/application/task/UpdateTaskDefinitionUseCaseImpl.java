package com.organizer.application.task;

import com.organizer.application.port.out.EventPublisherPort;
import com.organizer.application.port.out.TaskDefinitionRepository;
import com.organizer.application.workspace.WorkspaceAuthorizationService;
import com.organizer.coreconfig.error.NotFoundException;
import com.organizer.coreconfig.error.ValidationException;
import com.organizer.domain.task.RecurrenceRule;
import com.organizer.domain.task.TaskDefinition;
import com.organizer.domain.task.TaskDefinitionType;
import java.time.Clock;

import org.springframework.stereotype.Service;

@Service
public class UpdateTaskDefinitionUseCaseImpl implements UpdateTaskDefinitionUseCase {

  private final WorkspaceAuthorizationService workspaceAuthorizationService;
  private final TaskDefinitionRepository taskDefinitionRepository;
  private final Clock clock;

  public UpdateTaskDefinitionUseCaseImpl(
      WorkspaceAuthorizationService workspaceAuthorizationService,
      TaskDefinitionRepository taskDefinitionRepository,
      Clock clock) {
    this.workspaceAuthorizationService = workspaceAuthorizationService;
    this.taskDefinitionRepository = taskDefinitionRepository;
    this.clock = clock;
  }

  @Override
  public TaskDefinition execute(UpdateTaskDefinitionCommand command) {
    workspaceAuthorizationService.requireMember(command.actingUserId(), command.workspaceId());

    TaskDefinition existing =
        taskDefinitionRepository
            .findByIdAndWorkspace(command.taskDefinitionId(), command.workspaceId())
            .orElseThrow(() -> new NotFoundException("Task not found"));

    TaskDefinition updated =
        existing.update(
            command.title(),
            command.description(),
            command.effort(),
            command.priority(),
            ruleFor(existing, command),
            clock);

    return taskDefinitionRepository.save(updated);
  }

  private static RecurrenceRule ruleFor(
      TaskDefinition existing, UpdateTaskDefinitionCommand command) {
    boolean anyRuleField = command.recurrenceRule() != null || command.recurrenceStart() != null;

    if (existing.followsParentSchedule()) {
      if (anyRuleField) {
        throw new ValidationException("A recurring subtask follows its parent's schedule");
      }
      return null;
    }

    if (existing.type() == TaskDefinitionType.ONE_OFF) {
      if (anyRuleField) {
        throw new ValidationException("Only recurring tasks have a recurrence rule");
      }
      return null;
    }

    return new RecurrenceRule(command.recurrenceRule(), command.recurrenceStart());
  }
}
