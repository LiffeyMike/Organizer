package com.organizer.application.user;

import com.organizer.application.port.out.UserRepository;
import com.organizer.coreconfig.id.UserId;
import com.organizer.domain.user.User;
import java.util.Collection;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class ListUsersByIdsUseCaseImpl implements ListUsersByIdsUseCase {

  private final UserRepository userRepository;

  public ListUsersByIdsUseCaseImpl(UserRepository userRepository) {
    this.userRepository = userRepository;
  }

  @Override
  public List<User> execute(Collection<UserId> ids) {
    return userRepository.findAllByIds(ids);
  }
}
