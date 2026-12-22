package com.organizer.application.task;

import com.organizer.coreconfig.id.TaskDefinitionId;
import com.organizer.coreconfig.id.UserId;
import com.organizer.coreconfig.id.WorkspaceId;
import com.organizer.domain.task.Priority;
import com.organizer.domain.task.TaskDefinitionType;
import java.time.LocalDate;

public record CreateTaskDefinitionCommand(
    UserId actingUserId,
    WorkspaceId workspaceId,
    String title,
    String description,
    Integer effort,
    Priority priority,
    TaskDefinitionType type,
    TaskDefinitionId parentDefinitionId,
    LocalDate dueDate,
    String recurrenceRule,
    LocalDate recurrenceStart) {}
