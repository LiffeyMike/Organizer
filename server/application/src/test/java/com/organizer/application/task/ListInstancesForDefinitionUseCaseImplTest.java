package com.organizer.application.task;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.organizer.application.port.out.TaskInstanceRepository;
import com.organizer.coreconfig.id.TaskDefinitionId;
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
class ListInstancesForDefinitionUseCaseImplTest {

  @Mock TaskInstanceRepository taskInstanceRepository;

  private ListInstancesForDefinitionUseCaseImpl useCase;

  @BeforeEach
  void setup() {
    useCase = new ListInstancesForDefinitionUseCaseImpl(taskInstanceRepository);
  }

  @Test
  void delegatesToTheRepositoryAndReturnsItsPage() {
    WorkspaceId workspaceId = new WorkspaceId(UUID.randomUUID());
    PageQuery pageQuery = PageQuery.firstPage(20);
    Page<TaskInstance> page = new Page<>(List.of(), true, false);
    TaskDefinitionId definitionId = new TaskDefinitionId(UUID.randomUUID());

    when(taskInstanceRepository.findPageByDefinition(
            definitionId, workspaceId, pageQuery, TaskStatus.DONE))
        .thenReturn(page);

    Page<TaskInstance> result =
        useCase.execute(definitionId, workspaceId, pageQuery, TaskStatus.DONE);

    assertThat(result).isSameAs(page);
  }
}
