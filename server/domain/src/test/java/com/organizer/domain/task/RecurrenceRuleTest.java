package com.organizer.domain.task;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.organizer.coreconfig.error.ValidationException;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class RecurrenceRuleTest {

  private static final LocalDate START_DATE = LocalDate.parse("2026-01-01");

  @Test
  void rejectsNullRule() {
    assertThatThrownBy(() -> new RecurrenceRule(null, START_DATE))
        .isInstanceOf(ValidationException.class)
        .hasMessage("Recurrence rule required for a recurring task");
  }

  @Test
  void rejectsBlankRule() {
    assertThatThrownBy(() -> new RecurrenceRule("  ", START_DATE))
        .isInstanceOf(ValidationException.class)
        .hasMessage("Recurrence rule required for a recurring task");
  }

  @Test
  void rejectsNullStart() {
    assertThatThrownBy(() -> new RecurrenceRule("FREQ=WEEKLY", null))
        .isInstanceOf(ValidationException.class)
        .hasMessage("Recurrence start required for a recurring task");
  }
}
