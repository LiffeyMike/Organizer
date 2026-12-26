package com.organizer.application.task;

import com.organizer.application.port.out.TaskDefinitionRepository;
import com.organizer.application.workspace.WorkspaceAuthorizationService;
import com.organizer.coreconfig.error.ForbiddenException;
import com.organizer.coreconfig.id.TaskDefinitionId;
import com.organizer.coreconfig.id.UserId;
import com.organizer.coreconfig.id.WorkspaceId;
import com.organizer.domain.task.TaskDefinition;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class GetTaskDefinitionUseCaseImpl implements GetTaskDefinitionUseCase {

  private final WorkspaceAuthorizationService workspaceAuthorizationService;
  private final TaskDefinitionRepository taskDefinitionRepository;

  public GetTaskDefinitionUseCaseImpl(
      WorkspaceAuthorizationService workspaceAuthorizationService,
      TaskDefinitionRepository taskDefinitionRepository) {
    this.workspaceAuthorizationService = workspaceAuthorizationService;
    this.taskDefinitionRepository = taskDefinitionRepository;
  }

  @Override
  public Optional<TaskDefinition> execute(UserId callerId, TaskDefinitionId taskDefinitionId) {
    Optional<WorkspaceId> workspaceId =
        taskDefinitionRepository.findWorkspaceIdOf(taskDefinitionId);

    if (workspaceId.isEmpty()) {
      return Optional.empty();
    }

    try {
      workspaceAuthorizationService.requireMember(callerId, workspaceId.get());
    } catch (ForbiddenException e) {
      return Optional.empty();
    }

    return taskDefinitionRepository.findByIdAndWorkspace(taskDefinitionId, workspaceId.get());
  }
}
