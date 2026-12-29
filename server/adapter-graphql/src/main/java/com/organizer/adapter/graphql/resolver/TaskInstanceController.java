package com.organizer.adapter.graphql.resolver;

import com.organizer.adapter.graphql.dto.TaskInstance;
import com.organizer.adapter.graphql.dto.Workspace;
import com.organizer.adapter.graphql.error.BadUserInputException;
import com.organizer.adapter.graphql.pagination.Connection;
import com.organizer.adapter.graphql.pagination.Connections;
import com.organizer.adapter.graphql.pagination.CursorPosition;
import com.organizer.application.task.ListTaskInstancesUseCase;
import com.organizer.application.task.TaskInstanceFilter;
import com.organizer.domain.task.TaskStatus;
import java.time.LocalDate;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller
public class TaskInstanceController {

  private final ListTaskInstancesUseCase listTaskInstancesUseCase;

  public TaskInstanceController(ListTaskInstancesUseCase listTaskInstancesUseCase) {
    this.listTaskInstancesUseCase = listTaskInstancesUseCase;
  }

  @SchemaMapping(typeName = Workspace.TYPE)
  public Connection<TaskInstance> taskInstances(
      Workspace workspace,
      @Argument Integer first,
      @Argument String after,
      @Argument Integer last,
      @Argument String before,
      @Argument LocalDate from,
      @Argument LocalDate to,
      @Argument TaskStatus status) {
    if (from != null && to != null && from.isAfter(to)) {
      throw new BadUserInputException("'from' must not be after 'to'");
    }
    TaskInstanceFilter filter = new TaskInstanceFilter(status, from, to);

    return Connections.of(
        listTaskInstancesUseCase.execute(
            workspace.workspaceId(), Connections.pageQuery(first, after, last, before), filter),
        instance -> new CursorPosition(instance.createdAt(), instance.id().id()),
        TaskInstance::from);
  }
}
