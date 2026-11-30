package com.organizer.domain.task;

import com.organizer.coreconfig.error.ValidationException;
import java.time.LocalDate;

public record RecurrenceRule(String rrule, LocalDate dtStart) {

  public RecurrenceRule {
    if (rrule == null || rrule.isBlank()) {
      throw new ValidationException("Recurrence rule required for a recurring task");
    }

    if (dtStart == null) {
      throw new ValidationException("Recurrence start required for a recurring task");
    }

    rrule = rrule.trim();
  }
}
