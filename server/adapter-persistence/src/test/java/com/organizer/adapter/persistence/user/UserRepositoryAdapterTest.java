package com.organizer.adapter.persistence.user;

import static org.assertj.core.api.Assertions.assertThat;

import com.organizer.adapter.persistence.AbstractIntegrationTest;
import com.organizer.coreconfig.id.UserId;
import com.organizer.domain.user.Email;
import com.organizer.domain.user.HashedPassword;
import com.organizer.domain.user.User;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class UserRepositoryAdapterTest extends AbstractIntegrationTest {

  private final Clock fixedClock =
      Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC);

  @Autowired UserRepositoryAdapter adapter;

  @Test
  void savesAndFindsByEmailAndId() {
    UserId userId = new UserId(UUID.randomUUID());
    Email userEmail = new Email("ada@computers.net");
    HashedPassword userPassword = new HashedPassword("h4sh3d");
    String displayName = "Ada";

    User user = User.register(userId, userEmail, userPassword, displayName, fixedClock);

    User saved = adapter.save(user);

    assertThat(adapter.findByEmail(userEmail)).contains(saved);
    assertThat(adapter.findById(userId)).contains(saved);
  }

  @Test
  void existsByEmailReflectsSaveState() {
    UserId userId = new UserId(UUID.randomUUID());
    Email email = new Email("starlord@guardians.gxy");
    HashedPassword userPassword = new HashedPassword("h4sh3d");
    String displayName = "Ada";

    assertThat(adapter.existsByEmail(email)).isFalse();

    adapter.save(User.register(userId, email, userPassword, displayName, fixedClock));

    assertThat(adapter.existsByEmail(email)).isTrue();
  }

  @Test
  void findAllByIdsReturnsOnlyExistingUsers() {
    User bex =
        User.register(
            new UserId(UUID.randomUUID()),
            new Email("bex@witch.cov"),
            new HashedPassword("anything"),
            "Bex",
            fixedClock);
    User bog =
        User.register(
            new UserId(UUID.randomUUID()),
            new Email("bog@deep.dark"),
            new HashedPassword("evil"),
            "Bog",
            fixedClock);

    adapter.save(bex);
    adapter.save(bog);

    List<User> users =
        adapter.findAllByIds(List.of(bex.id(), bog.id(), new UserId(UUID.randomUUID())));

    assertThat(users).containsExactlyInAnyOrder(bex, bog);
  }

  @Test
  void findAllByIdsOfEmptyIsEmpty() {
    List<User> users = adapter.findAllByIds(List.of());

    assertThat(users).isEmpty();
  }
}
