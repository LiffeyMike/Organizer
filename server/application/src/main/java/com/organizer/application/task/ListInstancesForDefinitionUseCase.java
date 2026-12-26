package com.organizer.application.task;

import com.organizer.coreconfig.id.TaskDefinitionId;
import com.organizer.coreconfig.id.WorkspaceId;
import com.organizer.coreconfig.page.Page;
import com.organizer.coreconfig.page.PageQuery;
import com.organizer.domain.task.TaskInstance;
import com.organizer.domain.task.TaskStatus;

public interface ListInstancesForDefinitionUseCase {

  Page<TaskInstance> execute(
      TaskDefinitionId definitionId,
      WorkspaceId workspaceId,
      PageQuery pageQuery,
      TaskStatus statusOrNull);
}
