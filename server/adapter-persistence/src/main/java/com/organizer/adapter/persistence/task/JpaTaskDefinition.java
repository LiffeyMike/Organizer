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
@Table(name = "task_definitions")
public class JpaTaskDefinition {

  @Id private UUID id;

  @Column(name = "workspace_id", nullable = false)
  private UUID workspaceId;

  @Column(nullable = false)
  private String title;

  private String description;
  private Integer effort;

  @Column(nullable = false)
  private String priority;

  @Column(nullable = false)
  private String type;

  @Column(name = "recurrence_rule")
  private String recurrenceRule;

  @Column(name = "recurrence_start")
  private LocalDate recurrenceStart;

  @Column(name = "parent_definition_id")
  private UUID parentDefinitionId;

  @Column(name = "created_by", nullable = false)
  private UUID createdBy;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  @Column(name = "archived_at")
  private Instant archivedAt;
}
