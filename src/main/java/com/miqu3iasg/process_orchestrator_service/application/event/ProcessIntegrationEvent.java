package com.miqu3iasg.process_orchestrator_service.application.event;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.miqu3iasg.process_orchestrator_service.domain.model.ProcessStep;
import com.miqu3iasg.process_orchestrator_service.domain.model.ProcessType;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;


@JsonTypeInfo(
	use = JsonTypeInfo.Id.NAME,
	include = JsonTypeInfo.As.PROPERTY,
	property = "@type"
)
@JsonSubTypes({
	@JsonSubTypes.Type(value = ProcessIntegrationEvent.ProcessStarted.class, name = "process_started"),
	@JsonSubTypes.Type(value = ProcessIntegrationEvent.StepAdvanced.class, name = "step_advanced"),
	@JsonSubTypes.Type(value = ProcessIntegrationEvent.ProcessFailed.class, name = "process_failed"),
	@JsonSubTypes.Type(value = ProcessIntegrationEvent.ProcessCompleted.class, name = "process_completed"),
	@JsonSubTypes.Type(value = ProcessIntegrationEvent.ProcessCancelled.class, name = "process_cancelled"),
	@JsonSubTypes.Type(value = ProcessIntegrationEvent.ProcessPaused.class, name = "process_paused"),
	@JsonSubTypes.Type(value = ProcessIntegrationEvent.ProcessResumed.class, name = "process_resumed"),
	@JsonSubTypes.Type(value = ProcessIntegrationEvent.RetryScheduled.class, name = "retry_scheduled")
})
public sealed interface ProcessIntegrationEvent permits
	ProcessIntegrationEvent.ProcessStarted,
	ProcessIntegrationEvent.StepAdvanced,
	ProcessIntegrationEvent.ProcessCompleted,
	ProcessIntegrationEvent.ProcessFailed,
	ProcessIntegrationEvent.ProcessCancelled,
	ProcessIntegrationEvent.ProcessPaused,
	ProcessIntegrationEvent.ProcessResumed,
	ProcessIntegrationEvent.RetryScheduled {

	UUID processId ();

	ProcessType processType ();

	Instant occurredAt ();

	String correlationId ();

	record ProcessStarted(
		UUID processId,
		ProcessType processType,
		Instant occurredAt,
		String correlationId
	) implements ProcessIntegrationEvent {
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
	) implements ProcessIntegrationEvent {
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
	) implements ProcessIntegrationEvent {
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
	) implements ProcessIntegrationEvent {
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
	) implements ProcessIntegrationEvent {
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
	) implements ProcessIntegrationEvent {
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
	) implements ProcessIntegrationEvent {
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
	) implements ProcessIntegrationEvent {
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