package com.organizer.adapter.persistence.task;

import com.organizer.coreconfig.id.TaskDefinitionId;
import com.organizer.coreconfig.id.TaskInstanceId;
import com.organizer.coreconfig.id.UserId;
import com.organizer.coreconfig.id.WorkspaceId;
import com.organizer.domain.task.TaskInstance;
import com.organizer.domain.task.TaskStatus;
import org.springframework.stereotype.Component;

@Component
class TaskInstanceMapper {

  TaskInstance toDomain(JpaTaskInstance entity) {
    return new TaskInstance(
        new TaskInstanceId(entity.getId()),
        new WorkspaceId(entity.getWorkspaceId()),
        new TaskDefinitionId(entity.getDefinitionId()),
        entity.getDueDate(),
        TaskStatus.valueOf(entity.getStatus()),
        entity.getCompletedBy() == null ? null : new UserId(entity.getCompletedBy()),
        entity.getCompletedAt(),
        entity.getCreatedAt());
  }

  JpaTaskInstance toEntity(TaskInstance instance) {
    JpaTaskInstance entity = new JpaTaskInstance();
    entity.setId(instance.id().id());
    entity.setWorkspaceId(instance.workspaceId().id());
    entity.setDefinitionId(instance.definitionId().id());
    entity.setDueDate(instance.dueDate());
    entity.setStatus(instance.status().name());
    entity.setCompletedBy(instance.completedBy() == null ? null : instance.completedBy().id());
    entity.setCompletedAt(instance.completedAt());
    entity.setCreatedAt(instance.createdAt());

    return entity;
  }
}
