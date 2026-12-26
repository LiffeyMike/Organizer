package com.organizer.application.user;

import com.organizer.coreconfig.id.UserId;
import com.organizer.domain.user.User;
import java.util.Collection;
import java.util.List;

public interface ListUsersByIdsUseCase {

  List<User> execute(Collection<UserId> ids);
}
