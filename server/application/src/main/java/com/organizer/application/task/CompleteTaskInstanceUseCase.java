package com.organizer.application.task;

import com.organizer.coreconfig.id.TaskInstanceId;
import com.organizer.coreconfig.id.UserId;
import com.organizer.coreconfig.id.WorkspaceId;
import com.organizer.domain.task.TaskInstance;

public interface CompleteTaskInstanceUseCase {
  TaskInstance execute(UserId actingUserId, WorkspaceId workspaceId, TaskInstanceId id);
}
