package com.organizer.adapter.graphql.resolver;

import com.organizer.adapter.graphql.dto.TaskInstance;
import com.organizer.adapter.graphql.node.Node;
import com.organizer.adapter.graphql.node.NodeResolver;
import com.organizer.application.task.GetTaskInstanceUseCase;
import com.organizer.coreconfig.id.TaskInstanceId;
import com.organizer.coreconfig.id.UserId;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class TaskInstanceNodeResolver implements NodeResolver {

  private final GetTaskInstanceUseCase getTaskInstanceUseCase;

  public TaskInstanceNodeResolver(GetTaskInstanceUseCase getTaskInstanceUseCase) {
    this.getTaskInstanceUseCase = getTaskInstanceUseCase;
  }

  @Override
  public String typeName() {
    return TaskInstance.TYPE;
  }

  @Override
  public Optional<Node> resolve(UserId callerId, UUID id) {
    return getTaskInstanceUseCase.execute(callerId, new TaskInstanceId(id)).map(TaskInstance::from);
  }
}
