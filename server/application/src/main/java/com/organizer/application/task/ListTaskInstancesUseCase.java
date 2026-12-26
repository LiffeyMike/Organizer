package com.organizer.application.task;

import com.organizer.coreconfig.id.WorkspaceId;
import com.organizer.coreconfig.page.Page;
import com.organizer.coreconfig.page.PageQuery;
import com.organizer.domain.task.TaskInstance;

public interface ListTaskInstancesUseCase {

  Page<TaskInstance> execute(
      WorkspaceId workspaceId, PageQuery pageQuery, TaskInstanceFilter filter);
}
