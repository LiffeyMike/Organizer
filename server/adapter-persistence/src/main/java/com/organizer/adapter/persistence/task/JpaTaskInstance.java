package com.organizer.adapter.persistence.task;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "task_instances")
public class JpaTaskInstance {

  @Id private UUID id;

  @Column(name = "workspace_id", nullable = false)
  private UUID workspaceId;

  @Column(name = "definition_id", nullable = false)
  private UUID definitionId;

  @Column(name = "due_date")
  private LocalDate dueDate;

  @Column(name = "status", nullable = false)
  private String status;

  @Column(name = "completed_by")
  private UUID completedBy;

  @Column(name = "completed_at")
  private Instant completedAt;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;
}
