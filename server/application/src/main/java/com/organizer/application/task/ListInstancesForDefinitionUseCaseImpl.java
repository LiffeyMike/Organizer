package com.organizer.application.task;

import com.organizer.application.port.out.TaskInstanceRepository;
import com.organizer.coreconfig.id.TaskDefinitionId;
import com.organizer.coreconfig.id.WorkspaceId;
import com.organizer.coreconfig.page.Page;
import com.organizer.coreconfig.page.PageQuery;
import com.organizer.domain.task.TaskInstance;
import com.organizer.domain.task.TaskStatus;
import org.springframework.stereotype.Service;

@Service
public class ListInstancesForDefinitionUseCaseImpl implements ListInstancesForDefinitionUseCase {

  private final TaskInstanceRepository taskInstanceRepository;

  public ListInstancesForDefinitionUseCaseImpl(TaskInstanceRepository taskInstanceRepository) {
    this.taskInstanceRepository = taskInstanceRepository;
  }

  @Override
  public Page<TaskInstance> execute(
      TaskDefinitionId definitionId,
      WorkspaceId workspaceId,
      PageQuery pageQuery,
      TaskStatus statusOrNull) {
    return taskInstanceRepository.findPageByDefinition(
        definitionId, workspaceId, pageQuery, statusOrNull);
  }
}
