package com.organizer.adapter.persistence.task;

import com.organizer.coreconfig.id.TaskDefinitionId;
import com.organizer.coreconfig.id.UserId;
import com.organizer.coreconfig.id.WorkspaceId;
import com.organizer.domain.task.Priority;
import com.organizer.domain.task.RecurrenceRule;
import com.organizer.domain.task.TaskDefinition;
import com.organizer.domain.task.TaskDefinitionType;
import org.springframework.stereotype.Component;

@Component
class TaskDefinitionMapper {

  TaskDefinition toDomain(JpaTaskDefinition entity) {
    return new TaskDefinition(
        new TaskDefinitionId(entity.getId()),
        new WorkspaceId(entity.getWorkspaceId()),
        entity.getTitle(),
        entity.getDescription(),
        entity.getEffort(),
        Priority.valueOf(entity.getPriority()),
        TaskDefinitionType.valueOf(entity.getType()),
        entity.getRecurrenceRule() == null
            ? null
            : new RecurrenceRule(entity.getRecurrenceRule(), entity.getRecurrenceStart()),
        entity.getParentDefinitionId() == null
            ? null
            : new TaskDefinitionId(entity.getParentDefinitionId()),
        new UserId(entity.getCreatedBy()),
        entity.getCreatedAt(),
        entity.getUpdatedAt(),
        entity.getArchivedAt());
  }

  JpaTaskDefinition toEntity(TaskDefinition definition) {
    JpaTaskDefinition entity = new JpaTaskDefinition();
    entity.setId(definition.id().id());
    entity.setWorkspaceId(definition.workspaceId().id());
    entity.setTitle(definition.title());
    entity.setDescription(definition.description());
    entity.setEffort(definition.effort());
    entity.setPriority(definition.priority().name());
    entity.setType(definition.type().name());
    entity.setRecurrenceRule(
        definition.recurrenceRule() == null ? null : definition.recurrenceRule().rrule());
    entity.setRecurrenceStart(
        definition.recurrenceRule() == null ? null : definition.recurrenceRule().dtStart());
    entity.setParentDefinitionId(
        definition.parentDefinitionId() == null ? null : definition.parentDefinitionId().id());
    entity.setCreatedBy(definition.createdBy().id());
    entity.setCreatedAt(definition.createdAt());
    entity.setUpdatedAt(definition.updatedAt());
    entity.setArchivedAt(definition.archivedAt());
    return entity;
  }
}
