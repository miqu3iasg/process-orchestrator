package com.miqu3iasg.process_orchestrator_service.domain.model;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record ProcessSnapshot(
	UUID processId,
	ProcessType processType,
	ProcessState processState,
	ProcessStep currentStep,
	Instant stateChangedAt,
	int retryCount,
	Instant createdAt,
	Instant updatedAt,
	Duration duration,
	int totalEvents,
	boolean isTerminal,
	boolean isPaused
) {

	public ProcessSnapshot {
		Objects.requireNonNull(processId, "processId cannot be null");
		Objects.requireNonNull(processType, "processType cannot be null");
		Objects.requireNonNull(processState, "processState cannot be null");
		Objects.requireNonNull(currentStep, "currentStep cannot be null");
		Objects.requireNonNull(stateChangedAt, "stateChangedAt cannot be null");
		Objects.requireNonNull(createdAt, "createdAt cannot be null");
		Objects.requireNonNull(updatedAt, "updatedAt cannot be null");
		Objects.requireNonNull(duration, "duration cannot be null");
	}

	public boolean canRetry (int maxRetries) {
		return retryCount < maxRetries && !isTerminal;
	}

	public boolean isExpired (Duration maxDuration) {
		return duration.compareTo(maxDuration) > 0;
	}
}