package com.organizer.application.task;

import com.organizer.application.port.out.TaskDefinitionRepository;
import com.organizer.coreconfig.id.TaskDefinitionId;
import com.organizer.coreconfig.id.WorkspaceId;
import com.organizer.domain.task.TaskDefinition;
import java.util.Collection;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class ListTaskDefinitionsByIdsUseCaseImpl implements ListTaskDefinitionsByIdsUseCase {

  private final TaskDefinitionRepository taskDefinitionRepository;

  public ListTaskDefinitionsByIdsUseCaseImpl(TaskDefinitionRepository taskDefinitionRepository) {
    this.taskDefinitionRepository = taskDefinitionRepository;
  }

  @Override
  public List<TaskDefinition> execute(WorkspaceId workspaceId, Collection<TaskDefinitionId> ids) {
    return this.taskDefinitionRepository.findAllByIdsAndWorkspace(ids, workspaceId);
  }
}
