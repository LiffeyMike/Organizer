package com.organizer.application.task;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.organizer.application.port.out.TaskInstanceRepository;
import com.organizer.coreconfig.id.WorkspaceId;
import com.organizer.coreconfig.page.Page;
import com.organizer.coreconfig.page.PageQuery;
import com.organizer.domain.task.TaskInstance;
import com.organizer.domain.task.TaskStatus;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ListTaskInstancesUseCaseImplTest {

  @Mock TaskInstanceRepository taskInstanceRepository;

  private ListTaskInstancesUseCaseImpl useCase;

  @BeforeEach
  void setup() {
    useCase = new ListTaskInstancesUseCaseImpl(taskInstanceRepository);
  }

  @Test
  void delegatesToTheRepositoryAndReturnsItsPage() {
    WorkspaceId workspaceId = new WorkspaceId(UUID.randomUUID());
    PageQuery pageQuery = PageQuery.firstPage(20);
    Page<TaskInstance> page = new Page<>(List.of(), true, false);
    TaskInstanceFilter filter = new TaskInstanceFilter(TaskStatus.DONE, null, null);
    when(taskInstanceRepository.findPageByWorkspace(workspaceId, pageQuery, filter))
        .thenReturn(page);

    Page<TaskInstance> result = useCase.execute(workspaceId, pageQuery, filter);

    assertThat(result).isSameAs(page);
  }

  @Test
  void nullFilterBecomesNone() {
    WorkspaceId workspaceId = new WorkspaceId(UUID.randomUUID());
    PageQuery pageQuery = PageQuery.firstPage(20);
    Page<TaskInstance> page = new Page<>(List.of(), true, false);
    when(taskInstanceRepository.findPageByWorkspace(
            workspaceId, pageQuery, TaskInstanceFilter.none()))
        .thenReturn(page);

    Page<TaskInstance> result = useCase.execute(workspaceId, pageQuery, null);

    assertThat(result).isSameAs(page);
  }
}
