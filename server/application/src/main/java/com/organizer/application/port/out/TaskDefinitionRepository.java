package com.organizer.application.port.out;

import com.organizer.coreconfig.id.TaskDefinitionId;
import com.organizer.coreconfig.id.WorkspaceId;
import com.organizer.coreconfig.page.Page;
import com.organizer.coreconfig.page.PageQuery;
import com.organizer.domain.task.TaskDefinition;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface TaskDefinitionRepository {

  TaskDefinition save(TaskDefinition definition);

  Optional<TaskDefinition> findByIdAndWorkspace(TaskDefinitionId id, WorkspaceId workspaceId);

  Optional<WorkspaceId> findWorkspaceIdOf(TaskDefinitionId id);

  Page<TaskDefinition> findPageByWorkspace(
      WorkspaceId workspaceId, PageQuery pageQuery, boolean includeArchived);

  Page<TaskDefinition> findPageOfSubDefinitions(
      TaskDefinitionId parentId,
      WorkspaceId workspaceId,
      PageQuery pageQuery,
      boolean includeArchived);

  List<TaskDefinition> findActiveSubDefinitions(TaskDefinitionId parentId, WorkspaceId workspaceId);

  List<TaskDefinition> findAllByIdsAndWorkspace(
      Collection<TaskDefinitionId> ids, WorkspaceId workspaceId);
}
