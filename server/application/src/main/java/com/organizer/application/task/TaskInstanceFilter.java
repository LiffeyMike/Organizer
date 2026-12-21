package com.organizer.application.task;

import com.organizer.domain.task.TaskStatus;
import java.time.LocalDate;

public record TaskInstanceFilter(TaskStatus status, LocalDate dueFrom, LocalDate dueTo) {

  public static TaskInstanceFilter none() {
    return new TaskInstanceFilter(null, null, null);
  }
}
