package com.organizer.application.port.out;

import com.organizer.coreconfig.id.UserId;
import com.organizer.domain.user.Email;
import com.organizer.domain.user.User;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface UserRepository {
  User save(User user);

  Optional<User> findByEmail(Email email);

  Optional<User> findById(UserId id);

  List<User> findAllByIds(Collection<UserId> ids);

  boolean existsByEmail(Email email);
}
