package com.organizer.application.task;

import com.organizer.domain.task.TaskDefinition;

public interface CreateTaskDefinitionUseCase {
  TaskDefinition execute(CreateTaskDefinitionCommand command);
}
