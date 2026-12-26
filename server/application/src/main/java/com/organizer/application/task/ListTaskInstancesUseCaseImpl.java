package com.organizer.application.task;

import com.organizer.application.port.out.TaskInstanceRepository;
import com.organizer.coreconfig.id.WorkspaceId;
import com.organizer.coreconfig.page.Page;
import com.organizer.coreconfig.page.PageQuery;
import com.organizer.domain.task.TaskInstance;
import org.springframework.stereotype.Service;

@Service
public class ListTaskInstancesUseCaseImpl implements ListTaskInstancesUseCase {

  private final TaskInstanceRepository taskInstanceRepository;

  public ListTaskInstancesUseCaseImpl(TaskInstanceRepository taskInstanceRepository) {
    this.taskInstanceRepository = taskInstanceRepository;
  }

  @Override
  public Page<TaskInstance> execute(
      WorkspaceId workspaceId, PageQuery pageQuery, TaskInstanceFilter filterOrNull) {
    TaskInstanceFilter filter = filterOrNull == null ? TaskInstanceFilter.none() : filterOrNull;
    return taskInstanceRepository.findPageByWorkspace(workspaceId, pageQuery, filter);
  }
}
