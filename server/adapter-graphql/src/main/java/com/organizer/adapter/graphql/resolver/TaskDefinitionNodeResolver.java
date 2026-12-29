package com.organizer.adapter.graphql.resolver;

import com.organizer.adapter.graphql.dto.TaskDefinition;
import com.organizer.adapter.graphql.node.Node;
import com.organizer.adapter.graphql.node.NodeResolver;
import com.organizer.application.task.GetTaskDefinitionUseCase;
import com.organizer.coreconfig.id.TaskDefinitionId;
import com.organizer.coreconfig.id.UserId;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class TaskDefinitionNodeResolver implements NodeResolver {

  private final GetTaskDefinitionUseCase getTaskDefinitionUseCase;

  public TaskDefinitionNodeResolver(GetTaskDefinitionUseCase getTaskDefinitionUseCase) {
    this.getTaskDefinitionUseCase = getTaskDefinitionUseCase;
  }

  @Override
  public String typeName() {
    return TaskDefinition.TYPE;
  }

  @Override
  public Optional<Node> resolve(UserId callerId, UUID id) {
    return getTaskDefinitionUseCase
        .execute(callerId, new TaskDefinitionId(id))
        .map(TaskDefinition::from);
  }
}
