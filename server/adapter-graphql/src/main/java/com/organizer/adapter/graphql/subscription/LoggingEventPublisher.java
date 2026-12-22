package com.organizer.adapter.graphql.subscription;

import com.organizer.application.port.out.EventPublisherPort;
import com.organizer.domain.event.TaskInstanceChangedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class LoggingEventPublisher implements EventPublisherPort {

  private static final Logger log = LoggerFactory.getLogger(LoggingEventPublisher.class);

  @Override
  public void publish(TaskInstanceChangedEvent event) {
    log.debug(
        "TaskInstance {} {}  in workspace {}",
        event.instance().id().id(),
        event.changeType(),
        event.workspaceId().id());
  }
}
