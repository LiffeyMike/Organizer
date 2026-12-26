package com.organizer.application.task;

import com.organizer.application.port.out.TaskInstanceRepository;
import com.organizer.application.workspace.WorkspaceAuthorizationService;
import com.organizer.coreconfig.error.ForbiddenException;
import com.organizer.coreconfig.id.TaskInstanceId;
import com.organizer.coreconfig.id.UserId;
import com.organizer.coreconfig.id.WorkspaceId;
import com.organizer.domain.task.TaskInstance;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class GetTaskInstanceUseCaseImpl implements GetTaskInstanceUseCase {

  private final WorkspaceAuthorizationService workspaceAuthorizationService;
  private final TaskInstanceRepository taskInstanceRepository;

  public GetTaskInstanceUseCaseImpl(
      WorkspaceAuthorizationService workspaceAuthorizationService,
      TaskInstanceRepository taskInstanceRepository) {
    this.workspaceAuthorizationService = workspaceAuthorizationService;
    this.taskInstanceRepository = taskInstanceRepository;
  }

  @Override
  public Optional<TaskInstance> execute(UserId callerId, TaskInstanceId taskInstanceId) {
    Optional<WorkspaceId> workspaceId = taskInstanceRepository.findWorkspaceIdOf(taskInstanceId);

    if (workspaceId.isEmpty()) {
      return Optional.empty();
    }

    try {
      workspaceAuthorizationService.requireMember(callerId, workspaceId.get());
    } catch (ForbiddenException e) {
      return Optional.empty();
    }

    return taskInstanceRepository.findByIdAndWorkspace(taskInstanceId, workspaceId.get());
  }
}
