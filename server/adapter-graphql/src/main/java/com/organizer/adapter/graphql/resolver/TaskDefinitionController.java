package com.organizer.adapter.graphql.resolver;

import com.organizer.adapter.graphql.dto.TaskDefinition;
import com.organizer.adapter.graphql.dto.Workspace;
import com.organizer.adapter.graphql.pagination.Connection;
import com.organizer.adapter.graphql.pagination.Connections;
import com.organizer.adapter.graphql.pagination.CursorPosition;
import com.organizer.application.task.ListTaskDefinitionsUseCase;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller
public class TaskDefinitionController {

  private final ListTaskDefinitionsUseCase listTaskDefinitionsUseCase;

  public TaskDefinitionController(ListTaskDefinitionsUseCase listTaskDefinitionsUseCase) {
    this.listTaskDefinitionsUseCase = listTaskDefinitionsUseCase;
  }

  @SchemaMapping(typeName = Workspace.TYPE)
  public Connection<TaskDefinition> taskDefinitions(
      Workspace workspace,
      @Argument Integer first,
      @Argument String after,
      @Argument Integer last,
      @Argument String before,
      @Argument Boolean includeArchived) {
    return Connections.of(
        listTaskDefinitionsUseCase.execute(
            workspace.workspaceId(),
            Connections.pageQuery(first, after, last, before),
            Boolean.TRUE.equals(includeArchived)),
        definition -> new CursorPosition(definition.createdAt(), definition.id().id()),
        TaskDefinition::from);
  }
}
