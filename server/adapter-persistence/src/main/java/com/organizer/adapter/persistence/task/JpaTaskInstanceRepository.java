package com.organizer.adapter.persistence.task;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface JpaTaskInstanceRepository extends JpaRepository<JpaTaskInstance, UUID> {

  Optional<JpaTaskInstance> findByIdAndWorkspaceId(UUID id, UUID workspaceId);

  @Query("SELECT i.workspaceId FROM JpaTaskInstance i where i.id = :id")
  Optional<UUID> findWorkspaceIdById(@Param("id") UUID id);

  @Query(
      value =
          """
            SELECT i.* FROM task_instances i
            WHERE i.workspace_id = :workspaceId
            AND (CAST(:status AS VARCHAR) IS NULL OR i.status = CAST(:status AS VARCHAR))
            AND (CAST(:dueFrom as DATE) IS NULL OR i.due_date >= CAST(:dueFrom AS DATE))
            AND (CAST(:dueTo AS DATE) IS NULL OR i.due_date <= CAST(:dueTo AS DATE))
            AND (:hasCursor = false OR (i.created_at, i.id) > (:afterSortKey, :afterId))
            ORDER BY i.created_at ASC, i.id ASC
            LIMIT :fetchLimit
          """,
      nativeQuery = true)
  List<JpaTaskInstance> findForwardWorkspacePage(
      @Param("workspaceId") UUID workspaceId,
      @Param("status") String status,
      @Param("dueFrom") LocalDate dueFrom,
      @Param("dueTo") LocalDate dueTo,
      @Param("hasCursor") boolean hasCursor,
      @Param("afterSortKey") Instant afterSortKey,
      @Param("afterId") UUID afterId,
      @Param("fetchLimit") int fetchLimit);

  @Query(
      value =
          """
            SELECT i.* FROM task_instances i
            WHERE i.workspace_id = :workspaceId
            AND (CAST(:status AS VARCHAR) IS NULL OR i.status = CAST(:status AS VARCHAR))
            AND (CAST(:dueFrom as DATE) IS NULL OR i.due_date >= CAST(:dueFrom AS DATE))
            AND (CAST(:dueTo AS DATE) IS NULL OR i.due_date <= CAST(:dueTo AS DATE))
            AND (:hasCursor = false OR (i.created_at, i.id) < (:afterSortKey, :afterId))
            ORDER BY i.created_at DESC, i.id DESC
            LIMIT :fetchLimit
          """,
      nativeQuery = true)
  List<JpaTaskInstance> findBackwardWorkspacePage(
      @Param("workspaceId") UUID workspaceId,
      @Param("status") String status,
      @Param("dueFrom") LocalDate dueFrom,
      @Param("dueTo") LocalDate dueTo,
      @Param("hasCursor") boolean hasCursor,
      @Param("afterSortKey") Instant afterSortKey,
      @Param("afterId") UUID afterId,
      @Param("fetchLimit") int fetchLimit);

  @Query(
      value =
          """
            SELECT i.* FROM task_instances i
            WHERE i.workspace_id = :workspaceId
            AND i.definition_id = :definitionId
            AND (CAST(:status AS VARCHAR) IS NULL OR i.status = CAST(:status AS VARCHAR))
            AND (:hasCursor = false OR (i.created_at, i.id) > (:afterSortKey, :afterId))
            ORDER BY i.created_at ASC, i.id ASC
            LIMIT :fetchLimit
          """,
      nativeQuery = true)
  List<JpaTaskInstance> findForwardDefinitionPage(
      @Param("workspaceId") UUID workspaceId,
      @Param("definitionId") UUID definitionId,
      @Param("status") String status,
      @Param("hasCursor") boolean hasCursor,
      @Param("afterSortKey") Instant afterSortKey,
      @Param("afterId") UUID afterId,
      @Param("fetchLimit") int fetchLimit);

  @Query(
      value =
          """
            SELECT i.* FROM task_instances i
            WHERE i.workspace_id = :workspaceId
            AND i.definition_id = :definitionId
            AND (CAST(:status AS VARCHAR) IS NULL OR i.status = CAST(:status AS VARCHAR))
            AND (:hasCursor = false OR (i.created_at, i.id) < (:afterSortKey, :afterId))
            ORDER BY i.created_at DESC, i.id DESC
            LIMIT :fetchLimit
          """,
      nativeQuery = true)
  List<JpaTaskInstance> findBackwardDefinitionPage(
      @Param("workspaceId") UUID workspaceId,
      @Param("definitionId") UUID definitionId,
      @Param("status") String status,
      @Param("hasCursor") boolean hasCursor,
      @Param("afterSortKey") Instant afterSortKey,
      @Param("afterId") UUID afterId,
      @Param("fetchLimit") int fetchLimit);
}
