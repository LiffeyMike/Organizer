package com.organizer.adapter.persistence.task;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.organizer.adapter.persistence.AbstractIntegrationTest;
import com.organizer.adapter.persistence.user.UserRepositoryAdapter;
import com.organizer.adapter.persistence.workspace.WorkspaceRepositoryAdapter;
import com.organizer.application.task.TaskInstanceFilter;
import com.organizer.coreconfig.id.TaskDefinitionId;
import com.organizer.coreconfig.id.TaskInstanceId;
import com.organizer.coreconfig.id.UserId;
import com.organizer.coreconfig.id.WorkspaceId;
import com.organizer.coreconfig.page.Page;
import com.organizer.coreconfig.page.PageQuery;
import com.organizer.domain.task.Priority;
import com.organizer.domain.task.RecurrenceRule;
import com.organizer.domain.task.TaskDefinition;
import com.organizer.domain.task.TaskInstance;
import com.organizer.domain.task.TaskStatus;
import com.organizer.domain.user.Email;
import com.organizer.domain.user.HashedPassword;
import com.organizer.domain.user.User;
import com.organizer.domain.workspace.Workspace;
import jakarta.persistence.EntityManager;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

class TaskInstanceRepositoryAdapterTest extends AbstractIntegrationTest {

  @Autowired JpaTaskInstanceRepository jpaRepository;
  @Autowired TaskInstanceRepositoryAdapter taskInstanceAdapter;
  @Autowired TaskDefinitionRepositoryAdapter taskDefinitionAdapter;
  @Autowired JpaTaskDefinitionRepository jpaTaskDefinitionRepository;
  @Autowired UserRepositoryAdapter userAdapter;
  @Autowired WorkspaceRepositoryAdapter workspaceAdapter;
  @Autowired EntityManager entityManager;

  private final Clock EARLIEST_FIXED_CLOCK =
      Clock.fixed(Instant.parse("2026-01-01T09:00:00Z"), ZoneOffset.UTC);
  private final Clock EARLY_FIXED_CLOCK =
      Clock.fixed(Instant.parse("2026-01-01T12:00:00Z"), ZoneOffset.UTC);
  private final Clock LATER_FIXED_CLOCK =
      Clock.fixed(Instant.parse("2026-01-01T15:00:00Z"), ZoneOffset.UTC);
  private final Clock LATEST_FIXED_CLOCK =
      Clock.fixed(Instant.parse("2026-01-01T18:00:00Z"), ZoneOffset.UTC);

  private final User JASON =
      User.register(
          new UserId(UUID.randomUUID()),
          new Email("jason@vice.city"),
          new HashedPassword("irrelevant"),
          "Jason",
          EARLIEST_FIXED_CLOCK);

  private final Workspace CRIME_WORKSPACE =
      Workspace.personalFor(
          new WorkspaceId(UUID.randomUUID()),
          JASON.id(),
          JASON.displayName(),
          EARLIEST_FIXED_CLOCK);

  private final Workspace FAMILY_WORKSPACE =
      Workspace.shared(
          new WorkspaceId(UUID.randomUUID()), JASON.id(), "Family", EARLIEST_FIXED_CLOCK);

  private final TaskDefinition DELIVER_MERCHANDISE =
      TaskDefinition.createOneOff(
          new TaskDefinitionId(UUID.randomUUID()),
          CRIME_WORKSPACE.id(),
          "Deliver Merchandise",
          "Brian needs me to make a shipment in the plane",
          null,
          Priority.MEDIUM,
          JASON.id(),
          EARLY_FIXED_CLOCK);

  private final TaskDefinition COLLECT_MONEY =
      TaskDefinition.createRecurring(
          new TaskDefinitionId(UUID.randomUUID()),
          CRIME_WORKSPACE.id(),
          "Collect Money",
          "Boobie wants me to drive around the block and collect his dues",
          null,
          Priority.LOW,
          new RecurrenceRule("FREQ=WEEKLY", LocalDate.parse("2026-01-14")),
          JASON.id(),
          EARLY_FIXED_CLOCK);

  private final TaskDefinition COUNT_BILLS =
      COLLECT_MONEY.createSubtask(
          new TaskDefinitionId(UUID.randomUUID()),
          "Count Bills",
          "Make sure the bills are the correct amount",
          null,
          null,
          JASON.id(),
          EARLY_FIXED_CLOCK);

  @BeforeEach
  void setup() {
    userAdapter.save(JASON);
    workspaceAdapter.save(CRIME_WORKSPACE);
    workspaceAdapter.save(FAMILY_WORKSPACE);
    taskDefinitionAdapter.save(DELIVER_MERCHANDISE);
    taskDefinitionAdapter.save(COLLECT_MONEY);
    taskDefinitionAdapter.save(COUNT_BILLS);
  }

  @Test
  void saveAndFindByIdAndWorkspaceRoundTrips() {
    TaskInstance instance =
        TaskInstance.createFor(
            new TaskInstanceId(UUID.randomUUID()), DELIVER_MERCHANDISE, null, LATER_FIXED_CLOCK);

    taskInstanceAdapter.save(instance);

    jpaRepository.flush();
    entityManager.clear();

    TaskInstance saved =
        taskInstanceAdapter
            .findByIdAndWorkspace(instance.id(), instance.workspaceId())
            .orElseThrow();

    assertThat(saved).isEqualTo(instance);
  }

  @Test
  void findByIdIsEmptyForTheWrongWorkspace() {
    TaskInstance instance =
        TaskInstance.createFor(
            new TaskInstanceId(UUID.randomUUID()), DELIVER_MERCHANDISE, null, LATER_FIXED_CLOCK);

    taskInstanceAdapter.save(instance);

    Optional<TaskInstance> search =
        taskInstanceAdapter.findByIdAndWorkspace(instance.id(), FAMILY_WORKSPACE.id());

    assertThat(search).isEmpty();
  }

  @Test
  void findWorkspaceIdOfReturnsOwnerAndEmptyForUnknownId() {
    TaskInstance instance =
        TaskInstance.createFor(
            new TaskInstanceId(UUID.randomUUID()),
            COLLECT_MONEY,
            LocalDate.parse("2026-01-14"),
            LATER_FIXED_CLOCK);

    taskInstanceAdapter.save(instance);

    WorkspaceId workspaceIdOfSaved =
        taskInstanceAdapter.findWorkspaceIdOf(instance.id()).orElseThrow();

    assertThat(workspaceIdOfSaved).isEqualTo(instance.workspaceId());

    Optional<WorkspaceId> expectedEmpty =
        taskInstanceAdapter.findWorkspaceIdOf(new TaskInstanceId(UUID.randomUUID()));

    assertThat(expectedEmpty).isEmpty();
  }

  @Test
  void completeThenSaveUpdatesInPlace() {
    TaskInstance instance =
        TaskInstance.createFor(
            new TaskInstanceId(UUID.randomUUID()),
            COLLECT_MONEY,
            LocalDate.parse("2026-01-14"),
            LATER_FIXED_CLOCK);

    taskInstanceAdapter.save(instance);

    jpaRepository.flush();
    entityManager.clear();

    assertThat(instance.status()).isNotEqualTo(TaskStatus.DONE);
    TaskInstance completedInstance = instance.complete(JASON.id(), LATEST_FIXED_CLOCK);
    taskInstanceAdapter.save(completedInstance);

    TaskInstance saved =
        taskInstanceAdapter
            .findByIdAndWorkspace(instance.id(), instance.workspaceId())
            .orElseThrow();

    assertThat(saved).isEqualTo(completedInstance);
  }

  @Test
  void pageByWorkspacePagesForwardAndBackwards() {
    TaskInstance first =
        TaskInstance.createFor(
            new TaskInstanceId(UUID.randomUUID()),
            COUNT_BILLS,
            LocalDate.parse("2026-02-01"),
            LATER_FIXED_CLOCK);

    TaskInstance second =
        TaskInstance.createFor(
            new TaskInstanceId(UUID.randomUUID()),
            COUNT_BILLS,
            LocalDate.parse("2026-02-08"),
            Clock.offset(LATER_FIXED_CLOCK, Duration.ofSeconds(1)));

    TaskInstance third =
        TaskInstance.createFor(
            new TaskInstanceId(UUID.randomUUID()),
            COUNT_BILLS,
            LocalDate.parse("2026-02-15"),
            Clock.offset(LATER_FIXED_CLOCK, Duration.ofSeconds(2)));

    TaskInstance fourth =
        TaskInstance.createFor(
            new TaskInstanceId(UUID.randomUUID()),
            COUNT_BILLS,
            LocalDate.parse("2026-02-22"),
            Clock.offset(LATER_FIXED_CLOCK, Duration.ofSeconds(3)));

    TaskInstance fifth =
        TaskInstance.createFor(
            new TaskInstanceId(UUID.randomUUID()),
            COUNT_BILLS,
            LocalDate.parse("2026-03-01"),
            Clock.offset(LATER_FIXED_CLOCK, Duration.ofSeconds(4)));

    taskInstanceAdapter.save(first);
    taskInstanceAdapter.save(second);
    taskInstanceAdapter.save(third);
    taskInstanceAdapter.save(fourth);
    taskInstanceAdapter.save(fifth);

    Page<TaskInstance> firstPage =
        taskInstanceAdapter.findPageByWorkspace(
            CRIME_WORKSPACE.id(), PageQuery.firstPage(2), TaskInstanceFilter.none());
    assertThat(firstPage.items()).containsExactly(first, second);
    assertThat(firstPage.hasNextPage()).isTrue();
    assertThat(firstPage.hasPreviousPage()).isFalse();
    TaskInstance secondPageCursor = firstPage.items().getLast();

    Page<TaskInstance> secondPage =
        taskInstanceAdapter.findPageByWorkspace(
            CRIME_WORKSPACE.id(),
            new PageQuery(2, secondPageCursor.createdAt(), secondPageCursor.id().id(), false),
            TaskInstanceFilter.none());

    assertThat(secondPage.items()).containsExactly(third, fourth);
    assertThat(secondPage.hasNextPage()).isTrue();
    assertThat(secondPage.hasPreviousPage()).isTrue();
    TaskInstance thirdPageCursor = secondPage.items().getLast();

    Page<TaskInstance> lastPage =
        taskInstanceAdapter.findPageByWorkspace(
            CRIME_WORKSPACE.id(),
            new PageQuery(2, thirdPageCursor.createdAt(), thirdPageCursor.id().id(), false),
            TaskInstanceFilter.none());

    assertThat(lastPage.items()).containsExactly(fifth);
    assertThat(lastPage.hasNextPage()).isFalse();
    assertThat(lastPage.hasPreviousPage()).isTrue();

    Page<TaskInstance> firstBackwardPage =
        taskInstanceAdapter.findPageByWorkspace(
            CRIME_WORKSPACE.id(), new PageQuery(2, null, null, true), TaskInstanceFilter.none());
    assertThat(firstBackwardPage.items()).containsExactly(fourth, fifth);
    assertThat(firstBackwardPage.hasNextPage()).isFalse();
    assertThat(firstBackwardPage.hasPreviousPage()).isTrue();
    TaskInstance secondBackwardCursor = firstBackwardPage.items().getFirst();

    Page<TaskInstance> secondBackwardPage =
        taskInstanceAdapter.findPageByWorkspace(
            CRIME_WORKSPACE.id(),
            new PageQuery(
                2, secondBackwardCursor.createdAt(), secondBackwardCursor.id().id(), true),
            TaskInstanceFilter.none());

    assertThat(secondBackwardPage.items()).containsExactly(second, third);
    assertThat(secondBackwardPage.hasNextPage()).isTrue();
    assertThat(secondBackwardPage.hasPreviousPage()).isTrue();
    TaskInstance thirdBackwardCursor = secondBackwardPage.items().getFirst();

    Page<TaskInstance> lastBackwardPage =
        taskInstanceAdapter.findPageByWorkspace(
            CRIME_WORKSPACE.id(),
            new PageQuery(2, thirdBackwardCursor.createdAt(), thirdBackwardCursor.id().id(), true),
            TaskInstanceFilter.none());

    assertThat(lastBackwardPage.items()).containsExactly(first);
    assertThat(lastBackwardPage.hasNextPage()).isTrue();
    assertThat(lastBackwardPage.hasPreviousPage()).isFalse();
  }

  @Test
  void pageByWorkspaceFiltersByStatus() {
    TaskInstance todo =
        TaskInstance.createFor(
            new TaskInstanceId(UUID.randomUUID()),
            COUNT_BILLS,
            LocalDate.parse("2026-02-01"),
            LATER_FIXED_CLOCK);

    TaskInstance complete =
        TaskInstance.createFor(
                new TaskInstanceId(UUID.randomUUID()),
                COUNT_BILLS,
                LocalDate.parse("2026-02-08"),
                Clock.offset(LATER_FIXED_CLOCK, Duration.ofSeconds(1)))
            .complete(JASON.id(), LATEST_FIXED_CLOCK);

    taskInstanceAdapter.save(todo);
    taskInstanceAdapter.save(complete);

    TaskInstanceFilter filterTodo = new TaskInstanceFilter(TaskStatus.TODO, null, null);
    TaskInstanceFilter filterCompleted = new TaskInstanceFilter(TaskStatus.DONE, null, null);

    Page<TaskInstance> todoPage =
        taskInstanceAdapter.findPageByWorkspace(
            CRIME_WORKSPACE.id(), PageQuery.firstPage(10), filterTodo);
    assertThat(todoPage.items()).containsExactly(todo);

    Page<TaskInstance> completedPage =
        taskInstanceAdapter.findPageByWorkspace(
            CRIME_WORKSPACE.id(), PageQuery.firstPage(10), filterCompleted);
    assertThat(completedPage.items()).containsExactly(complete);
  }

  @Test
  void pageByWorkspaceFiltersByInclusiveDueDateRange() {
    TaskInstance countBills1 =
        TaskInstance.createFor(
            new TaskInstanceId(UUID.randomUUID()),
            COUNT_BILLS,
            LocalDate.parse("2026-03-01"),
            LATER_FIXED_CLOCK);

    TaskInstance countBills2 =
        TaskInstance.createFor(
                new TaskInstanceId(UUID.randomUUID()),
                COUNT_BILLS,
                LocalDate.parse("2026-03-15"),
                Clock.offset(LATER_FIXED_CLOCK, Duration.ofSeconds(2)))
            .complete(JASON.id(), LATEST_FIXED_CLOCK);

    TaskInstance countBills3 =
        TaskInstance.createFor(
                new TaskInstanceId(UUID.randomUUID()),
                COUNT_BILLS,
                LocalDate.parse("2026-03-31"),
                Clock.offset(LATER_FIXED_CLOCK, Duration.ofSeconds(3)))
            .complete(JASON.id(), LATEST_FIXED_CLOCK);

    TaskInstance countBills4 =
        TaskInstance.createFor(
                new TaskInstanceId(UUID.randomUUID()),
                COUNT_BILLS,
                LocalDate.parse("2026-04-01"),
                Clock.offset(LATER_FIXED_CLOCK, Duration.ofSeconds(4)))
            .complete(JASON.id(), LATEST_FIXED_CLOCK);

    TaskInstance noDueDate =
        TaskInstance.createFor(
            new TaskInstanceId(UUID.randomUUID()), DELIVER_MERCHANDISE, null, LATER_FIXED_CLOCK);

    taskInstanceAdapter.save(countBills1);
    taskInstanceAdapter.save(countBills2);
    taskInstanceAdapter.save(countBills3);
    taskInstanceAdapter.save(countBills4);
    taskInstanceAdapter.save(noDueDate);

    TaskInstanceFilter filterTimeRangeMarchFirstFortnight =
        new TaskInstanceFilter(null, LocalDate.parse("2026-03-01"), LocalDate.parse("2026-03-14"));
    TaskInstanceFilter filterTimeRangeMarch =
        new TaskInstanceFilter(null, LocalDate.parse("2026-03-01"), LocalDate.parse("2026-03-31"));
    TaskInstanceFilter filterTimeRangeMarchAndApril =
        new TaskInstanceFilter(null, LocalDate.parse("2026-03-01"), LocalDate.parse("2026-04-30"));

    Page<TaskInstance> marchFirstFortnightPage =
        taskInstanceAdapter.findPageByWorkspace(
            CRIME_WORKSPACE.id(), PageQuery.firstPage(10), filterTimeRangeMarchFirstFortnight);
    assertThat(marchFirstFortnightPage.items()).containsExactly(countBills1);

    Page<TaskInstance> marchPage =
        taskInstanceAdapter.findPageByWorkspace(
            CRIME_WORKSPACE.id(), PageQuery.firstPage(10), filterTimeRangeMarch);
    assertThat(marchPage.items()).containsExactly(countBills1, countBills2, countBills3);

    Page<TaskInstance> marchAndAprilPage =
        taskInstanceAdapter.findPageByWorkspace(
            CRIME_WORKSPACE.id(), PageQuery.firstPage(10), filterTimeRangeMarchAndApril);
    assertThat(marchAndAprilPage.items())
        .containsExactly(countBills1, countBills2, countBills3, countBills4);
  }

  @Test
  void pageByWorkspaceWithNoFilterIncludesNullDueDates() {
    TaskInstance countBills1 =
        TaskInstance.createFor(
            new TaskInstanceId(UUID.randomUUID()),
            COUNT_BILLS,
            LocalDate.parse("2026-03-01"),
            LATER_FIXED_CLOCK);

    TaskInstance countBills2 =
        TaskInstance.createFor(
                new TaskInstanceId(UUID.randomUUID()),
                COUNT_BILLS,
                LocalDate.parse("2026-03-15"),
                Clock.offset(LATER_FIXED_CLOCK, Duration.ofSeconds(2)))
            .complete(JASON.id(), LATEST_FIXED_CLOCK);

    TaskInstance deliverMerchNoDueDate =
        TaskInstance.createFor(
                new TaskInstanceId(UUID.randomUUID()),
                DELIVER_MERCHANDISE,
                null,
                Clock.offset(LATER_FIXED_CLOCK, Duration.ofSeconds(3)))
            .complete(JASON.id(), LATEST_FIXED_CLOCK);

    taskInstanceAdapter.save(countBills1);
    taskInstanceAdapter.save(countBills2);
    taskInstanceAdapter.save(deliverMerchNoDueDate);

    Page<TaskInstance> page =
        taskInstanceAdapter.findPageByWorkspace(
            CRIME_WORKSPACE.id(), PageQuery.firstPage(10), TaskInstanceFilter.none());
    assertThat(page.items()).containsExactly(countBills1, countBills2, deliverMerchNoDueDate);
  }

  @Test
  void pageByDefinitionListsOnlyThatDefinitionsInstances() {
    TaskInstance countBills1 =
        TaskInstance.createFor(
            new TaskInstanceId(UUID.randomUUID()),
            COUNT_BILLS,
            LocalDate.parse("2026-03-01"),
            LATER_FIXED_CLOCK);

    TaskInstance countBills2 =
        TaskInstance.createFor(
                new TaskInstanceId(UUID.randomUUID()),
                COUNT_BILLS,
                LocalDate.parse("2026-03-15"),
                Clock.offset(LATER_FIXED_CLOCK, Duration.ofSeconds(2)))
            .complete(JASON.id(), LATEST_FIXED_CLOCK);

    TaskInstance deliverMerchComplete =
        TaskInstance.createFor(
                new TaskInstanceId(UUID.randomUUID()),
                DELIVER_MERCHANDISE,
                null,
                Clock.offset(LATER_FIXED_CLOCK, Duration.ofSeconds(3)))
            .complete(JASON.id(), LATEST_FIXED_CLOCK);

    taskInstanceAdapter.save(countBills1);
    taskInstanceAdapter.save(countBills2);
    taskInstanceAdapter.save(deliverMerchComplete);

    Page<TaskInstance> countBillsPage =
        taskInstanceAdapter.findPageByDefinition(
            COUNT_BILLS.id(), CRIME_WORKSPACE.id(), PageQuery.firstPage(10), null);

    assertThat(countBillsPage.items()).containsExactly(countBills1, countBills2);

    Page<TaskInstance> merchPageTodo =
        taskInstanceAdapter.findPageByDefinition(
            DELIVER_MERCHANDISE.id(),
            CRIME_WORKSPACE.id(),
            PageQuery.firstPage(10),
            TaskStatus.TODO);
    assertThat(merchPageTodo.items()).isEmpty();

    Page<TaskInstance> merchPageDone =
        taskInstanceAdapter.findPageByDefinition(
            DELIVER_MERCHANDISE.id(),
            CRIME_WORKSPACE.id(),
            PageQuery.firstPage(10),
            TaskStatus.DONE);
    assertThat(merchPageDone.items()).containsExactly(deliverMerchComplete);
  }

  @Test
  void uniqueDefinitionAndDueDateIsEnforced() {
    TaskInstance countBillsOriginal =
        TaskInstance.createFor(
            new TaskInstanceId(UUID.randomUUID()),
            COUNT_BILLS,
            LocalDate.parse("2026-04-01"),
            LATER_FIXED_CLOCK);

    TaskInstance countBillsConflict =
        TaskInstance.createFor(
            new TaskInstanceId(UUID.randomUUID()),
            COUNT_BILLS,
            LocalDate.parse("2026-04-01"),
            LATER_FIXED_CLOCK);

    taskInstanceAdapter.save(countBillsOriginal);
    taskInstanceAdapter.save(countBillsConflict);

    assertThatThrownBy(() -> jpaRepository.flush())
        .isInstanceOf(DataIntegrityViolationException.class)
        .hasMessageContaining("uq_task_instances_definition_due_date");
  }

  @Test
  void twoNullDueDatesForOneDefinitionAreAllowed() {
    TaskInstance deliverMerchOriginal =
        TaskInstance.createFor(
            new TaskInstanceId(UUID.randomUUID()), DELIVER_MERCHANDISE, null, LATER_FIXED_CLOCK);

    TaskInstance deliverMerchDuplicate =
        TaskInstance.createFor(
            new TaskInstanceId(UUID.randomUUID()), DELIVER_MERCHANDISE, null, LATER_FIXED_CLOCK);

    taskInstanceAdapter.save(deliverMerchOriginal);
    taskInstanceAdapter.save(deliverMerchDuplicate);

    assertThatCode(() -> jpaRepository.flush()).doesNotThrowAnyException();

    Page<TaskInstance> page =
        taskInstanceAdapter.findPageByDefinition(
            DELIVER_MERCHANDISE.id(), CRIME_WORKSPACE.id(), PageQuery.firstPage(10), null);

    assertThat(page.items()).containsExactlyInAnyOrder(deliverMerchOriginal, deliverMerchDuplicate);
  }

  @Test
  void databaseRejectsInstanceInADifferentWorkspaceFromItsDefinition() {
    TaskInstance illegalStateTaskInstance =
        new TaskInstance(
            new TaskInstanceId(UUID.randomUUID()),
            FAMILY_WORKSPACE.id(),
            COLLECT_MONEY.id(),
            LocalDate.parse("2026-06-30"),
            TaskStatus.TODO,
            null,
            null,
            LATER_FIXED_CLOCK.instant());

    taskInstanceAdapter.save(illegalStateTaskInstance);

    assertThatThrownBy(() -> jpaRepository.flush())
        .isInstanceOf(DataIntegrityViolationException.class)
        .hasMessageContaining("fk_task_instances_definition_same_workspace");
  }

  @Test
  void databaseRejectsDoneWithoutCompletion() {
    TaskInstance illegalStateTaskInstance =
        new TaskInstance(
            new TaskInstanceId(UUID.randomUUID()),
            CRIME_WORKSPACE.id(),
            COLLECT_MONEY.id(),
            LocalDate.parse("2026-06-30"),
            TaskStatus.DONE,
            null,
            null,
            LATER_FIXED_CLOCK.instant());

    taskInstanceAdapter.save(illegalStateTaskInstance);

    assertThatThrownBy(() -> jpaRepository.flush())
        .isInstanceOf(DataIntegrityViolationException.class)
        .hasMessageContaining("ck_task_instances_completion_iff_done");
  }

  @Test
  void deletingADefinitionCascadesToItsInstances() {
    TaskInstance instance =
        TaskInstance.createFor(
            new TaskInstanceId(UUID.randomUUID()), DELIVER_MERCHANDISE, null, LATER_FIXED_CLOCK);

    taskInstanceAdapter.save(instance);
    jpaRepository.flush();

    jpaTaskDefinitionRepository.deleteById(DELIVER_MERCHANDISE.id().id());
    jpaTaskDefinitionRepository.flush();

    assertThat(taskInstanceAdapter.findByIdAndWorkspace(instance.id(), instance.workspaceId()))
        .isEmpty();
  }
}
