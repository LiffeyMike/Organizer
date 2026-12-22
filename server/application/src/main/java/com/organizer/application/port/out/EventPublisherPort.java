package com.organizer.application.port.out;

import com.organizer.domain.event.TaskInstanceChangedEvent;

public interface EventPublisherPort {
  void publish(TaskInstanceChangedEvent event);
}
