package com.organizer.domain.event;

import com.organizer.coreconfig.id.WorkspaceId;
import com.organizer.domain.task.TaskInstance;

public record TaskInstanceChangedEvent(
    WorkspaceId workspaceId, ChangeType changeType, TaskInstance instance) {

  public static TaskInstanceChangedEvent of(ChangeType changeType, TaskInstance instance) {
    return new TaskInstanceChangedEvent(instance.workspaceId(), changeType, instance);
  }
}
