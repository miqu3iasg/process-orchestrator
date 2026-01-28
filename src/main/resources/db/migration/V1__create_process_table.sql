CREATE TABLE processes (
    process_id                      UUID            NOT NULL,
    process_type                    VARCHAR(50)     NOT NULL,
    process_state                   VARCHAR(20)     NOT NULL,
    current_step                    VARCHAR(50)     NOT NULL,
    state_changed_at                TIMESTAMP       NOT NULL,
    retry_count                     INTEGER         NOT NULL DEFAULT 0,
    max_retries                     INTEGER         NOT NULL DEFAULT 3,
    max_process_duration_in_seconds BIGINT          NOT NULL,
    events                          JSONB           NOT NULL,
    uncommitted_events              JSONB           NOT NULL,
    correlation_id                  VARCHAR(50)     NOT NULL,
    paused                          BOOLEAN         NOT NULL DEFAULT FALSE,
    created_at                      TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at                      TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version                         BIGINT          NOT NULL DEFAULT 0,

    CONSTRAINT pk_processes PRIMARY KEY (process_id)
);

CREATE INDEX idx_process_state ON processes(process_state);
CREATE INDEX idx_process_type ON processes(process_type);
CREATE INDEX idx_created_at ON processes(created_at);
CREATE INDEX idx_state_type ON processes(process_state, process_type);
CREATE INDEX idx_events_gin ON processes USING GIN (events);

COMMENT ON TABLE processes IS 'Stores the complete state of onboarding processes with event sourcing';
COMMENT ON COLUMN processes.events IS 'JSON array of all domain events (ProcessEvent sealed interface instances)';
COMMENT ON COLUMN processes.version IS 'Optimistic locking version';