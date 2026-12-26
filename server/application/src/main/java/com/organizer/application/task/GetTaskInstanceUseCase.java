package com.organizer.application.task;

import com.organizer.coreconfig.id.TaskInstanceId;
import com.organizer.coreconfig.id.UserId;
import com.organizer.domain.task.TaskInstance;
import java.util.Optional;

public interface GetTaskInstanceUseCase {

  Optional<TaskInstance> execute(UserId callerId, TaskInstanceId taskInstanceId);
}
