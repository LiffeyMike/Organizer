package com.organizer.application.task;

import com.organizer.application.port.out.TaskDefinitionRepository;
import com.organizer.coreconfig.id.TaskDefinitionId;
import com.organizer.coreconfig.id.WorkspaceId;
import com.organizer.coreconfig.page.Page;
import com.organizer.coreconfig.page.PageQuery;
import com.organizer.domain.task.TaskDefinition;
import org.springframework.stereotype.Service;

@Service
public class ListSubDefinitionsUseCaseImpl implements ListSubDefinitionsUseCase {

  private final TaskDefinitionRepository taskDefinitionRepository;

  public ListSubDefinitionsUseCaseImpl(TaskDefinitionRepository taskDefinitionRepository) {
    this.taskDefinitionRepository = taskDefinitionRepository;
  }

  @Override
  public Page<TaskDefinition> execute(
      TaskDefinitionId parentId,
      WorkspaceId workspaceId,
      PageQuery pageQuery,
      boolean includeArchived) {
    return this.taskDefinitionRepository.findPageOfSubDefinitions(
        parentId, workspaceId, pageQuery, includeArchived);
  }
}
