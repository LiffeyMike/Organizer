package com.organizer.application.task;

import com.organizer.application.port.out.TaskDefinitionRepository;
import com.organizer.coreconfig.id.WorkspaceId;
import com.organizer.coreconfig.page.Page;
import com.organizer.coreconfig.page.PageQuery;
import com.organizer.domain.task.TaskDefinition;
import org.springframework.stereotype.Service;

@Service
public class ListTaskDefinitionsUseCaseImpl implements ListTaskDefinitionsUseCase {

  private final TaskDefinitionRepository taskDefinitionRepository;

  public ListTaskDefinitionsUseCaseImpl(TaskDefinitionRepository taskDefinitionRepository) {
    this.taskDefinitionRepository = taskDefinitionRepository;
  }

  @Override
  public Page<TaskDefinition> execute(
      WorkspaceId workspaceId, PageQuery pageQuery, boolean includeArchived) {
    return taskDefinitionRepository.findPageByWorkspace(workspaceId, pageQuery, includeArchived);
  }
}
