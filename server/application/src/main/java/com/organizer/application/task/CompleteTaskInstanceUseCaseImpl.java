package com.organizer.application.task;

import com.organizer.application.port.out.EventPublisherPort;
import com.organizer.application.port.out.TaskInstanceRepository;
import com.organizer.application.workspace.WorkspaceAuthorizationService;
import com.organizer.coreconfig.error.NotFoundException;
import com.organizer.coreconfig.id.TaskInstanceId;
import com.organizer.coreconfig.id.UserId;
import com.organizer.coreconfig.id.WorkspaceId;
import com.organizer.domain.event.ChangeType;
import com.organizer.domain.event.TaskInstanceChangedEvent;
import com.organizer.domain.task.TaskInstance;
import java.time.Clock;
import org.springframework.stereotype.Service;

@Service
public class CompleteTaskInstanceUseCaseImpl implements CompleteTaskInstanceUseCase {

  private final WorkspaceAuthorizationService workspaceAuthorizationService;
  private final EventPublisherPort eventPublisher;
  private final TaskInstanceRepository taskInstanceRepository;
  private final Clock clock;

  public CompleteTaskInstanceUseCaseImpl(
      WorkspaceAuthorizationService workspaceAuthorizationService,
      EventPublisherPort eventPublisher,
      TaskInstanceRepository taskInstanceRepository,
      Clock clock) {
    this.workspaceAuthorizationService = workspaceAuthorizationService;
    this.eventPublisher = eventPublisher;
    this.taskInstanceRepository = taskInstanceRepository;
    this.clock = clock;
  }

  @Override
  public TaskInstance execute(UserId actingUserId, WorkspaceId workspaceId, TaskInstanceId id) {
    workspaceAuthorizationService.requireMember(actingUserId, workspaceId);

    TaskInstance existing =
        taskInstanceRepository
            .findByIdAndWorkspace(id, workspaceId)
            .orElseThrow(() -> new NotFoundException("Task instance not found"));

    TaskInstance completed = existing.complete(actingUserId, clock);

    TaskInstance saved = taskInstanceRepository.save(completed);
    eventPublisher.publish(TaskInstanceChangedEvent.of(ChangeType.UPDATED, saved));

    return saved;
  }
}
