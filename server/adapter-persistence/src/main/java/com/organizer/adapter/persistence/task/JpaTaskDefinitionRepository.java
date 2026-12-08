package com.organizer.adapter.persistence.task;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface JpaTaskDefinitionRepository extends JpaRepository<JpaTaskDefinition, UUID> {

  Optional<JpaTaskDefinition> findByIdAndWorkspaceId(UUID id, UUID workspaceId);

  @Query("SELECT d.workspaceId FROM JpaTaskDefinition d WHERE d.id = :id")
  Optional<UUID> findWorkspaceIdById(@Param("id") UUID id);

  List<JpaTaskDefinition> findByIdInAndWorkspaceId(Collection<UUID> ids, UUID workspaceId);

  List<JpaTaskDefinition> findByParentDefinitionIdAndWorkspaceIdAndArchivedAtIsNull(
      UUID parentDefinitionId, UUID workspaceId);

  @Query(
      value =
          """
          SELECT d.* FROM task_definitions d
          WHERE d.workspace_id = :workspaceId
            AND d.parent_definition_id IS NULL
            AND (:includeArchived OR d.archived_at IS NULL)
            AND (:hasCursor = false OR (d.created_at, d.id) > (:afterSortKey, :afterId))
          ORDER BY d.created_at ASC, d.id ASC
          LIMIT :fetchLimit
          """,
      nativeQuery = true)
  List<JpaTaskDefinition> findForwardTopLevelPage(
      @Param("workspaceId") UUID workspaceId,
      @Param("includeArchived") boolean includeArchived,
      @Param("hasCursor") boolean hasCursor,
      @Param("afterSortKey") Instant afterSortKey,
      @Param("afterId") UUID afterId,
      @Param("fetchLimit") int fetchLimit);

  @Query(
      value =
          """
          SELECT d.* FROM task_definitions d
          WHERE d.workspace_id = :workspaceId
            AND d.parent_definition_id IS NULL
            AND (:includeArchived OR d.archived_at IS NULL)
            AND (:hasCursor = false OR (d.created_at, d.id) < (:afterSortKey, :afterId))
          ORDER BY d.created_at DESC, d.id DESC
          LIMIT :fetchLimit
          """,
      nativeQuery = true)
  List<JpaTaskDefinition> findBackwardTopLevelPage(
      @Param("workspaceId") UUID workspaceId,
      @Param("includeArchived") boolean includeArchived,
      @Param("hasCursor") boolean hasCursor,
      @Param("afterSortKey") Instant afterSortKey,
      @Param("afterId") UUID afterId,
      @Param("fetchLimit") int fetchLimit);

  @Query(
      value =
          """
          SELECT d.* FROM task_definitions d
          WHERE d.workspace_id = :workspaceId
            AND d.parent_definition_id = :parentDefinitionId
            AND (:includeArchived OR d.archived_at IS NULL)
            AND (:hasCursor = false OR (d.created_at, d.id) > (:afterSortKey, :afterId))
          ORDER BY d.created_at ASC, d.id ASC
          LIMIT :fetchLimit
          """,
      nativeQuery = true)
  List<JpaTaskDefinition> findForwardSubDefinitionPage(
      @Param("workspaceId") UUID workspaceId,
      @Param("parentDefinitionId") UUID parentDefinitionId,
      @Param("includeArchived") boolean includeArchived,
      @Param("hasCursor") boolean hasCursor,
      @Param("afterSortKey") Instant afterSortKey,
      @Param("afterId") UUID afterId,
      @Param("fetchLimit") int fetchLimit);

  @Query(
      value =
          """
          SELECT d.* FROM task_definitions d
          WHERE d.workspace_id = :workspaceId
            AND d.parent_definition_id = :parentDefinitionId
            AND (:includeArchived OR d.archived_at IS NULL)
            AND (:hasCursor = false OR (d.created_at, d.id) < (:afterSortKey, :afterId))
          ORDER BY d.created_at DESC, d.id DESC
          LIMIT :fetchLimit
          """,
      nativeQuery = true)
  List<JpaTaskDefinition> findBackwardSubDefinitionPage(
      @Param("workspaceId") UUID workspaceId,
      @Param("parentDefinitionId") UUID parentDefinitionId,
      @Param("includeArchived") boolean includeArchived,
      @Param("hasCursor") boolean hasCursor,
      @Param("afterSortKey") Instant afterSortKey,
      @Param("afterId") UUID afterId,
      @Param("fetchLimit") int fetchLimit);
}
