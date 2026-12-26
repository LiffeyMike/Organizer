package com.organizer.application.task;

import com.organizer.coreconfig.id.TaskDefinitionId;
import com.organizer.coreconfig.id.WorkspaceId;
import com.organizer.coreconfig.page.Page;
import com.organizer.coreconfig.page.PageQuery;
import com.organizer.domain.task.TaskDefinition;

public interface ListSubDefinitionsUseCase {

  Page<TaskDefinition> execute(
      TaskDefinitionId parentId,
      WorkspaceId workspaceId,
      PageQuery pageQuery,
      boolean includeArchived);
}
