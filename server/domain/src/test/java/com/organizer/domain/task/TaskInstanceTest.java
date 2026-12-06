package com.organizer.domain.task;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.organizer.coreconfig.error.ConflictException;
import com.organizer.coreconfig.id.TaskDefinitionId;
import com.organizer.coreconfig.id.TaskInstanceId;
import com.organizer.coreconfig.id.UserId;
import com.organizer.coreconfig.id.WorkspaceId;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;
import java.util.stream.Stream;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class TaskInstanceTest {

  private static final UserId ME = new UserId(UUID.randomUUID());
  private static final WorkspaceId MY_WORKSPACE = new WorkspaceId(UUID.randomUUID());

  private static final Clock EARLY =
      Clock.fixed(Instant.parse("2026-01-01T09:00:00Z"), ZoneOffset.UTC);
  private static final Clock LATER =
      Clock.fixed(Instant.parse("2026-01-01T11:00:00Z"), ZoneOffset.UTC);
  private static final Clock EVEN_LATER =
      Clock.fixed(Instant.parse("2026-01-01T18:00:00Z"), ZoneOffset.UTC);
  private static final LocalDate DUE_DATE = LocalDate.parse("2026-01-12");

  private static final TaskDefinition COLLECT_LUCIA_FROM_PRISON =
      TaskDefinition.createOneOff(
          new TaskDefinitionId(UUID.randomUUID()),
          MY_WORKSPACE,
          "Collect Lucia",
          "Lucia just got out of jail! Give her a ride home",
          2,
          Priority.HIGH,
          ME,
          EARLY);

  @Test
  void createForCopiesWorkspaceAndDefinitionAndStartsTodo() {
    TaskInstance task =
        TaskInstance.createFor(
            new TaskInstanceId(UUID.randomUUID()), COLLECT_LUCIA_FROM_PRISON, DUE_DATE, LATER);

    assertThat(task.definitionId()).isEqualTo(COLLECT_LUCIA_FROM_PRISON.id());
    assertThat(task.workspaceId()).isEqualTo(MY_WORKSPACE);
    assertThat(task.status()).isEqualTo(TaskStatus.TODO);
    assertThat(task.createdAt()).isEqualTo(LATER.instant());
    assertThat(task.dueDate()).isEqualTo(DUE_DATE);
    assertThat(task.completedAt()).isNull();
    assertThat(task.completedBy()).isNull();
  }

  @Test
  void createForAllowsNullDueDate() {
    TaskInstance task =
        TaskInstance.createFor(
            new TaskInstanceId(UUID.randomUUID()), COLLECT_LUCIA_FROM_PRISON, null, LATER);

    assertThat(task.dueDate()).isNull();
  }

  @Test
  void createForRejectsArchivedDefinition() {
    TaskDefinition archivedDefinition =
        TaskDefinition.createOneOff(
                new TaskDefinitionId(UUID.randomUUID()),
                MY_WORKSPACE,
                "Old news",
                null,
                null,
                null,
                ME,
                EARLY)
            .archive(EARLY);

    assertThatThrownBy(() ->
            TaskInstance.createFor(
                new TaskInstanceId(UUID.randomUUID()), archivedDefinition, null, LATER))
        .isInstanceOf(ConflictException.class)
        .hasMessage("Cannot add an occurrence to an archived task");
  }

  @Test
  void createForRejectsRecurringWithoutDueDate() {
    TaskDefinition recurringDefinition =
        TaskDefinition.createRecurring(
            new TaskDefinitionId(UUID.randomUUID()),
            MY_WORKSPACE,
            "Take out the bins",
            null,
            null,
            null,
            new RecurrenceRule("FREQ=WEEKLY", LocalDate.parse("2026-01-05")),
            ME,
            EARLY);

    assertThatThrownBy(() ->
            TaskInstance.createFor(
                new TaskInstanceId(UUID.randomUUID()), recurringDefinition, null, LATER))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("A recurring occurrence needs a due date");
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("invalidCreateForArgs")
  void createForRejectsNullRequiredValues(
      String description, ThrowingCallable call, String argument) {
    assertThatNullPointerException().isThrownBy(call).withMessage(argument);
  }

  @Test
  void completeSetsDoneCompletedAtAndCompletedBy() {
    TaskInstance task =
        TaskInstance.createFor(
            new TaskInstanceId(UUID.randomUUID()), COLLECT_LUCIA_FROM_PRISON, null, LATER);

    TaskInstance completed = task.complete(ME, EVEN_LATER);
    assertThat(completed.status()).isEqualTo(TaskStatus.DONE);
    assertThat(completed.completedBy()).isEqualTo(ME);
    assertThat(completed.completedAt()).isEqualTo(EVEN_LATER.instant());
  }

  @Test
  void completeTwiceIsAConflict() {
    TaskInstance task =
        TaskInstance.createFor(
            new TaskInstanceId(UUID.randomUUID()), COLLECT_LUCIA_FROM_PRISON, null, LATER);

    TaskInstance completed = task.complete(ME, EVEN_LATER);

    assertThatThrownBy(() -> completed.complete(ME, EVEN_LATER))
        .isInstanceOf(ConflictException.class)
        .hasMessage("This task is already complete");
  }

  @Test
  void completeRejectsNullCompletedBy() {
    TaskInstance task =
        TaskInstance.createFor(
            new TaskInstanceId(UUID.randomUUID()), COLLECT_LUCIA_FROM_PRISON, null, LATER);

    assertThatThrownBy(() -> task.complete(null, EVEN_LATER))
        .isInstanceOf(NullPointerException.class)
        .hasMessage("completedBy");
  }

  @Test
  void reopenClearsCompletion() {
    TaskInstance task =
        TaskInstance.createFor(
            new TaskInstanceId(UUID.randomUUID()), COLLECT_LUCIA_FROM_PRISON, null, LATER);

    TaskInstance completed = task.complete(ME, EVEN_LATER);

    TaskInstance reopened = completed.reopen();
    assertThat(reopened.createdAt()).isEqualTo(task.createdAt());
    assertThat(reopened.status()).isEqualTo(TaskStatus.TODO);
    assertThat(reopened.completedBy()).isNull();
    assertThat(reopened.completedAt()).isNull();
  }

  @Test
  void reopenOfNotDoneIsAConflict() {
    TaskInstance task =
        TaskInstance.createFor(
            new TaskInstanceId(UUID.randomUUID()), COLLECT_LUCIA_FROM_PRISON, null, LATER);

    assertThatThrownBy(task::reopen)
        .isInstanceOf(ConflictException.class)
        .hasMessage("Only a completed task can be reopened");
  }

  static Stream<Arguments> invalidCreateForArgs() {
    return Stream.of(
        Arguments.of(
            "createFor: null TaskInstanceId",
            (ThrowingCallable)
                () -> TaskInstance.createFor(null, COLLECT_LUCIA_FROM_PRISON, null, EARLY),
            "id"),
        Arguments.of(
            "createFor: null TaskDefinition",
            (ThrowingCallable)
                () ->
                    TaskInstance.createFor(
                        new TaskInstanceId(UUID.randomUUID()), null, null, EARLY),
            "definition"),
        Arguments.of(
            "createFor: null clock",
            (ThrowingCallable)
                () ->
                    TaskInstance.createFor(
                        new TaskInstanceId(UUID.randomUUID()),
                        COLLECT_LUCIA_FROM_PRISON,
                        null,
                        null),
            "clock"));
  }
}
