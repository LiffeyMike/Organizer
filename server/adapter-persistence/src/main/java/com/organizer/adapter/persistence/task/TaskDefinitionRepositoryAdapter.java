package com.organizer.adapter.persistence.task;

import com.organizer.adapter.persistence.page.KeysetPages;
import com.organizer.application.port.out.TaskDefinitionRepository;
import com.organizer.coreconfig.id.TaskDefinitionId;
import com.organizer.coreconfig.id.WorkspaceId;
import com.organizer.coreconfig.page.Page;
import com.organizer.coreconfig.page.PageQuery;
import com.organizer.domain.task.TaskDefinition;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class TaskDefinitionRepositoryAdapter implements TaskDefinitionRepository {

  private final JpaTaskDefinitionRepository repository;
  private final TaskDefinitionMapper mapper;

  public TaskDefinitionRepositoryAdapter(
      JpaTaskDefinitionRepository repository, TaskDefinitionMapper mapper) {
    this.repository = repository;
    this.mapper = mapper;
  }

  @Override
  public TaskDefinition save(TaskDefinition definition) {
    return mapper.toDomain(repository.save(mapper.toEntity(definition)));
  }

  @Override
  public Optional<TaskDefinition> findByIdAndWorkspace(
      TaskDefinitionId id, WorkspaceId workspaceId) {
    return repository.findByIdAndWorkspaceId(id.id(), workspaceId.id()).map(mapper::toDomain);
  }

  @Override
  public Optional<WorkspaceId> findWorkspaceIdOf(TaskDefinitionId id) {
    return repository.findWorkspaceIdById(id.id()).map(WorkspaceId::new);
  }

  @Override
  public Page<TaskDefinition> findPageByWorkspace(
      WorkspaceId workspaceId, PageQuery pageQuery, boolean includeArchived) {
    boolean hasCursor = KeysetPages.hasCursor(pageQuery);
    int fetchLimit = KeysetPages.fetchLimit(pageQuery);
    List<JpaTaskDefinition> rows =
        pageQuery.backward()
            ? repository.findBackwardTopLevelPage(
                workspaceId.id(),
                includeArchived,
                hasCursor,
                pageQuery.afterSortKey(),
                pageQuery.afterId(),
                fetchLimit)
            : repository.findForwardTopLevelPage(
                workspaceId.id(),
                includeArchived,
                hasCursor,
                pageQuery.afterSortKey(),
                pageQuery.afterId(),
                fetchLimit);

    return KeysetPages.toPage(rows, pageQuery, mapper::toDomain);
  }

  @Override
  public Page<TaskDefinition> findPageOfSubDefinitions(
      TaskDefinitionId parentId,
      WorkspaceId workspaceId,
      PageQuery pageQuery,
      boolean includeArchived) {
    boolean hasCursor = KeysetPages.hasCursor(pageQuery);
    int fetchLimit = KeysetPages.fetchLimit(pageQuery);
    List<JpaTaskDefinition> rows =
        pageQuery.backward()
            ? repository.findBackwardSubDefinitionPage(
                workspaceId.id(),
                parentId.id(),
                includeArchived,
                hasCursor,
                pageQuery.afterSortKey(),
                pageQuery.afterId(),
                fetchLimit)
            : repository.findForwardSubDefinitionPage(
                workspaceId.id(),
                parentId.id(),
                includeArchived,
                hasCursor,
                pageQuery.afterSortKey(),
                pageQuery.afterId(),
                fetchLimit);

    return KeysetPages.toPage(rows, pageQuery, mapper::toDomain);
  }

  @Override
  public List<TaskDefinition> findActiveSubDefinitions(
      TaskDefinitionId parentId, WorkspaceId workspaceId) {
    return repository
        .findByParentDefinitionIdAndWorkspaceIdAndArchivedAtIsNull(parentId.id(), workspaceId.id())
        .stream()
        .map(mapper::toDomain)
        .toList();
  }

  @Override
  public List<TaskDefinition> findAllByIdsAndWorkspace(
      Collection<TaskDefinitionId> ids, WorkspaceId workspaceId) {
    if (ids.isEmpty()) {
      return List.of();
    }

    return repository
        .findByIdInAndWorkspaceId(ids.stream().map(TaskDefinitionId::id).toList(), workspaceId.id())
        .stream()
        .map(mapper::toDomain)
        .toList();
  }
}
