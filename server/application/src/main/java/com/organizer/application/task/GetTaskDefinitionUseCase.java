package com.organizer.application.task;

import com.organizer.coreconfig.id.TaskDefinitionId;
import com.organizer.coreconfig.id.UserId;
import com.organizer.domain.task.TaskDefinition;
import java.util.Optional;

public interface GetTaskDefinitionUseCase {

  Optional<TaskDefinition> execute(UserId callerId, TaskDefinitionId taskDefinitionId);
}
