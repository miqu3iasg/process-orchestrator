package com.miqu3iasg.process_orchestrator_service.application.event;

import com.miqu3iasg.process_orchestrator_service.domain.model.ProcessStep;
import com.miqu3iasg.process_orchestrator_service.domain.model.ProcessType;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public sealed interface ProcessEvent permits
	ProcessEvent.ProcessStarted,
	ProcessEvent.StepAdvanced,
	ProcessEvent.ProcessCompleted,
	ProcessEvent.ProcessFailed,
	ProcessEvent.ProcessCancelled,
	ProcessEvent.ProcessPaused,
	ProcessEvent.ProcessResumed,
	ProcessEvent.RetryScheduled {

	UUID processId ();

	ProcessType processType ();

	Instant occurredAt ();

	String correlationId ();

	static ProcessEvent started (
		UUID processId,
		ProcessType processType,
		String correlationId,
		Instant occurredAt
	) {
		return new ProcessStarted(processId, processType, occurredAt, correlationId);
	}

	static ProcessEvent stepAdvanced (
		UUID processId,
		ProcessType processType,
		String correlationId,
		ProcessStep completedStep,
		ProcessStep nextStep,
		Instant occurredAt
	) {
		return new StepAdvanced(processId, processType, completedStep, nextStep, occurredAt, correlationId);
	}

	static ProcessEvent failed (
		UUID processId,
		ProcessType processType,
		String correlationId,
		String reason,
		int retryCount,
		boolean canRetry,
		Instant occurredAt
	) {
		return new ProcessFailed(processId, processType, reason, retryCount, canRetry, occurredAt, correlationId);
	}

	static ProcessEvent completed (
		UUID processId,
		ProcessType processType,
		String correlationId,
		Instant occurredAt
	) {
		return new ProcessCompleted(processId, processType, occurredAt, correlationId);
	}

	static ProcessEvent cancelled (
		UUID processId,
		ProcessType processType,
		String correlationId,
		String reason,
		Instant occurredAt
	) {
		return new ProcessCancelled(processId, processType, reason, occurredAt, correlationId);
	}

	static ProcessEvent paused (
		UUID processId,
		ProcessType processType,
		String correlationId,
		String reason,
		Instant occurredAt
	) {
		return new ProcessPaused(processId, processType, reason, occurredAt, correlationId);
	}

	static ProcessEvent resumed (
		UUID processId,
		ProcessType processType,
		String correlationId,
		Instant occurredAt
	) {
		return new ProcessResumed(processId, processType, occurredAt, correlationId);
	}

	static ProcessEvent retryScheduled (
		UUID processId,
		ProcessType processType,
		String correlationId,
		String reason,
		int attemptNumber,
		Instant occurredAt
	) {
		return new RetryScheduled(processId, processType, correlationId, reason, attemptNumber, occurredAt);
	}

	record ProcessStarted(
		UUID processId,
		ProcessType processType,
		Instant occurredAt,
		String correlationId
	) implements ProcessEvent {
		public ProcessStarted {
			Objects.requireNonNull(processId, "Process ID cannot be null");
			Objects.requireNonNull(processType, "Process type cannot be null");
			Objects.requireNonNull(occurredAt, "Occurred timestamp cannot be null");
			Objects.requireNonNull(correlationId, "Correlation ID cannot be null");
		}
	}

	record StepAdvanced(
		UUID processId,
		ProcessType processType,
		ProcessStep completedStep,
		ProcessStep nextStep,
		Instant occurredAt,
		String correlationId
	) implements ProcessEvent {
		public StepAdvanced {
			Objects.requireNonNull(processId, "Process ID cannot be null");
			Objects.requireNonNull(processType, "Process type cannot be null");
			Objects.requireNonNull(completedStep, "Completed step cannot be null");
			Objects.requireNonNull(nextStep, "Next step cannot be null");
			Objects.requireNonNull(occurredAt, "Occurred timestamp cannot be null");
			Objects.requireNonNull(correlationId, "Correlation ID cannot be null");
		}
	}

	record ProcessCompleted(
		UUID processId,
		ProcessType processType,
		Instant occurredAt,
		String correlationId
	) implements ProcessEvent {
		public ProcessCompleted {
			Objects.requireNonNull(processId, "Process ID cannot be null");
			Objects.requireNonNull(processType, "Process type cannot be null");
			Objects.requireNonNull(occurredAt, "Occurred timestamp cannot be null");
			Objects.requireNonNull(correlationId, "Correlation ID cannot be null");
		}
	}

	record ProcessFailed(
		UUID processId,
		ProcessType processType,
		String reason,
		int retryCount,
		boolean canRetry,
		Instant occurredAt,
		String correlationId
	) implements ProcessEvent {
		public ProcessFailed {
			Objects.requireNonNull(processId, "Process ID cannot be null");
			Objects.requireNonNull(processType, "Process type cannot be null");
			Objects.requireNonNull(reason, "Reason cannot be null");
			Objects.requireNonNull(occurredAt, "Occurred timestamp cannot be null");
			Objects.requireNonNull(correlationId, "Correlation ID cannot be null");

			if (reason.trim().isEmpty()) {
				throw new IllegalArgumentException("Reason cannot be empty");
			}

			if (retryCount < 0) {
				throw new IllegalArgumentException("Retry count cannot be negative");
			}
		}
	}

	record ProcessCancelled(
		UUID processId,
		ProcessType processType,
		String reason,
		Instant occurredAt,
		String correlationId
	) implements ProcessEvent {
		public ProcessCancelled {
			Objects.requireNonNull(processId, "Process ID cannot be null");
			Objects.requireNonNull(processType, "Process type cannot be null");
			Objects.requireNonNull(reason, "Reason cannot be null");
			Objects.requireNonNull(occurredAt, "Occurred timestamp cannot be null");
			Objects.requireNonNull(correlationId, "Correlation ID cannot be null");

			if (reason.trim().isEmpty()) {
				throw new IllegalArgumentException("Reason cannot be empty");
			}
		}
	}

	record ProcessPaused(
		UUID processId,
		ProcessType processType,
		String reason,
		Instant occurredAt,
		String correlationId
	) implements ProcessEvent {
		public ProcessPaused {
			Objects.requireNonNull(processId, "Process ID cannot be null");
			Objects.requireNonNull(processType, "Process type cannot be null");
			Objects.requireNonNull(reason, "Reason cannot be null");
			Objects.requireNonNull(occurredAt, "Occurred timestamp cannot be null");
			Objects.requireNonNull(correlationId, "Correlation ID cannot be null");

			if (reason.trim().isEmpty()) {
				throw new IllegalArgumentException("Reason cannot be empty");
			}
		}
	}

	record ProcessResumed(
		UUID processId,
		ProcessType processType,
		Instant occurredAt,
		String correlationId
	) implements ProcessEvent {
		public ProcessResumed {
			Objects.requireNonNull(processId, "Process ID cannot be null");
			Objects.requireNonNull(processType, "Process type cannot be null");
			Objects.requireNonNull(occurredAt, "Occurred timestamp cannot be null");
			Objects.requireNonNull(correlationId, "Correlation ID cannot be null");
		}
	}

	record RetryScheduled(
		UUID processId,
		ProcessType processType,
		String correlationId,
		String reason,
		int attemptNumber,
		Instant occurredAt
	) implements ProcessEvent {
		public RetryScheduled {
			Objects.requireNonNull(processId, "Process ID cannot be null");
			Objects.requireNonNull(processType, "Process type cannot be null");
			Objects.requireNonNull(correlationId, "Correlation ID cannot be null");
			Objects.requireNonNull(reason, "Reason cannot be null");
			Objects.requireNonNull(occurredAt, "Occurred timestamp cannot be null");

			if (reason.trim().isEmpty()) {
				throw new IllegalArgumentException("Reason cannot be empty");
			}

			if (attemptNumber < 1) {
				throw new IllegalArgumentException("Attempt number must be positive");
			}
		}
	}
}