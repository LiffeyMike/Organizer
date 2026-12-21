package com.organizer.adapter.persistence.user;

import com.organizer.application.port.out.UserRepository;
import com.organizer.coreconfig.id.UserId;
import com.organizer.domain.user.Email;
import com.organizer.domain.user.User;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class UserRepositoryAdapter implements UserRepository {

  private final JpaUserRepository jpaRepository;
  private final UserMapper mapper;

  public UserRepositoryAdapter(JpaUserRepository jpaRepository, UserMapper mapper) {
    this.jpaRepository = jpaRepository;
    this.mapper = mapper;
  }

  @Override
  public User save(User user) {
    return mapper.toDomain(jpaRepository.save(mapper.toEntity(user)));
  }

  @Override
  public Optional<User> findByEmail(Email email) {
    return jpaRepository.findByEmail(email.value()).map(mapper::toDomain);
  }

  @Override
  public Optional<User> findById(UserId id) {
    return jpaRepository.findById(id.id()).map(mapper::toDomain);
  }

  @Override
  public boolean existsByEmail(Email email) {
    return jpaRepository.existsByEmail(email.value());
  }

  @Override
  public List<User> findAllByIds(Collection<UserId> ids) {
    if (ids.isEmpty()) {
      return List.of();
    }

    return jpaRepository.findAllById(ids.stream().map(UserId::id).toList()).stream()
        .map(mapper::toDomain)
        .toList();
  }
}
