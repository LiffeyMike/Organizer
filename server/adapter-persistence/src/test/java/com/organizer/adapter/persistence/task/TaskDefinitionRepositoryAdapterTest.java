package com.organizer.adapter.persistence.task;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.organizer.adapter.persistence.AbstractIntegrationTest;
import com.organizer.adapter.persistence.user.UserRepositoryAdapter;
import com.organizer.adapter.persistence.workspace.WorkspaceRepositoryAdapter;
import com.organizer.coreconfig.id.TaskDefinitionId;
import com.organizer.coreconfig.id.UserId;
import com.organizer.coreconfig.id.WorkspaceId;
import com.organizer.coreconfig.page.Page;
import com.organizer.coreconfig.page.PageQuery;
import com.organizer.domain.task.Priority;
import com.organizer.domain.task.RecurrenceRule;
import com.organizer.domain.task.TaskDefinition;
import com.organizer.domain.task.TaskDefinitionType;
import com.organizer.domain.user.Email;
import com.organizer.domain.user.HashedPassword;
import com.organizer.domain.user.User;
import com.organizer.domain.workspace.Workspace;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

public class TaskDefinitionRepositoryAdapterTest extends AbstractIntegrationTest {

  @Autowired JpaTaskDefinitionRepository jpaRepository;
  @Autowired UserRepositoryAdapter userAdapter;
  @Autowired WorkspaceRepositoryAdapter workspaceAdapter;
  @Autowired TaskDefinitionRepositoryAdapter taskDefinitionAdapter;

  private final Clock fixedClock =
      Clock.fixed(Instant.parse("2026-01-03T00:00:00Z"), ZoneOffset.UTC);
  private final Clock laterFixedClock =
      Clock.fixed(Instant.parse("2026-01-03T15:00:00Z"), ZoneOffset.UTC);

  private final UserId JASON_USER_ID = new UserId(UUID.randomUUID());
  private final UserId LUCIA_USER_ID = new UserId(UUID.randomUUID());

  private Workspace FAMILY_WORKSPACE;
  private Workspace CRIME_WORKSPACE;

  @BeforeEach
  void setup() {
    User jason =
        User.register(
            JASON_USER_ID,
            new Email("jason@vice.city"),
            new HashedPassword("irrelevant"),
            "Jason",
            fixedClock);
    User lucia =
        User.register(
            LUCIA_USER_ID,
            new Email("lucia@vice.city"),
            new HashedPassword("irrelevant"),
            "Lucia",
            fixedClock);

    userAdapter.save(jason);
    userAdapter.save(lucia);

    Workspace family =
        Workspace.shared(
            new WorkspaceId(UUID.randomUUID()), JASON_USER_ID, "Family Workspace", fixedClock);

    Workspace crime =
        Workspace.shared(
            new WorkspaceId(UUID.randomUUID()), JASON_USER_ID, "Crime Planning", fixedClock);

    this.FAMILY_WORKSPACE = workspaceAdapter.save(family);
    this.CRIME_WORKSPACE = workspaceAdapter.save(crime);
  }

  @Test
  void saveAndFindByIdAndWorkspaceRoundTrips() {
    TaskDefinition fixStairs =
        TaskDefinition.createOneOff(
            new TaskDefinitionId(UUID.randomUUID()),
            FAMILY_WORKSPACE.id(),
            "Fix stairs",
            "Replace broken steps",
            5,
            Priority.MEDIUM,
            JASON_USER_ID,
            fixedClock);

    taskDefinitionAdapter.save(fixStairs);

    TaskDefinition saved =
        taskDefinitionAdapter
            .findByIdAndWorkspace(fixStairs.id(), fixStairs.workspaceId())
            .orElseThrow();

    assertThat(saved).isEqualTo(fixStairs);
  }

  @Test
  void findByIdAndWorkspaceIsEmptyForTheWrongWorkspace() {
    TaskDefinition paintWall =
        TaskDefinition.createOneOff(
            new TaskDefinitionId(UUID.randomUUID()),
            FAMILY_WORKSPACE.id(),
            "Paint wall",
            null,
            5,
            Priority.MEDIUM,
            JASON_USER_ID,
            fixedClock);

    taskDefinitionAdapter.save(paintWall);

    assertThat(taskDefinitionAdapter.findByIdAndWorkspace(paintWall.id(), CRIME_WORKSPACE.id()))
        .isEmpty();
  }

  @Test
  void findWorkspaceIdOfReturnsOwnerAndEmptyForUnknownId() {
    TaskDefinition collectClothes =
        TaskDefinition.createOneOff(
            new TaskDefinitionId(UUID.randomUUID()),
            FAMILY_WORKSPACE.id(),
            "Collect Lucia's clothes",
            "",
            2,
            Priority.MEDIUM,
            JASON_USER_ID,
            fixedClock);

    taskDefinitionAdapter.save(collectClothes);

    assertThat(taskDefinitionAdapter.findWorkspaceIdOf(collectClothes.id()))
        .contains(FAMILY_WORKSPACE.id());

    assertThat(taskDefinitionAdapter.findWorkspaceIdOf(new TaskDefinitionId(UUID.randomUUID())))
        .isEmpty();
  }

  @Test
  void saveOfAnExistingIdUpdatesInPlace() {
    TaskDefinition rearrangeLivingRoom =
        TaskDefinition.createOneOff(
            new TaskDefinitionId(UUID.randomUUID()),
            FAMILY_WORKSPACE.id(),
            "Rearrange Living Room",
            "Maybe move the coffee table",
            5,
            Priority.LOW,
            JASON_USER_ID,
            fixedClock);

    taskDefinitionAdapter.save(rearrangeLivingRoom);

    TaskDefinition updatedTask = rearrangeLivingRoom.archive(laterFixedClock);
    taskDefinitionAdapter.save(updatedTask);

    TaskDefinition mostRecentSave =
        taskDefinitionAdapter
            .findByIdAndWorkspace(updatedTask.id(), FAMILY_WORKSPACE.id())
            .orElseThrow();

    assertThat(mostRecentSave).isEqualTo(updatedTask);
  }

  @Test
  void pageByWorkspaceIsOldestFirstAndPagesForward() {
    TaskDefinition taskA =
        TaskDefinition.createOneOff(
            new TaskDefinitionId(UUID.randomUUID()),
            CRIME_WORKSPACE.id(),
            "A",
            null,
            null,
            null,
            JASON_USER_ID,
            fixedClock);

    TaskDefinition taskB =
        TaskDefinition.createOneOff(
            new TaskDefinitionId(UUID.randomUUID()),
            CRIME_WORKSPACE.id(),
            "B",
            null,
            null,
            null,
            JASON_USER_ID,
            Clock.offset(fixedClock, Duration.ofSeconds(1)));

    TaskDefinition taskC =
        TaskDefinition.createOneOff(
            new TaskDefinitionId(UUID.randomUUID()),
            CRIME_WORKSPACE.id(),
            "C",
            null,
            null,
            null,
            JASON_USER_ID,
            Clock.offset(fixedClock, Duration.ofSeconds(2)));

    TaskDefinition taskD =
        TaskDefinition.createOneOff(
            new TaskDefinitionId(UUID.randomUUID()),
            CRIME_WORKSPACE.id(),
            "D",
            null,
            null,
            null,
            JASON_USER_ID,
            Clock.offset(fixedClock, Duration.ofSeconds(3)));

    TaskDefinition taskE =
        TaskDefinition.createOneOff(
            new TaskDefinitionId(UUID.randomUUID()),
            CRIME_WORKSPACE.id(),
            "E",
            null,
            null,
            null,
            JASON_USER_ID,
            Clock.offset(fixedClock, Duration.ofSeconds(4)));

    taskDefinitionAdapter.save(taskA);
    taskDefinitionAdapter.save(taskB);
    taskDefinitionAdapter.save(taskC);
    taskDefinitionAdapter.save(taskD);
    taskDefinitionAdapter.save(taskE);

    Page<TaskDefinition> page =
        taskDefinitionAdapter.findPageByWorkspace(
            CRIME_WORKSPACE.id(), PageQuery.firstPage(2), false);

    assertThat(page.items()).containsExactly(taskA, taskB);
    assertThat(page.hasNextPage()).isTrue();
    assertThat(page.hasPreviousPage()).isFalse();

    Page<TaskDefinition> secondPage =
        taskDefinitionAdapter.findPageByWorkspace(
            CRIME_WORKSPACE.id(),
            new PageQuery(2, taskB.createdAt(), taskB.id().id(), false),
            false);

    assertThat(secondPage.items()).containsExactly(taskC, taskD);
    assertThat(secondPage.hasNextPage()).isTrue();
    assertThat(secondPage.hasPreviousPage()).isTrue();

    Page<TaskDefinition> lastPage =
        taskDefinitionAdapter.findPageByWorkspace(
            CRIME_WORKSPACE.id(),
            new PageQuery(2, taskD.createdAt(), taskD.id().id(), false),
            false);

    assertThat(lastPage.items()).containsExactly(taskE);
    assertThat(lastPage.hasNextPage()).isFalse();
    assertThat(lastPage.hasPreviousPage()).isTrue();
  }

  @Test
  void pageByWorkspacePagesBackwardInCreatedOrder() {
    TaskDefinition taskA =
        TaskDefinition.createOneOff(
            new TaskDefinitionId(UUID.randomUUID()),
            CRIME_WORKSPACE.id(),
            "A",
            null,
            null,
            null,
            LUCIA_USER_ID,
            fixedClock);

    TaskDefinition taskB =
        TaskDefinition.createOneOff(
            new TaskDefinitionId(UUID.randomUUID()),
            CRIME_WORKSPACE.id(),
            "B",
            null,
            null,
            null,
            LUCIA_USER_ID,
            Clock.offset(fixedClock, Duration.ofSeconds(1)));

    TaskDefinition taskC =
        TaskDefinition.createOneOff(
            new TaskDefinitionId(UUID.randomUUID()),
            CRIME_WORKSPACE.id(),
            "C",
            null,
            null,
            null,
            LUCIA_USER_ID,
            Clock.offset(fixedClock, Duration.ofSeconds(2)));

    TaskDefinition taskD =
        TaskDefinition.createOneOff(
            new TaskDefinitionId(UUID.randomUUID()),
            CRIME_WORKSPACE.id(),
            "D",
            null,
            null,
            null,
            LUCIA_USER_ID,
            Clock.offset(fixedClock, Duration.ofSeconds(3)));

    TaskDefinition taskE =
        TaskDefinition.createOneOff(
            new TaskDefinitionId(UUID.randomUUID()),
            CRIME_WORKSPACE.id(),
            "E",
            null,
            null,
            null,
            LUCIA_USER_ID,
            Clock.offset(fixedClock, Duration.ofSeconds(4)));

    taskDefinitionAdapter.save(taskA);
    taskDefinitionAdapter.save(taskB);
    taskDefinitionAdapter.save(taskC);
    taskDefinitionAdapter.save(taskD);
    taskDefinitionAdapter.save(taskE);

    Page<TaskDefinition> page =
        taskDefinitionAdapter.findPageByWorkspace(
            CRIME_WORKSPACE.id(), new PageQuery(2, null, null, true), false);

    assertThat(page.items()).containsExactly(taskD, taskE);
    assertThat(page.hasNextPage()).isFalse();
    assertThat(page.hasPreviousPage()).isTrue();

    Page<TaskDefinition> secondPage =
        taskDefinitionAdapter.findPageByWorkspace(
            CRIME_WORKSPACE.id(),
            new PageQuery(2, taskD.createdAt(), taskD.id().id(), true),
            false);

    assertThat(secondPage.items()).containsExactly(taskB, taskC);
    assertThat(secondPage.hasNextPage()).isTrue();
    assertThat(secondPage.hasPreviousPage()).isTrue();

    Page<TaskDefinition> lastPage =
        taskDefinitionAdapter.findPageByWorkspace(
            CRIME_WORKSPACE.id(),
            new PageQuery(2, taskB.createdAt(), taskB.id().id(), true),
            false);

    assertThat(lastPage.items()).containsExactly(taskA);
    assertThat(lastPage.hasNextPage()).isTrue();
    assertThat(lastPage.hasPreviousPage()).isFalse();
  }

  @Test
  void pageByWorkspaceExcludesSubtasks() {
    TaskDefinition taskA =
        TaskDefinition.createOneOff(
            new TaskDefinitionId(UUID.randomUUID()),
            CRIME_WORKSPACE.id(),
            "A",
            null,
            null,
            null,
            LUCIA_USER_ID,
            fixedClock);

    TaskDefinition taskB =
        TaskDefinition.createOneOff(
            new TaskDefinitionId(UUID.randomUUID()),
            CRIME_WORKSPACE.id(),
            "B",
            null,
            null,
            null,
            LUCIA_USER_ID,
            Clock.offset(fixedClock, Duration.ofSeconds(1)));

    TaskDefinition taskC =
        taskA.createSubtask(
            new TaskDefinitionId(UUID.randomUUID()),
            "C",
            null,
            null,
            null,
            LUCIA_USER_ID,
            Clock.offset(fixedClock, Duration.ofSeconds(2)));

    taskDefinitionAdapter.save(taskA);
    taskDefinitionAdapter.save(taskB);
    taskDefinitionAdapter.save(taskC);

    Page<TaskDefinition> page =
        taskDefinitionAdapter.findPageByWorkspace(
            CRIME_WORKSPACE.id(), PageQuery.firstPage(10), false);

    assertThat(page.items()).containsExactly(taskA, taskB);
  }

  @Test
  void pageByWorkspaceExcludesArchivedUnlessAsked() {
    TaskDefinition taskA =
        TaskDefinition.createOneOff(
            new TaskDefinitionId(UUID.randomUUID()),
            CRIME_WORKSPACE.id(),
            "A",
            null,
            null,
            null,
            JASON_USER_ID,
            fixedClock);

    TaskDefinition taskB =
        TaskDefinition.createOneOff(
            new TaskDefinitionId(UUID.randomUUID()),
            CRIME_WORKSPACE.id(),
            "B",
            null,
            null,
            null,
            JASON_USER_ID,
            Clock.offset(fixedClock, Duration.ofSeconds(1)));

    TaskDefinition taskC =
        TaskDefinition.createOneOff(
                new TaskDefinitionId(UUID.randomUUID()),
                CRIME_WORKSPACE.id(),
                "C",
                null,
                null,
                null,
                JASON_USER_ID,
                Clock.offset(fixedClock, Duration.ofSeconds(2)))
            .archive(laterFixedClock);

    taskDefinitionAdapter.save(taskA);
    taskDefinitionAdapter.save(taskB);
    taskDefinitionAdapter.save(taskC);

    Page<TaskDefinition> withoutArchived =
        taskDefinitionAdapter.findPageByWorkspace(
            CRIME_WORKSPACE.id(), PageQuery.firstPage(10), false);

    assertThat(withoutArchived.items()).containsExactly(taskA, taskB);

    Page<TaskDefinition> withArchived =
        taskDefinitionAdapter.findPageByWorkspace(
            CRIME_WORKSPACE.id(), PageQuery.firstPage(10), true);

    assertThat(withArchived.items()).containsExactly(taskA, taskB, taskC);
    assertThat(withArchived.items().get(2).archivedAt()).isNotNull();
  }

  @Test
  void pageByWorkspaceNeverReturnsAnotherWorkspacesRows() {
    TaskDefinition familyTask =
        TaskDefinition.createOneOff(
            new TaskDefinitionId(UUID.randomUUID()),
            FAMILY_WORKSPACE.id(),
            "A",
            null,
            null,
            null,
            JASON_USER_ID,
            fixedClock);

    TaskDefinition crimeTask =
        TaskDefinition.createOneOff(
            new TaskDefinitionId(UUID.randomUUID()),
            CRIME_WORKSPACE.id(),
            "B",
            null,
            null,
            null,
            JASON_USER_ID,
            Clock.offset(fixedClock, Duration.ofSeconds(1)));

    taskDefinitionAdapter.save(familyTask);
    taskDefinitionAdapter.save(crimeTask);

    Page<TaskDefinition> familyPage =
        taskDefinitionAdapter.findPageByWorkspace(
            FAMILY_WORKSPACE.id(), PageQuery.firstPage(10), false);

    assertThat(familyPage.items()).containsExactly(familyTask);

    Page<TaskDefinition> crimePage =
        taskDefinitionAdapter.findPageByWorkspace(
            CRIME_WORKSPACE.id(), PageQuery.firstPage(10), false);

    assertThat(crimePage.items()).containsExactly(crimeTask);
  }

  @Test
  void subDefinitionPageListsOnlyThatParentsChildren() {
    TaskDefinition taskA =
        TaskDefinition.createOneOff(
            new TaskDefinitionId(UUID.randomUUID()),
            CRIME_WORKSPACE.id(),
            "A",
            null,
            null,
            null,
            JASON_USER_ID,
            fixedClock);

    TaskDefinition taskB =
        TaskDefinition.createOneOff(
            new TaskDefinitionId(UUID.randomUUID()),
            CRIME_WORKSPACE.id(),
            "B",
            null,
            null,
            null,
            JASON_USER_ID,
            Clock.offset(fixedClock, Duration.ofSeconds(1)));

    TaskDefinition taskASubtask =
        taskA.createSubtask(
            new TaskDefinitionId(UUID.randomUUID()),
            "A subtask",
            null,
            null,
            null,
            JASON_USER_ID,
            fixedClock);

    TaskDefinition taskASubtaskArchived =
        taskA
            .createSubtask(
                new TaskDefinitionId(UUID.randomUUID()),
                "A subtask archived",
                null,
                null,
                null,
                JASON_USER_ID,
                Clock.offset(fixedClock, Duration.ofSeconds(3)))
            .archive(laterFixedClock);

    TaskDefinition taskBSubtask =
        taskB.createSubtask(
            new TaskDefinitionId(UUID.randomUUID()),
            "B subtask",
            null,
            null,
            null,
            JASON_USER_ID,
            fixedClock);

    taskDefinitionAdapter.save(taskA);
    taskDefinitionAdapter.save(taskB);
    taskDefinitionAdapter.save(taskASubtask);
    taskDefinitionAdapter.save(taskASubtaskArchived);
    taskDefinitionAdapter.save(taskBSubtask);

    Page<TaskDefinition> page =
        taskDefinitionAdapter.findPageOfSubDefinitions(
            taskA.id(), CRIME_WORKSPACE.id(), PageQuery.firstPage(10), false);

    assertThat(page.items()).containsExactly(taskASubtask);

    Page<TaskDefinition> pageWithArchived =
        taskDefinitionAdapter.findPageOfSubDefinitions(
            taskA.id(), CRIME_WORKSPACE.id(), PageQuery.firstPage(10), true);

    assertThat(pageWithArchived.items()).containsExactly(taskASubtask, taskASubtaskArchived);
  }

  @Test
  void findActiveSubDefinitionsSkipsArchivedChildren() {
    TaskDefinition taskA =
        TaskDefinition.createOneOff(
            new TaskDefinitionId(UUID.randomUUID()),
            CRIME_WORKSPACE.id(),
            "A",
            null,
            null,
            null,
            JASON_USER_ID,
            fixedClock);

    TaskDefinition taskB =
        TaskDefinition.createOneOff(
            new TaskDefinitionId(UUID.randomUUID()),
            CRIME_WORKSPACE.id(),
            "B",
            null,
            null,
            null,
            JASON_USER_ID,
            Clock.offset(fixedClock, Duration.ofSeconds(1)));

    TaskDefinition taskASubtask =
        taskA.createSubtask(
            new TaskDefinitionId(UUID.randomUUID()),
            "A subtask",
            null,
            null,
            null,
            JASON_USER_ID,
            fixedClock);

    TaskDefinition taskASubtaskArchived =
        taskA
            .createSubtask(
                new TaskDefinitionId(UUID.randomUUID()),
                "A subtask archived",
                null,
                null,
                null,
                JASON_USER_ID,
                Clock.offset(fixedClock, Duration.ofSeconds(3)))
            .archive(laterFixedClock);

    TaskDefinition taskBSubtask =
        taskB.createSubtask(
            new TaskDefinitionId(UUID.randomUUID()),
            "B subtask",
            null,
            null,
            null,
            JASON_USER_ID,
            fixedClock);

    taskB = taskB.archive(laterFixedClock);

    taskDefinitionAdapter.save(taskA);
    taskDefinitionAdapter.save(taskB);
    taskDefinitionAdapter.save(taskASubtask);
    taskDefinitionAdapter.save(taskASubtaskArchived);
    taskDefinitionAdapter.save(taskBSubtask);

    List<TaskDefinition> subDefinitions =
        taskDefinitionAdapter.findActiveSubDefinitions(taskA.id(), CRIME_WORKSPACE.id());

    assertThat(subDefinitions).containsExactly(taskASubtask);

    List<TaskDefinition> subDefinitionsOfArchived =
        taskDefinitionAdapter.findActiveSubDefinitions(taskB.id(), CRIME_WORKSPACE.id());

    assertThat(subDefinitionsOfArchived).containsExactly(taskBSubtask);
  }

  @Test
  void findAllByIdsAndWorkspaceDropsIdsFromOtherWorkspaces() {
    TaskDefinition taskA =
        TaskDefinition.createOneOff(
            new TaskDefinitionId(UUID.randomUUID()),
            CRIME_WORKSPACE.id(),
            "A",
            null,
            null,
            null,
            JASON_USER_ID,
            fixedClock);

    TaskDefinition taskB =
        TaskDefinition.createOneOff(
            new TaskDefinitionId(UUID.randomUUID()),
            CRIME_WORKSPACE.id(),
            "B",
            null,
            null,
            null,
            JASON_USER_ID,
            Clock.offset(fixedClock, Duration.ofSeconds(1)));

    TaskDefinition taskC =
        TaskDefinition.createOneOff(
            new TaskDefinitionId(UUID.randomUUID()),
            CRIME_WORKSPACE.id(),
            "C",
            null,
            null,
            null,
            JASON_USER_ID,
            Clock.offset(fixedClock, Duration.ofSeconds(2)));

    TaskDefinition taskD =
        TaskDefinition.createOneOff(
            new TaskDefinitionId(UUID.randomUUID()),
            FAMILY_WORKSPACE.id(),
            "D",
            null,
            null,
            null,
            JASON_USER_ID,
            Clock.offset(fixedClock, Duration.ofSeconds(3)));

    taskDefinitionAdapter.save(taskA);
    taskDefinitionAdapter.save(taskB);
    taskDefinitionAdapter.save(taskC);
    taskDefinitionAdapter.save(taskD);

    List<TaskDefinition> items =
        taskDefinitionAdapter.findAllByIdsAndWorkspace(
            List.of(taskA.id(), taskB.id(), taskC.id(), taskD.id()), CRIME_WORKSPACE.id());

    assertThat(items).containsExactly(taskA, taskB, taskC);

    List<TaskDefinition> emptyItems =
        taskDefinitionAdapter.findAllByIdsAndWorkspace(List.of(), CRIME_WORKSPACE.id());
    assertThat(emptyItems).isEmpty();
  }

  @Test
  void databaseRejectsCrossWorkspaceParent() {
    TaskDefinition parent =
        TaskDefinition.createOneOff(
            new TaskDefinitionId(UUID.randomUUID()),
            CRIME_WORKSPACE.id(),
            "A",
            null,
            null,
            null,
            JASON_USER_ID,
            fixedClock);

    TaskDefinition illegalChild =
        new TaskDefinition(
            new TaskDefinitionId(UUID.randomUUID()),
            FAMILY_WORKSPACE.id(),
            "Illegal subtask of parent in the wrong workspace",
            null,
            null,
            Priority.LOW,
            TaskDefinitionType.ONE_OFF,
            null,
            parent.id(),
            JASON_USER_ID,
            fixedClock.instant(),
            fixedClock.instant(),
            null);

    taskDefinitionAdapter.save(parent);
    taskDefinitionAdapter.save(illegalChild);

    assertThatThrownBy(() -> jpaRepository.flush())
        .isInstanceOf(DataIntegrityViolationException.class)
        .hasMessageContaining("fk_task_definitions_parent_same_workspace_and_type");
  }

  @Test
  void databaseRejectsRecurringWithoutRule() {
    TaskDefinition illegalTask =
        new TaskDefinition(
            new TaskDefinitionId(UUID.randomUUID()),
            FAMILY_WORKSPACE.id(),
            "Illegal recurring task without Recurrence Rule",
            null,
            null,
            Priority.LOW,
            TaskDefinitionType.RECURRING,
            null,
            null,
            JASON_USER_ID,
            fixedClock.instant(),
            fixedClock.instant(),
            null);

    taskDefinitionAdapter.save(illegalTask);

    assertThatThrownBy(() -> jpaRepository.flush())
        .isInstanceOf(DataIntegrityViolationException.class)
        .hasMessageContaining("ck_task_definitions_rule_iff_top_level_recurring");
  }

  @Test
  void databaseAcceptsARecurringSubtaskWithoutARule() {
    TaskDefinition recurringParent =
        TaskDefinition.createRecurring(
            new TaskDefinitionId(UUID.randomUUID()),
            CRIME_WORKSPACE.id(),
            "Rob the local stores",
            null,
            null,
            null,
            new RecurrenceRule("FREQ=WEEKLY", LocalDate.parse("2026-02-01")),
            LUCIA_USER_ID,
            fixedClock);

    TaskDefinition recurringSubtask =
        recurringParent.createSubtask(
            new TaskDefinitionId(UUID.randomUUID()),
            "Rob the waffle house",
            null,
            null,
            null,
            LUCIA_USER_ID,
            fixedClock);

    assertThat(recurringParent.recurrenceRule()).isNotNull();
    assertThat(recurringSubtask.recurrenceRule()).isNull();

    taskDefinitionAdapter.save(recurringParent);
    TaskDefinition savedSubtask = taskDefinitionAdapter.save(recurringSubtask);

    jpaRepository.flush();

    assertThat(savedSubtask).isEqualTo(recurringSubtask);
  }

  @Test
  void databaseRejectsARuleOnARecurringSubtask() {
    TaskDefinition recurringParent =
        TaskDefinition.createRecurring(
            new TaskDefinitionId(UUID.randomUUID()),
            CRIME_WORKSPACE.id(),
            "Rob the local stores",
            null,
            null,
            null,
            new RecurrenceRule("FREQ=WEEKLY", LocalDate.parse("2026-02-01")),
            LUCIA_USER_ID,
            fixedClock);

    TaskDefinition illegalRecurringSubtask =
        new TaskDefinition(
            new TaskDefinitionId(UUID.randomUUID()),
            CRIME_WORKSPACE.id(),
            "Subtask with its own Recurrence Rule",
            null,
            null,
            Priority.LOW,
            TaskDefinitionType.RECURRING,
            new RecurrenceRule("FREQ=WEEKLY", LocalDate.parse("2026-02-01")),
            recurringParent.id(),
            JASON_USER_ID,
            fixedClock.instant(),
            fixedClock.instant(),
            null);

    assertThat(recurringParent.recurrenceRule()).isNotNull();
    assertThat(illegalRecurringSubtask.recurrenceRule()).isNotNull();

    taskDefinitionAdapter.save(recurringParent);
    taskDefinitionAdapter.save(illegalRecurringSubtask);

    assertThatThrownBy(() -> jpaRepository.flush())
        .isInstanceOf(DataIntegrityViolationException.class)
        .hasMessageContaining("ck_task_definitions_rule_iff_top_level_recurring");
  }

  @Test
  void databaseRejectsASubtaskOfADifferentType() {
    TaskDefinition recurringParent =
        TaskDefinition.createRecurring(
            new TaskDefinitionId(UUID.randomUUID()),
            CRIME_WORKSPACE.id(),
            "Rob the local stores",
            null,
            null,
            null,
            new RecurrenceRule("FREQ=WEEKLY", LocalDate.parse("2026-02-01")),
            LUCIA_USER_ID,
            fixedClock);

    TaskDefinition illegalSubtaskWithDifferentType =
        new TaskDefinition(
            new TaskDefinitionId(UUID.randomUUID()),
            CRIME_WORKSPACE.id(),
            "Subtask with a different type to its parent",
            null,
            null,
            Priority.LOW,
            TaskDefinitionType.ONE_OFF,
            null,
            recurringParent.id(),
            JASON_USER_ID,
            fixedClock.instant(),
            fixedClock.instant(),
            null);

    taskDefinitionAdapter.save(recurringParent);
    taskDefinitionAdapter.save(illegalSubtaskWithDifferentType);

    assertThatThrownBy(() -> jpaRepository.flush())
        .isInstanceOf(DataIntegrityViolationException.class)
        .hasMessageContaining("fk_task_definitions_parent_same_workspace_and_type");
  }

  @Test
  void deletingAParentCascadesToSubtasks() {
    TaskDefinition parent =
        TaskDefinition.createOneOff(
            new TaskDefinitionId(UUID.randomUUID()),
            CRIME_WORKSPACE.id(),
            "A",
            null,
            null,
            null,
            JASON_USER_ID,
            fixedClock);

    TaskDefinition subtask =
        parent.createSubtask(
            new TaskDefinitionId(UUID.randomUUID()),
            "Subtask",
            null,
            null,
            null,
            JASON_USER_ID,
            fixedClock);

    taskDefinitionAdapter.save(parent);
    taskDefinitionAdapter.save(subtask);
    jpaRepository.flush();

    jpaRepository.deleteById(parent.id().id());
    jpaRepository.flush();

    assertThat(taskDefinitionAdapter.findByIdAndWorkspace(parent.id(), CRIME_WORKSPACE.id()))
        .isEmpty();
    assertThat(taskDefinitionAdapter.findByIdAndWorkspace(subtask.id(), CRIME_WORKSPACE.id()))
        .isEmpty();
  }
}
