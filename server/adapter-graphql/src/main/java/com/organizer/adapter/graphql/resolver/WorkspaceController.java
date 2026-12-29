package com.organizer.adapter.graphql.resolver;

import com.organizer.adapter.graphql.context.AuthContext;
import com.organizer.adapter.graphql.dto.Workspace;
import com.organizer.adapter.graphql.id.GlobalId;
import com.organizer.adapter.graphql.pagination.Connection;
import com.organizer.adapter.graphql.pagination.Connections;
import com.organizer.adapter.graphql.pagination.CursorPosition;
import com.organizer.adapter.security.AuthenticatedUser;
import com.organizer.application.workspace.GetWorkspaceUseCase;
import com.organizer.application.workspace.ListMyWorkspacesUseCase;
import com.organizer.coreconfig.id.UserId;
import com.organizer.coreconfig.id.WorkspaceId;
import com.organizer.coreconfig.page.PageQuery;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.ContextValue;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

@Controller
public class WorkspaceController {

  private final GetWorkspaceUseCase getWorkspaceUseCase;
  private final ListMyWorkspacesUseCase listMyWorkspacesUseCase;

  public WorkspaceController(
      GetWorkspaceUseCase getWorkspaceUseCase, ListMyWorkspacesUseCase listMyWorkspacesUseCase) {
    this.getWorkspaceUseCase = getWorkspaceUseCase;
    this.listMyWorkspacesUseCase = listMyWorkspacesUseCase;
  }

  @QueryMapping
  public Connection<Workspace> myWorkspaces(
      @ContextValue(name = AuthContext.PRINCIPAL_KEY, required = false) AuthenticatedUser principal,
      @Argument Integer first,
      @Argument String after,
      @Argument Integer last,
      @Argument String before) {
    UserId userId = AuthContext.requireUserId(principal);
    PageQuery pageQuery = Connections.pageQuery(first, after, last, before);
    return Connections.of(
        listMyWorkspacesUseCase.execute(userId, pageQuery),
        workspace -> new CursorPosition(workspace.createdAt(), workspace.id().id()),
        Workspace::from);
  }

  @QueryMapping
  public Workspace workspace(
      @Argument String id,
      @ContextValue(name = AuthContext.PRINCIPAL_KEY, required = false)
          AuthenticatedUser principal) {
    UserId callerId = AuthContext.requireUserId(principal);
    WorkspaceId workspaceId = new WorkspaceId(GlobalId.decode(id, Workspace.TYPE));
    return getWorkspaceUseCase.execute(callerId, workspaceId).map(Workspace::from).orElse(null);
  }
}
