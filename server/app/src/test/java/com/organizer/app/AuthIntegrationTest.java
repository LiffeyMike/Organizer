package com.organizer.app;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.graphql.test.autoconfigure.tester.AutoConfigureHttpGraphQlTester;
import org.springframework.graphql.test.tester.HttpGraphQlTester;

@AutoConfigureHttpGraphQlTester
class AuthIntegrationTest extends AbstractIntegrationTest {

  private static final String REGISTER =
      """
        mutation Register($input: UserRegisterInput!) {
          userRegister(input: $input) {
            session { accessToken refreshToken user { id email } }
            userErrors { message code }
          }
        }
      """;

  private static final String MY_WORKSPACES =
      """
        query {
          myWorkspaces(first: 10) {
            edges { node { id name type } }
          }
        }
      """;

  private static final String SESSION_REFRESH =
      """
        mutation Refresh($input: SessionRefreshInput!) {
          sessionRefresh(input: $input) {
            session { accessToken refreshToken }
            userErrors { code }
          }
        }
      """;

  @Autowired HttpGraphQlTester graphQlTester;

  @Test
  void registerCreatesExactlyOnePersonalWorkspace() {
    var registration =
        graphQlTester
            .document(REGISTER)
            .variable(
                "input",
                Map.of(
                    "email", "mark@facebook.com",
                    "password", "friend",
                    "displayName", "Mark"))
            .execute();

    registration.path("userRegister.userErrors").entityList(Object.class).hasSize(0);
    String accessToken =
        registration.path("userRegister.session.accessToken").entity(String.class).get();

    var workspaces =
        graphQlTester
            .mutate()
            .header("Authorization", "Bearer " + accessToken)
            .build()
            .document(MY_WORKSPACES)
            .execute();

    workspaces.path("myWorkspaces.edges").entityList(Object.class).hasSize(1);
    workspaces.path("myWorkspaces.edges[0].node.type").entity(String.class).isEqualTo("PERSONAL");
    workspaces
        .path("myWorkspaces.edges[0].node.name")
        .entity(String.class)
        .isEqualTo("Mark's Organizer");
  }

  @Test
  void replayingARotatedRefreshTokenRevokesTheWholeFamily() {
    var registration =
        graphQlTester
            .document(REGISTER)
            .variable(
                "input",
                Map.of(
                    "email", "fish@tank.com",
                    "password", "food",
                    "displayName", "Nemo"))
            .execute();
    String originalRefreshToken =
        registration.path("userRegister.session.refreshToken").entity(String.class).get();

    var firstRotation =
        graphQlTester
            .document(SESSION_REFRESH)
            .variable("input", Map.of("refreshToken", originalRefreshToken))
            .execute();

    firstRotation.path("sessionRefresh.userErrors").entityList(Object.class).hasSize(0);
    String rotatedRefreshToken =
        firstRotation.path("sessionRefresh.session.refreshToken").entity(String.class).get();

    var replay =
        graphQlTester
            .document(SESSION_REFRESH)
            .variable("input", Map.of("refreshToken", originalRefreshToken))
            .execute();

    replay
        .path("sessionRefresh.userErrors[0].code")
        .entity(String.class)
        .isEqualTo("INVALID_CREDENTIALS");

    var legitimateRetry =
        graphQlTester
            .document(SESSION_REFRESH)
            .variable("input", Map.of("refreshToken", rotatedRefreshToken))
            .execute();

    legitimateRetry
        .path("sessionRefresh.userErrors[0].code")
        .entity(String.class)
        .isEqualTo("INVALID_CREDENTIALS");
  }

  @Test
  void aSecondUsersMyWorkspacesNeverContainsTheFirstUsersWorkspace() {
    String firstToken = registerAndGetAccessToken("owner@example.com", "Owner");
    registerAndGetAccessToken("other@example.com", "Other");

    var firstUsersWorkspaces =
        graphQlTester
            .mutate()
            .header("Authorization", "Bearer " + firstToken)
            .build()
            .document(MY_WORKSPACES)
            .execute();

    firstUsersWorkspaces.path("myWorkspaces.edges").entityList(Object.class).hasSize(1);
    firstUsersWorkspaces
        .path("myWorkspaces.edges[0].node.name")
        .entity(String.class)
        .isEqualTo("Owner's Organizer");
  }

  @Test
  void nodeQueryResolvesAUsersOwnGlobalId() {
    var registration =
        graphQlTester
            .document(REGISTER)
            .variable(
                "input",
                Map.of(
                    "email", "luke@skywalker.gal",
                    "password", "the one",
                    "displayName", "Luke"))
            .execute();

    String accessToken =
        registration.path("userRegister.session.accessToken").entity(String.class).get();
    String userGid = registration.path("userRegister.session.user.id").entity(String.class).get();

    graphQlTester
        .mutate()
        .header("Authorization", "Bearer " + accessToken)
        .build()
        .document("query($id: ID!) { node(id: $id) { id } }")
        .variable("id", userGid)
        .execute()
        .path("node.id")
        .entity(String.class)
        .isEqualTo(userGid);
  }

  private String registerAndGetAccessToken(String email, String displayName) {
    return graphQlTester
        .document(REGISTER)
        .variable(
            "input",
            Map.of(
                "email", email,
                "password", "test1234",
                "displayName", displayName))
        .execute()
        .path("userRegister.session.accessToken")
        .entity(String.class)
        .get();
  }
}
