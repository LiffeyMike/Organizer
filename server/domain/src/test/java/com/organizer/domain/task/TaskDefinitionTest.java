package com.organizer.domain.task;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;

import com.organizer.coreconfig.error.ConflictException;
import com.organizer.coreconfig.error.ValidationException;
import com.organizer.coreconfig.id.TaskDefinitionId;
import com.organizer.coreconfig.id.UserId;
import com.organizer.coreconfig.id.WorkspaceId;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;
import java.util.stream.Stream;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class TaskDefinitionTest {

  private static final Clock NOW =
      Clock.fixed(Instant.parse("2026-01-01T09:00:00Z"), ZoneOffset.UTC);
  private static final Clock LATER =
      Clock.fixed(Instant.parse("2026-01-01T12:00:00Z"), ZoneOffset.UTC);

  private static final UserId ME = new UserId(UUID.randomUUID());
  private static final RecurrenceRule WEEKLY =
      new RecurrenceRule("FREQ=WEEKLY", LocalDate.parse("2026-01-05"));

  @Test
  void createOneOffDefaultsPriorityAndStampsTime() {
    TaskDefinition oneOff =
        TaskDefinition.createOneOff(
            newId(), newWorkspaceId(), "Test", "Should create one off", 2, null, ME, NOW);

    assertThat(oneOff.type()).isEqualTo(TaskDefinitionType.ONE_OFF);
    assertThat(oneOff.priority()).isEqualTo(Priority.LOW);
    assertThat(oneOff.createdAt()).isEqualTo(NOW.instant());
    assertThat(oneOff.updatedAt()).isEqualTo(NOW.instant());
    assertThat(oneOff.archivedAt()).isNull();
    assertThat(oneOff.recurrenceRule()).isNull();
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("factoryCallsWithOneNullArgument")
  void factoriesRejectMissingRequiredArguments(
      String description, ThrowingCallable call, String argument) {
    assertThatNullPointerException().isThrownBy(call).withMessage(argument);
  }

  @Nested
  class TitleValidation {
    @Test
    void rejectsBlankTitle() {
      assertThatThrownBy(() ->
              TaskDefinition.createOneOff(
                  newId(), newWorkspaceId(), "   ", "description", 1, null, ME, NOW))
          .isInstanceOf(ValidationException.class)
          .hasMessage("Task title required");
    }

    @Test
    void rejectsNullTitle() {
      assertThatThrownBy(() ->
              TaskDefinition.createOneOff(
                  newId(), newWorkspaceId(), null, "description", 1, null, ME, NOW))
          .isInstanceOf(ValidationException.class)
          .hasMessage("Task title required");
    }

    @Test
    void rejectsTitleLongerThan255Characters() {
      String tooLongTitle = "a".repeat(256);
      assertThatThrownBy(() ->
              TaskDefinition.createOneOff(
                  newId(), newWorkspaceId(), tooLongTitle, "description", 1, null, ME, NOW))
          .isInstanceOf(ValidationException.class)
          .hasMessage("Task title must be at most 255 characters");
    }

    @Test
    void acceptsTitleThatIs255Characters() {
      String maxLengthTitle = "a".repeat(255);
      TaskDefinition definition =
          TaskDefinition.createOneOff(
              newId(), newWorkspaceId(), maxLengthTitle, "description", 1, null, ME, NOW);

      assertThat(definition.title().length()).isEqualTo(255);
    }
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("badInputs")
  void createAndUpdateRejectsTheSameBadInput(String description, String title, Integer effort) {
    Throwable viaCreate =
        catchThrowable(() ->
            TaskDefinition.createOneOff(
                newId(), newWorkspaceId(), title, null, effort, null, ME, NOW));

    Throwable viaUpdate =
        catchThrowable(() -> oneOff().update(title, null, effort, null, null, LATER));

    assertThat(viaCreate).isInstanceOf(ValidationException.class);
    assertThat(viaUpdate)
        .isInstanceOf(ValidationException.class)
        .hasMessage(viaCreate.getMessage());
  }

  @Test
  void archiveStampsArchivedAtAndUpdatedAt() {
    TaskDefinition original = oneOff();

    TaskDefinition archived = original.archive(LATER);

    assertThat(archived.updatedAt()).isEqualTo(LATER.instant());
    assertThat(archived.archivedAt()).isEqualTo(LATER.instant());
  }

  @Test
  void archiveTwiceIsAConflict() {
    assertThatThrownBy(() -> oneOff().archive(LATER).archive(LATER))
        .isInstanceOf(ConflictException.class)
        .hasMessage("This task has been archived");
  }

  @Nested
  class EffortValidation {
    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 11})
    void rejectsEffortOutsideOneToTen(Integer effort) {
      assertThatThrownBy(() ->
              TaskDefinition.createOneOff(
                  newId(), newWorkspaceId(), "Title", "", effort, null, ME, NOW))
          .isInstanceOf(ValidationException.class)
          .hasMessage("Effort must be between 1 and 10");
    }

    @Test
    void acceptsNullEffort() {
      TaskDefinition definition =
          TaskDefinition.createOneOff(
              newId(), newWorkspaceId(), "Title", "Coding", null, null, ME, NOW);

      assertThat(definition.effort()).isNull();
    }
  }

  @Test
  void createRecurringRequiresARule() {
    assertThatThrownBy(() ->
            TaskDefinition.createRecurring(
                newId(),
                newWorkspaceId(),
                "Brush my teeth",
                "30 seconds for each spot",
                null,
                null,
                null,
                ME,
                NOW))
        .isInstanceOf(ValidationException.class)
        .hasMessage("Recurrence rule required for a recurring task");
  }

  @Nested
  class Subtasks {

    @Test
    void createSubtaskInheritsParentsWorkspaceAndId() {
      TaskDefinition parent = oneOff();

      TaskDefinition subtask =
          parent.createSubtask(newId(), "Subtask title", null, null, null, ME, NOW);

      assertThat(subtask.parentDefinitionId()).isEqualTo(parent.id());
      assertThat(subtask.workspaceId()).isEqualTo(parent.workspaceId());
    }

    @Test
    void createSubtaskOfOneOffIsOneOff() {
      TaskDefinition parent = oneOff();

      TaskDefinition subtask =
          parent.createSubtask(newId(), "Subtask title", null, null, null, ME, NOW);

      assertThat(subtask.type()).isEqualTo(parent.type());
      assertThat(subtask.type()).isEqualTo(TaskDefinitionType.ONE_OFF);
    }

    @Test
    void createSubtaskOfRecurringIsRecurringWithNoRule() {
      TaskDefinition parent =
          TaskDefinition.createRecurring(
              newId(), newWorkspaceId(), "Recurring Task", null, null, null, WEEKLY, ME, NOW);

      TaskDefinition subtask =
          parent.createSubtask(newId(), "Recurring subtask", null, null, null, ME, NOW);

      assertThat(subtask.type()).isEqualTo(parent.type());
      assertThat(subtask.type()).isEqualTo(TaskDefinitionType.RECURRING);
      assertThat(subtask.recurrenceRule()).isNull();
      assertThat(subtask.followsParentSchedule()).isTrue();
    }

    @Test
    void createSubtaskRejectsSubtaskParent() {
      TaskDefinition parent = oneOff();
      TaskDefinition recurringParent =
          TaskDefinition.createRecurring(
              newId(), newWorkspaceId(), "Recurring parent", null, null, null, WEEKLY, ME, NOW);

      TaskDefinition subtask = parent.createSubtask(newId(), "subtask", null, null, null, ME, NOW);
      TaskDefinition recurringSubtask =
          recurringParent.createSubtask(newId(), "recurring subtask", null, null, null, ME, NOW);

      assertThatThrownBy(
              () -> subtask.createSubtask(newId(), "nested subtask", null, null, null, ME, NOW))
          .isInstanceOf(ValidationException.class)
          .hasMessage("A subtask cannot have subtasks of its own");

      assertThatThrownBy(() ->
              recurringSubtask.createSubtask(newId(), "nested subtask", null, null, null, ME, NOW))
          .isInstanceOf(ValidationException.class)
          .hasMessage("A subtask cannot have subtasks of its own");
    }

    @Test
    void createSubtaskRejectsArchivedParent() {
      TaskDefinition parent = oneOff().archive(LATER);

      assertThatThrownBy(
              () -> parent.createSubtask(newId(), "Invalid subtask", null, null, null, ME, LATER))
          .isInstanceOf(ConflictException.class)
          .hasMessage("Cannot add a subtask to an archived task");
    }

    @Test
    void canHaveSubtasks() {
      TaskDefinition oneOff = oneOff();
      TaskDefinition recurring =
          TaskDefinition.createRecurring(
              newId(), newWorkspaceId(), "oneOff", null, null, null, WEEKLY, ME, NOW);
      TaskDefinition archived = oneOff().archive(LATER);
      TaskDefinition subtask =
          oneOff().createSubtask(newId(), "subtask", null, null, null, ME, LATER);

      assertThat(oneOff.canHaveSubtasks()).isTrue();
      assertThat(recurring.canHaveSubtasks()).isTrue();
      assertThat(archived.canHaveSubtasks()).isFalse();
      assertThat(subtask.canHaveSubtasks()).isFalse();
    }
  }

  @Nested
  class UpdateTask {

    @Test
    void updateReplacesEditableFieldsAndBumpsUpdatedAt() {
      TaskDefinition original = oneOff();
      TaskDefinition updated =
          original.update("updated title", "updated description", 9, Priority.HIGH, null, LATER);

      assertThat(updated.title()).isEqualTo("updated title");
      assertThat(updated.description()).isEqualTo("updated description");
      assertThat(updated.effort()).isEqualTo(9);
      assertThat(updated.priority()).isEqualTo(Priority.HIGH);
      assertThat(updated.updatedAt()).isEqualTo(LATER.instant());
      assertThat(updated.createdAt()).isEqualTo(NOW.instant());

      updated = updated.update("updated again!", null, null, null, null, LATER);
      assertThat(updated.description()).isNull();
      assertThat(updated.effort()).isNull();
      assertThat(updated.priority()).isEqualTo(Priority.LOW);
    }

    @Test
    void updateRejectsArchivedDefinition() {
      TaskDefinition archivedOriginal = oneOff().archive(LATER);

      assertThatThrownBy(
              () -> archivedOriginal.update("something new", null, null, null, null, LATER))
          .isInstanceOf(ConflictException.class)
          .hasMessage("This task has been archived");
    }

    @Test
    void updateRejectsRuleOnOneOff() {
      TaskDefinition oneOff = oneOff();

      assertThatThrownBy(() -> oneOff.update("anything", null, null, null, WEEKLY, LATER))
          .isInstanceOf(ValidationException.class)
          .hasMessage("Only recurring tasks have a recurrence rule");
    }

    @Test
    void updateRejectsRuleOnRecurringSubtask() {
      TaskDefinition recurringParent =
          TaskDefinition.createRecurring(
              newId(), newWorkspaceId(), "Recurring parent", null, null, null, WEEKLY, ME, NOW);

      TaskDefinition recurringSubtask =
          recurringParent.createSubtask(newId(), "recurring subtask", null, null, null, ME, NOW);

      assertThatThrownBy(() ->
              recurringSubtask.update("updated recurring subtask", null, null, null, WEEKLY, LATER))
          .isInstanceOf(ValidationException.class)
          .hasMessage("A recurring subtask follows its parent's schedule");
    }

    @Test
    void updateRequiresARuleOnRecurring() {
      TaskDefinition recurring =
          TaskDefinition.createRecurring(
              newId(), newWorkspaceId(), "Recurring task", null, null, null, WEEKLY, ME, NOW);

      assertThatThrownBy(() -> recurring.update("updated", null, null, null, null, LATER))
          .isInstanceOf(ValidationException.class)
          .hasMessage("Recurrence rule required for a recurring task");
    }

    @Test
    void updateOfRecurringSubtaskWithoutRuleSucceeds() {
      TaskDefinition recurringParent =
          TaskDefinition.createRecurring(
              newId(), newWorkspaceId(), "Recurring parent", null, null, null, WEEKLY, ME, NOW);

      TaskDefinition recurringSubtask =
          recurringParent.createSubtask(newId(), "recurring subtask", null, null, null, ME, NOW);

      TaskDefinition updatedRecurringSubtask =
          recurringSubtask.update("updated recurring subtask", null, null, null, null, LATER);

      assertThat(updatedRecurringSubtask.title()).isEqualTo("updated recurring subtask");
      assertThat(updatedRecurringSubtask.recurrenceRule()).isNull();
      assertThat(updatedRecurringSubtask.followsParentSchedule()).isTrue();
    }
  }

  static Stream<Arguments> badInputs() {
    return Stream.of(
        Arguments.of("null title", null, 3),
        Arguments.of("blank title", "   ", 3),
        Arguments.of("title over 255 characters", "a".repeat(256), 3),
        Arguments.of("effort 0", "Title", 0),
        Arguments.of("effort 11", "Title", 11),
        Arguments.of("effort -1", "Title", -1));
  }

  static Stream<Arguments> factoryCallsWithOneNullArgument() {
    TaskDefinition parent = oneOff();
    return Stream.of(
        // createOneOff
        Arguments.of(
            "createOneOff: id",
            (ThrowingCallable)
                () ->
                    TaskDefinition.createOneOff(
                        null, newWorkspaceId(), "Title", null, null, null, ME, NOW),
            "id"),
        Arguments.of(
            "createOneOff: workspaceId",
            (ThrowingCallable)
                () ->
                    TaskDefinition.createOneOff(newId(), null, "Title", null, null, null, ME, NOW),
            "workspaceId"),
        Arguments.of(
            "createOneOff: createdBy",
            (ThrowingCallable)
                () ->
                    TaskDefinition.createOneOff(
                        newId(), newWorkspaceId(), "Title", null, null, null, null, NOW),
            "createdBy"),
        Arguments.of(
            "createOneOff: clock",
            (ThrowingCallable)
                () ->
                    TaskDefinition.createOneOff(
                        newId(), newWorkspaceId(), "Title", null, null, null, ME, null),
            "clock"),

        //  createRecurring
        Arguments.of(
            "createRecurring: id",
            (ThrowingCallable)
                () ->
                    TaskDefinition.createRecurring(
                        null, newWorkspaceId(), "Title", null, null, null, WEEKLY, ME, NOW),
            "id"),
        Arguments.of(
            "createRecurring: workspaceId",
            (ThrowingCallable)
                () ->
                    TaskDefinition.createRecurring(
                        newId(), null, "Title", null, null, null, WEEKLY, ME, NOW),
            "workspaceId"),
        Arguments.of(
            "createRecurring: createdBy",
            (ThrowingCallable)
                () ->
                    TaskDefinition.createRecurring(
                        newId(), newWorkspaceId(), "Title", null, null, null, WEEKLY, null, NOW),
            "createdBy"),
        Arguments.of(
            "createRecurring: clock",
            (ThrowingCallable)
                () ->
                    TaskDefinition.createRecurring(
                        newId(), newWorkspaceId(), "Title", null, null, null, WEEKLY, ME, null),
            "clock"),

        //  createSubtask
        Arguments.of(
            "createSubtask: id",
            (ThrowingCallable) () -> parent.createSubtask(null, "Title", null, null, null, ME, NOW),
            "id"),
        Arguments.of(
            "createSubtask: createdBy",
            (ThrowingCallable)
                () -> parent.createSubtask(newId(), "Title", null, null, null, null, NOW),
            "createdBy"),
        Arguments.of(
            "createSubtask: clock",
            (ThrowingCallable)
                () -> parent.createSubtask(newId(), "Title", null, null, null, ME, null),
            "clock"));
  }

  private static TaskDefinition oneOff() {
    return TaskDefinition.createOneOff(
        newId(), newWorkspaceId(), "Generic", "Do it", 4, null, ME, NOW);
  }

  private static TaskDefinitionId newId() {
    return new TaskDefinitionId(UUID.randomUUID());
  }

  private static WorkspaceId newWorkspaceId() {
    return new WorkspaceId(UUID.randomUUID());
  }
}
