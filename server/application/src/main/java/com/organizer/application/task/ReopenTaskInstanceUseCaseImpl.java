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
import org.springframework.stereotype.Service;

@Service
public class ReopenTaskInstanceUseCaseImpl implements ReopenTaskInstanceUseCase {

  private final WorkspaceAuthorizationService workspaceAuthorizationService;
  private final TaskInstanceRepository taskInstanceRepository;
  private final EventPublisherPort eventPublisher;

  public ReopenTaskInstanceUseCaseImpl(
      WorkspaceAuthorizationService workspaceAuthorizationService,
      TaskInstanceRepository taskInstanceRepository,
      EventPublisherPort eventPublisher) {
    this.workspaceAuthorizationService = workspaceAuthorizationService;
    this.taskInstanceRepository = taskInstanceRepository;
    this.eventPublisher = eventPublisher;
  }

  @Override
  public TaskInstance execute(UserId actingUserId, WorkspaceId workspaceId, TaskInstanceId id) {
    workspaceAuthorizationService.requireMember(actingUserId, workspaceId);

    TaskInstance existing =
        taskInstanceRepository
            .findByIdAndWorkspace(id, workspaceId)
            .orElseThrow(() -> new NotFoundException("Task instance not found"));

    TaskInstance updated = existing.reopen();

    TaskInstance saved = taskInstanceRepository.save(updated);
    eventPublisher.publish(TaskInstanceChangedEvent.of(ChangeType.UPDATED, saved));

    return saved;
  }
}
