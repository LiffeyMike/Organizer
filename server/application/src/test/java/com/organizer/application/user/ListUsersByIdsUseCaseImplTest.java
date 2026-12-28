package com.organizer.application.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.organizer.application.port.out.UserRepository;
import com.organizer.coreconfig.id.UserId;
import com.organizer.domain.user.Email;
import com.organizer.domain.user.HashedPassword;
import com.organizer.domain.user.User;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ListUsersByIdsUseCaseImplTest {

  @Mock UserRepository userRepository;

  private ListUsersByIdsUseCaseImpl useCase;

  @BeforeEach
  void setup() {
    useCase = new ListUsersByIdsUseCaseImpl(userRepository);
  }

  @Test
  void delegatesToTheRepository() {
    Clock fixedClock = Clock.fixed(Instant.parse("2026-01-01T09:00:00Z"), ZoneOffset.UTC);
    List<User> users =
        List.of(
            User.register(
                new UserId(UUID.randomUUID()),
                new Email("a@test.com"),
                new HashedPassword("irrelevant"),
                "A team user",
                fixedClock),
            User.register(
                new UserId(UUID.randomUUID()),
                new Email("b@test.com"),
                new HashedPassword("irrelevant"),
                "B team user",
                fixedClock));
    List<UserId> ids = users.stream().map(User::id).toList();

    when(userRepository.findAllByIds(ids)).thenReturn(users);

    List<User> result = useCase.execute(ids);

    assertThat(result).isSameAs(users);
  }
}
