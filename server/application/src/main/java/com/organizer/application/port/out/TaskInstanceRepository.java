package com.organizer.application.port.out;

import com.organizer.application.task.TaskInstanceFilter;
import com.organizer.coreconfig.id.TaskDefinitionId;
import com.organizer.coreconfig.id.TaskInstanceId;
import com.organizer.coreconfig.id.WorkspaceId;
import com.organizer.coreconfig.page.Page;
import com.organizer.coreconfig.page.PageQuery;
import com.organizer.domain.task.TaskInstance;
import com.organizer.domain.task.TaskStatus;
import java.util.Optional;

public interface TaskInstanceRepository {

  TaskInstance save(TaskInstance instance);

  Optional<TaskInstance> findByIdAndWorkspace(TaskInstanceId id, WorkspaceId workspaceId);

  Optional<WorkspaceId> findWorkspaceIdOf(TaskInstanceId id);

  Page<TaskInstance> findPageByDefinition(
      TaskDefinitionId definitionId,
      WorkspaceId workspaceId,
      PageQuery pageQuery,
      TaskStatus statusOrNull);

  Page<TaskInstance> findPageByWorkspace(
      WorkspaceId workspaceId, PageQuery pageQuery, TaskInstanceFilter filter);
}
