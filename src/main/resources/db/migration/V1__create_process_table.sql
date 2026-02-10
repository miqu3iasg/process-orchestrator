CREATE TABLE processes (
    process_id                      UUID            NOT NULL,
    process_type                    VARCHAR(50)     NOT NULL,
    process_state                   VARCHAR(50)     NOT NULL,
    current_step                    VARCHAR(100)    NOT NULL,
    state_changed_at                TIMESTAMP       NOT NULL,
    retry_count                     INTEGER         NOT NULL DEFAULT 0,
    max_retries                     INTEGER         NOT NULL,
    max_process_duration_in_seconds BIGINT          NOT NULL,
    events                          JSONB           NULL,
    uncommitted_events              JSONB           NULL,
    correlation_id                  VARCHAR(255)    NOT NULL,
    paused                          BOOLEAN         NOT NULL DEFAULT FALSE,
    created_at                      TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at                      TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version                         BIGINT          NOT NULL DEFAULT 0,
    CONSTRAINT pk_processes PRIMARY KEY (process_id)
);
-- FIXME: probably, I got a error in this migration, I need to check this
-- Validate failed: Migrations have failed validation in Flyway indicates
-- a mismatch between the database schema state and the expected migration state.

-- Performance indexes
CREATE INDEX idx_process_state ON processes(process_state);
CREATE INDEX idx_process_type ON processes(process_type);
CREATE INDEX idx_created_at ON processes(created_at);
CREATE INDEX idx_state_type ON processes(process_state, process_type);
CREATE INDEX idx_correlation_id ON processes(correlation_id);
CREATE INDEX idx_events_gin ON processes USING GIN (events);
CREATE INDEX idx_uncommitted_events_gin ON processes USING GIN (uncommitted_events);

-- Table and column comments
COMMENT ON TABLE processes IS 'Stores the complete state of process orchestration with event sourcing';
COMMENT ON COLUMN processes.process_id IS 'Unique identifier for the process (UUID v4)';
COMMENT ON COLUMN processes.process_type IS 'Type of process (enum: ProcessType)';
COMMENT ON COLUMN processes.process_state IS 'Current state of the process (enum: ProcessState)';
COMMENT ON COLUMN processes.current_step IS 'Current step in the process workflow (enum: ProcessStep)';
COMMENT ON COLUMN processes.state_changed_at IS 'Timestamp when the state last changed';
COMMENT ON COLUMN processes.retry_count IS 'Number of retry attempts for failed operations';
COMMENT ON COLUMN processes.max_retries IS 'Maximum number of retry attempts allowed';
COMMENT ON COLUMN processes.max_process_duration_in_seconds IS 'Maximum time allowed for process completion';
COMMENT ON COLUMN processes.events IS 'JSONB array of committed ProcessIntegrationEvent instances';
COMMENT ON COLUMN processes.uncommitted_events IS 'JSONB array of uncommitted ProcessIntegrationEvent instances (for event sourcing)';
COMMENT ON COLUMN processes.correlation_id IS 'Correlation identifier for tracing across services';
COMMENT ON COLUMN processes.paused IS 'Whether the process is currently paused';
COMMENT ON COLUMN processes.version IS 'Optimistic locking version for concurrency control';
COMMENT ON COLUMN processes.created_at IS 'Timestamp when the record was created';
COMMENT ON COLUMN processes.updated_at IS 'Timestamp when the record was last updated';
