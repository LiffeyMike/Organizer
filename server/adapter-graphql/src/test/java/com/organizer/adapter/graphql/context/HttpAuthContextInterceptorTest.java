package com.organizer.adapter.graphql.context;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.organizer.adapter.graphql.error.UseCaseInvoker;
import com.organizer.adapter.graphql.resolver.AuthController;
import com.organizer.adapter.security.AuthenticatedUser;
import com.organizer.application.user.AuthResult;
import com.organizer.application.user.GetCurrentUserUseCase;
import com.organizer.application.user.LoginCommand;
import com.organizer.application.user.LoginUseCase;
import com.organizer.application.user.RefreshTokenUseCase;
import com.organizer.application.user.RegisterUserUseCase;
import com.organizer.coreconfig.id.UserId;
import com.organizer.domain.auth.TokenPair;
import com.organizer.domain.user.Email;
import com.organizer.domain.user.HashedPassword;
import com.organizer.domain.user.User;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.graphql.test.autoconfigure.GraphQlTest;
import org.springframework.context.annotation.Import;
import org.springframework.graphql.ExecutionGraphQlService;
import org.springframework.graphql.server.WebGraphQlHandler;
import org.springframework.graphql.test.tester.WebGraphQlTester;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@GraphQlTest(AuthController.class)
@Import({UseCaseInvoker.class, HttpAuthContextInterceptor.class})
public class HttpAuthContextInterceptorTest {

  private static final User ROBERT =
      new User(
          new UserId(UUID.randomUUID()),
          new Email("robert@tenet.mov"),
          new HashedPassword("irrelevant"),
          "Robert",
          Instant.EPOCH);

  @Autowired ExecutionGraphQlService graphQlService;
  @Autowired HttpAuthContextInterceptor interceptor;

  @MockitoBean RegisterUserUseCase registerUserUseCase;
  @MockitoBean LoginUseCase loginUseCase;
  @MockitoBean RefreshTokenUseCase refreshTokenUseCase;
  @MockitoBean GetCurrentUserUseCase getCurrentUserUseCase;

  private WebGraphQlTester tester;

  @BeforeEach
  void setup() {
    tester =
        WebGraphQlTester.builder(
                WebGraphQlHandler.builder(graphQlService).interceptor(interceptor).build())
            .build();
  }

  @AfterEach
  void clearSecurityContext() {
    SecurityContextHolder.clearContext();
  }

  @Test
  void authenticatedRequestReachesResolversAsThePrincipal() {
    signIn(
        new UsernamePasswordAuthenticationToken(
            new AuthenticatedUser(ROBERT.id(), ROBERT.email()), null, List.of()));

    when(getCurrentUserUseCase.execute(ROBERT.id())).thenReturn(ROBERT);

    tester
        .document("{ me { email } }")
        .execute()
        .path("me.email")
        .entity(String.class)
        .isEqualTo("robert@tenet.mov");
  }

  @Test
  void anonymousRequestHasNoPrincipal() {
    signIn(
        new AnonymousAuthenticationToken(
            "key", "anonymous", AuthorityUtils.createAuthorityList("ROLE_ANONYMOUS")));

    tester
        .document("{ me { email } }")
        .execute()
        .errors()
        .satisfy(errors ->
            assertThat(errors)
                .singleElement()
                .satisfies(error ->
                    assertThat(error.getExtensions()).containsEntry("code", "UNAUTHENTICATED")));

    verifyNoInteractions(getCurrentUserUseCase);
  }

  @Test
  void unauthenticatedMutationsStillExecute() {
    when(loginUseCase.execute(new LoginCommand("robert@tenet.mov", "anypass")))
        .thenReturn(new AuthResult(ROBERT, new TokenPair("access-token", "refresh-token")));

    tester
        .document(
            """
              mutation {
                sessionCreate(input: { email: "robert@tenet.mov", password: "anypass" }) {
                  session { accessToken }
                }
              }
            """)
        .execute()
        .path("sessionCreate.session.accessToken")
        .entity(String.class)
        .isEqualTo("access-token");
  }

  private static void signIn(Authentication authentication) {
    SecurityContext context = SecurityContextHolder.createEmptyContext();
    context.setAuthentication(authentication);
    SecurityContextHolder.setContext(context);
  }
}
