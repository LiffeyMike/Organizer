package com.organizer.application.task;

import com.organizer.domain.task.TaskDefinition;

public interface UpdateTaskDefinitionUseCase {
  TaskDefinition execute(UpdateTaskDefinitionCommand command);
}
