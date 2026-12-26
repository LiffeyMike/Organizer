package com.organizer.application.task;

import com.organizer.coreconfig.id.TaskDefinitionId;
import com.organizer.coreconfig.id.WorkspaceId;
import com.organizer.domain.task.TaskDefinition;
import java.util.Collection;
import java.util.List;

public interface ListTaskDefinitionsByIdsUseCase {

  List<TaskDefinition> execute(WorkspaceId workspaceId, Collection<TaskDefinitionId> ids);
}
