CREATE TABLE task_instances (
  id UUID PRIMARY KEY,
  workspace_id UUID NOT NULL REFERENCES workspaces(id) ON DELETE CASCADE,
  definition_id UUID NOT NULL,
  due_date DATE,
  status VARCHAR(15) NOT NULL DEFAULT 'TODO' CHECK (status IN ('TODO', 'IN_PROGRESS', 'DONE')),
  completed_by UUID REFERENCES users(id),
  completed_at TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  CONSTRAINT fk_task_instances_definition_same_workspace
    FOREIGN KEY (definition_id, workspace_id)
    REFERENCES task_definitions(id, workspace_id) ON DELETE CASCADE,
  CONSTRAINT uq_task_instances_definition_due_date UNIQUE (definition_id, due_date),
  CONSTRAINT ck_task_instances_completion_iff_done
    CHECK ((status = 'DONE') = (completed_at IS NOT NULL AND completed_by IS NOT NULL))
);

CREATE INDEX idx_task_instances_workspace_page ON task_instances (workspace_id, created_at, id);
CREATE INDEX idx_task_instances_definition_page ON task_instances (definition_id, created_at, id);
