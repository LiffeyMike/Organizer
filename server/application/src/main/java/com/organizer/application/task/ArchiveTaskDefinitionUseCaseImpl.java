package com.organizer.application.task;

import com.organizer.application.port.out.TaskDefinitionRepository;
import com.organizer.application.workspace.WorkspaceAuthorizationService;
import com.organizer.coreconfig.error.NotFoundException;
import com.organizer.coreconfig.id.TaskDefinitionId;
import com.organizer.coreconfig.id.UserId;
import com.organizer.coreconfig.id.WorkspaceId;
import com.organizer.domain.task.TaskDefinition;
import java.time.Clock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ArchiveTaskDefinitionUseCaseImpl implements ArchiveTaskDefinitionUseCase {

  private final WorkspaceAuthorizationService workspaceAuthorizationService;
  private final TaskDefinitionRepository taskDefinitionRepository;
  private final Clock clock;

  public ArchiveTaskDefinitionUseCaseImpl(
      WorkspaceAuthorizationService workspaceAuthorizationService,
      TaskDefinitionRepository taskDefinitionRepository,
      Clock clock) {
    this.workspaceAuthorizationService = workspaceAuthorizationService;
    this.taskDefinitionRepository = taskDefinitionRepository;
    this.clock = clock;
  }

  @Override
  @Transactional
  public TaskDefinition execute(UserId actingUserId, WorkspaceId workspaceId, TaskDefinitionId id) {
    workspaceAuthorizationService.requireMember(actingUserId, workspaceId);

    TaskDefinition existing =
        taskDefinitionRepository
            .findByIdAndWorkspace(id, workspaceId)
            .orElseThrow(() -> new NotFoundException("Task not found"));

    TaskDefinition archived = taskDefinitionRepository.save(existing.archive(clock));

    for (TaskDefinition sub : taskDefinitionRepository.findActiveSubDefinitions(id, workspaceId)) {
      taskDefinitionRepository.save(sub.archive(clock));
    }

    return archived;
  }
}
