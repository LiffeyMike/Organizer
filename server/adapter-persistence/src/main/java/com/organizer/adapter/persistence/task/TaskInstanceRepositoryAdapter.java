package com.organizer.adapter.persistence.task;

import com.organizer.adapter.persistence.page.KeysetPages;
import com.organizer.application.port.out.TaskInstanceRepository;
import com.organizer.application.task.TaskInstanceFilter;
import com.organizer.coreconfig.id.TaskDefinitionId;
import com.organizer.coreconfig.id.TaskInstanceId;
import com.organizer.coreconfig.id.WorkspaceId;
import com.organizer.coreconfig.page.Page;
import com.organizer.coreconfig.page.PageQuery;
import com.organizer.domain.task.TaskInstance;
import com.organizer.domain.task.TaskStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class TaskInstanceRepositoryAdapter implements TaskInstanceRepository {

  private final JpaTaskInstanceRepository repository;
  private final TaskInstanceMapper mapper;

  public TaskInstanceRepositoryAdapter(
      JpaTaskInstanceRepository repository, TaskInstanceMapper mapper) {
    this.repository = repository;
    this.mapper = mapper;
  }

  @Override
  public TaskInstance save(TaskInstance instance) {
    return mapper.toDomain(repository.save(mapper.toEntity(instance)));
  }

  @Override
  public Optional<TaskInstance> findByIdAndWorkspace(TaskInstanceId id, WorkspaceId workspaceId) {
    return repository.findByIdAndWorkspaceId(id.id(), workspaceId.id()).map(mapper::toDomain);
  }

  @Override
  public Optional<WorkspaceId> findWorkspaceIdOf(TaskInstanceId id) {
    return repository.findWorkspaceIdById(id.id()).map(WorkspaceId::new);
  }

  @Override
  public Page<TaskInstance> findPageByDefinition(
      TaskDefinitionId definitionId,
      WorkspaceId workspaceId,
      PageQuery pageQuery,
      TaskStatus statusOrNull) {
    boolean hasCursor = KeysetPages.hasCursor(pageQuery);
    int fetchLimit = KeysetPages.fetchLimit(pageQuery);
    String status = statusOrNull == null ? null : statusOrNull.name();

    List<JpaTaskInstance> rows =
        pageQuery.backward()
            ? repository.findBackwardDefinitionPage(
                workspaceId.id(),
                definitionId.id(),
                status,
                hasCursor,
                pageQuery.afterSortKey(),
                pageQuery.afterId(),
                fetchLimit)
            : repository.findForwardDefinitionPage(
                workspaceId.id(),
                definitionId.id(),
                status,
                hasCursor,
                pageQuery.afterSortKey(),
                pageQuery.afterId(),
                fetchLimit);

    return KeysetPages.toPage(rows, pageQuery, mapper::toDomain);
  }

  @Override
  public Page<TaskInstance> findPageByWorkspace(
      WorkspaceId workspaceId, PageQuery pageQuery, TaskInstanceFilter filter) {
    boolean hasCursor = KeysetPages.hasCursor(pageQuery);
    int fetchLimit = KeysetPages.fetchLimit(pageQuery);
    String status = filter.status() == null ? null : filter.status().name();

    List<JpaTaskInstance> rows =
        pageQuery.backward()
            ? repository.findBackwardWorkspacePage(
                workspaceId.id(),
                status,
                filter.dueFrom(),
                filter.dueTo(),
                hasCursor,
                pageQuery.afterSortKey(),
                pageQuery.afterId(),
                fetchLimit)
            : repository.findForwardWorkspacePage(
                workspaceId.id(),
                status,
                filter.dueFrom(),
                filter.dueTo(),
                hasCursor,
                pageQuery.afterSortKey(),
                pageQuery.afterId(),
                fetchLimit);

    return KeysetPages.toPage(rows, pageQuery, mapper::toDomain);
  }
}
