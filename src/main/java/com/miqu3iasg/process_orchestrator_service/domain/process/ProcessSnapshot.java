package com.miqu3iasg.process_orchestrator_service.domain.process;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record ProcessSnapshot(
	UUID processId,
	ProcessType processType,
	ProcessState state,
	ProcessStep currentStep,
	Instant stateChangedAt,
	int retryCount,
	Instant createdAt,
	Instant updatedAt,
	Duration duration,
	int totalEvents
) {

	public ProcessSnapshot {
		Objects.requireNonNull(processId);
		Objects.requireNonNull(processType);
		Objects.requireNonNull(state);
		Objects.requireNonNull(currentStep);
		Objects.requireNonNull(stateChangedAt);
		Objects.requireNonNull(createdAt);
		Objects.requireNonNull(updatedAt);
		Objects.requireNonNull(duration);
	}
}