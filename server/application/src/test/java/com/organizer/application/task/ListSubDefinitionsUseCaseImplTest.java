package com.organizer.application.task;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.organizer.application.port.out.TaskDefinitionRepository;
import com.organizer.coreconfig.id.TaskDefinitionId;
import com.organizer.coreconfig.id.WorkspaceId;
import com.organizer.coreconfig.page.Page;
import com.organizer.coreconfig.page.PageQuery;
import com.organizer.domain.task.TaskDefinition;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ListSubDefinitionsUseCaseImplTest {

  @Mock TaskDefinitionRepository taskDefinitionRepository;

  private ListSubDefinitionsUseCaseImpl useCase;

  @BeforeEach
  void setup() {
    useCase = new ListSubDefinitionsUseCaseImpl(taskDefinitionRepository);
  }

  @Test
  void delegatesToTheRepositoryAndReturnsItsPage() {
    WorkspaceId workspaceId = new WorkspaceId(UUID.randomUUID());
    PageQuery pageQuery = PageQuery.firstPage(20);
    TaskDefinitionId parentId = new TaskDefinitionId(UUID.randomUUID());
    Page<TaskDefinition> page = new Page<>(List.of(), true, false);
    when(taskDefinitionRepository.findPageOfSubDefinitions(parentId, workspaceId, pageQuery, true))
        .thenReturn(page);

    Page<TaskDefinition> result = useCase.execute(parentId, workspaceId, pageQuery, true);

    assertThat(result).isSameAs(page);
  }
}
