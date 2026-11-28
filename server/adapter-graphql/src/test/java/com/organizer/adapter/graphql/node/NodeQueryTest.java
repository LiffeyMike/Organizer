package com.organizer.adapter.graphql.node;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.organizer.adapter.graphql.context.AuthContext;
import com.organizer.adapter.graphql.resolver.UserNodeResolver;
import com.organizer.adapter.graphql.resolver.WorkspaceNodeResolver;
import com.organizer.adapter.security.AuthenticatedUser;
import com.organizer.application.user.GetUserUseCase;
import com.organizer.application.workspace.GetWorkspaceUseCase;
import com.organizer.coreconfig.id.UserId;
import com.organizer.coreconfig.id.WorkspaceId;
import com.organizer.domain.user.Email;
import com.organizer.domain.user.HashedPassword;
import com.organizer.domain.user.User;
import com.organizer.domain.workspace.Workspace;
import com.organizer.domain.workspace.WorkspaceType;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.graphql.test.autoconfigure.GraphQlTest;
import org.springframework.context.annotation.Import;
import org.springframework.graphql.test.tester.ExecutionGraphQlServiceTester;
import org.springframework.graphql.test.tester.GraphQlTester;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@GraphQlTest(NodeController.class)
@Import({UserNodeResolver.class, WorkspaceNodeResolver.class})
class NodeQueryTest {

  private static final User SIDESHOW_BOB =
      new User(
          new UserId(UUID.randomUUID()),
          new Email("sideshow.bob@krusty.clown"),
          new HashedPassword("irrelevant"),
          "Sideshow Bob",
          Instant.EPOCH);

  private static final AuthenticatedUser AUTHENTICATED_USER =
      new AuthenticatedUser(SIDESHOW_BOB.id(), SIDESHOW_BOB.email());

  private static final Workspace FUNHOUSE =
      new Workspace(
          new WorkspaceId(UUID.randomUUID()),
          "The Funhouse",
          WorkspaceType.SHARED,
          SIDESHOW_BOB.id(),
          Instant.EPOCH);

  private static final String NODE_QUERY =
      """
      query Node($id: ID!) {
        node(id: $id) {
          __typename
          id
          ... on User { email displayName }
          ... on Workspace { name type }
        }
      }
      """;

  @Autowired private ExecutionGraphQlServiceTester graphQlTester;

  @MockitoBean GetUserUseCase getUserUseCase;
  @MockitoBean GetWorkspaceUseCase getWorkspaceUseCase;

  private GraphQlTester as(AuthenticatedUser principal) {
    return graphQlTester
        .mutate()
        .configureExecutionInput((input, builder) ->
            builder.graphQLContext(ctx -> ctx.put(AuthContext.PRINCIPAL_KEY, principal)).build())
        .build();
  }

  @Test
  void nodeResolvesTheCallersOwnUser() {
    when(getUserUseCase.execute(SIDESHOW_BOB.id(), SIDESHOW_BOB.id()))
        .thenReturn(Optional.of(SIDESHOW_BOB));

    String sideshowBobGid = "gid://organizer/User/" + SIDESHOW_BOB.id().id();

    as(AUTHENTICATED_USER)
        .document(NODE_QUERY)
        .variable("id", sideshowBobGid)
        .execute()
        .path("node.__typename")
        .entity(String.class)
        .isEqualTo("User")
        .path("node.id")
        .entity(String.class)
        .isEqualTo(sideshowBobGid)
        .path("node.email")
        .entity(String.class)
        .isEqualTo("sideshow.bob@krusty.clown");
  }

  @Test
  void nodeForAnotherUserIsNull() {
    UserId krusty = new UserId(UUID.randomUUID());
    when(getUserUseCase.execute(SIDESHOW_BOB.id(), krusty)).thenReturn(Optional.empty());

    as(AUTHENTICATED_USER)
        .document(NODE_QUERY)
        .variable("id", "gid://organizer/User/" + krusty.id())
        .execute()
        .path("node")
        .valueIsNull();
  }

  @Test
  void nodeResolvesAWorkspaceTheCallerBelongsTo() {
    when(getWorkspaceUseCase.execute(SIDESHOW_BOB.id(), FUNHOUSE.id()))
        .thenReturn(Optional.of(FUNHOUSE));
    String funhouseGid = "gid://organizer/Workspace/" + FUNHOUSE.id().id();

    as(AUTHENTICATED_USER)
        .document(NODE_QUERY)
        .variable("id", funhouseGid)
        .execute()
        .path("node.__typename")
        .entity(String.class)
        .isEqualTo("Workspace")
        .path("node.id")
        .entity(String.class)
        .isEqualTo(funhouseGid)
        .path("node.name")
        .entity(String.class)
        .isEqualTo("The Funhouse")
        .path("node.type")
        .entity(String.class)
        .isEqualTo("SHARED");
  }

  @Test
  void nodeForAWorkspaceTheCallerIsNotInIsNull() {
    WorkspaceId badhouseId = new WorkspaceId(UUID.randomUUID());
    when(getWorkspaceUseCase.execute(SIDESHOW_BOB.id(), badhouseId)).thenReturn(Optional.empty());

    as(AUTHENTICATED_USER)
        .document(NODE_QUERY)
        .variable("id", "gid://organizer/Workspace/" + badhouseId.id())
        .execute()
        .path("node")
        .valueIsNull();
  }

  @Test
  void nodeWIthoutAPrincipalIsUnauthenticated() {
    graphQlTester
        .document(NODE_QUERY)
        .variable("id", "gid://organizer/User/" + SIDESHOW_BOB.id().id())
        .execute()
        .errors()
        .satisfy(errors ->
            assertThat(errors)
                .singleElement()
                .satisfies(error ->
                    assertThat(error.getExtensions()).containsEntry("code", "UNAUTHENTICATED")));
    verifyNoInteractions(getUserUseCase, getWorkspaceUseCase);
  }

  @Test
  void malformedIdIsBadUserInput() {
    as(AUTHENTICATED_USER)
        .document(NODE_QUERY)
        .variable("id", "gid://badgid")
        .execute()
        .errors()
        .satisfy(errors ->
            assertThat(errors)
                .singleElement()
                .satisfies(error ->
                    assertThat(error.getExtensions()).containsEntry("code", "BAD_USER_INPUT")));
  }
}
