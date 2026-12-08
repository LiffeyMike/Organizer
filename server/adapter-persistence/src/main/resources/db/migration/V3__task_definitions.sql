CREATE TABLE task_definitions (
  id UUID PRIMARY KEY,
  workspace_id UUID NOT NULL REFERENCES workspaces(id) ON DELETE CASCADE,
  title VARCHAR(255) NOT NULL,
  description TEXT,
  effort INT CHECK (effort BETWEEN 1 AND 10),
  priority VARCHAR(10) NOT NULL DEFAULT 'LOW' CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH')),
  type VARCHAR(10) NOT NULL CHECK (type IN ('ONE_OFF', 'RECURRING')),
  recurrence_rule TEXT,
  recurrence_start DATE,
  parent_definition_id UUID,
  created_by UUID NOT NULL REFERENCES users(id),
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  archived_at TIMESTAMPTZ,
  CONSTRAINT uq_task_definitions_id_workspace UNIQUE (id, workspace_id),
  CONSTRAINT uq_task_definitions_id_workspace_type UNIQUE (id, workspace_id, type),
  CONSTRAINT fk_task_definitions_parent_same_workspace_and_type
    FOREIGN KEY (parent_definition_id, workspace_id, type)
    REFERENCES task_definitions (id, workspace_id, type)
    ON DELETE CASCADE,
  CONSTRAINT ck_task_definitions_rule_and_start_together
    CHECK ((recurrence_rule IS NULL) = (recurrence_start IS NULL)),
  CONSTRAINT ck_task_definitions_rule_iff_top_level_recurring
    CHECK ((recurrence_rule IS NOT NULL) = (type = 'RECURRING' AND parent_definition_id IS NULL))
);

CREATE INDEX idx_task_definitions_workspace_page
  ON task_definitions (workspace_id, created_at, id);
CREATE INDEX idx_task_definitions_parent_page
  ON task_definitions (parent_definition_id, created_at, id);
