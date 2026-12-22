package com.organizer.application.task;

import com.organizer.coreconfig.id.TaskDefinitionId;
import com.organizer.coreconfig.id.UserId;
import com.organizer.coreconfig.id.WorkspaceId;
import com.organizer.domain.task.Priority;
import java.time.LocalDate;

public record UpdateTaskDefinitionCommand(
    UserId actingUserId,
    WorkspaceId workspaceId,
    TaskDefinitionId taskDefinitionId,
    String title,
    String description,
    Integer effort,
    Priority priority,
    String recurrenceRule,
    LocalDate recurrenceStart) {}
