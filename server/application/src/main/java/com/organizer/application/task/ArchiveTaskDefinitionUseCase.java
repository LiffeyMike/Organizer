package com.organizer.application.task;

import com.organizer.coreconfig.id.TaskDefinitionId;
import com.organizer.coreconfig.id.UserId;
import com.organizer.coreconfig.id.WorkspaceId;
import com.organizer.domain.task.TaskDefinition;

public interface ArchiveTaskDefinitionUseCase {
  TaskDefinition execute(UserId actingUserId, WorkspaceId workspaceId, TaskDefinitionId id);
}
