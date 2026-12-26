package com.organizer.application.task;

import com.organizer.coreconfig.id.WorkspaceId;
import com.organizer.coreconfig.page.Page;
import com.organizer.coreconfig.page.PageQuery;
import com.organizer.domain.task.TaskDefinition;

public interface ListTaskDefinitionsUseCase {
  Page<TaskDefinition> execute(
      WorkspaceId workspaceId, PageQuery pageQuery, boolean includeArchived);
}
