package com.miqu3iasg.process_orchestrator_service.domain.event;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.miqu3iasg.process_orchestrator_service.domain.model.ProcessStep;

import java.time.Instant;
import java.util.Objects;

@JsonTypeInfo(
	use = JsonTypeInfo.Id.NAME,
	include = JsonTypeInfo.As.PROPERTY,
	property = "@type"
)
@JsonSubTypes({
	@JsonSubTypes.Type(value = ProcessEvent.ProcessStarted.class, name = "process_started"),
	@JsonSubTypes.Type(value = ProcessEvent.StepAdvanced.class, name = "step_advanced"),
	@JsonSubTypes.Type(value = ProcessEvent.ProcessFailed.class, name = "process_failed"),
	@JsonSubTypes.Type(value = ProcessEvent.ProcessCompleted.class, name = "process_completed"),
	@JsonSubTypes.Type(value = ProcessEvent.ProcessCancelled.class, name = "process_cancelled"),
	@JsonSubTypes.Type(value = ProcessEvent.ProcessPaused.class, name = "process_paused"),
	@JsonSubTypes.Type(value = ProcessEvent.ProcessResumed.class, name = "process_resumed"),
	@JsonSubTypes.Type(value = ProcessEvent.RetryScheduled.class, name = "retry_scheduled")
})
public sealed interface ProcessEvent permits
	ProcessEvent.ProcessCancelled,
	ProcessEvent.ProcessCompleted,
	ProcessEvent.ProcessFailed,
	ProcessEvent.ProcessPaused,
	ProcessEvent.ProcessResumed,
	ProcessEvent.ProcessStarted,
	ProcessEvent.RetryScheduled,
	ProcessEvent.StepAdvanced {

	Instant occurredAt ();

	static ProcessEvent started (Instant occurredAt) {
		return new ProcessStarted(occurredAt);
	}

	static ProcessEvent stepAdvanced (ProcessStep step) {
		Objects.requireNonNull(step, "Step cannot be null");
		return new StepAdvanced(step, Instant.now());
	}

	static ProcessEvent failed (String reason) {
		Objects.requireNonNull(reason, "Failure reason cannot be null");

		if (reason.trim().isEmpty()) {
			throw new IllegalArgumentException("Failure reason cannot be empty");
		}

		return new ProcessFailed(reason, 0, Instant.now());
	}

	static ProcessEvent completed () {
		return new ProcessCompleted(Instant.now());
	}

	static ProcessEvent cancelled (String reason) {
		Objects.requireNonNull(reason, "Cancellation reason cannot be null");

		if (reason.trim().isEmpty()) {
			throw new IllegalArgumentException("Cancellation reason cannot be empty");
		}

		return new ProcessCancelled(reason, Instant.now());
	}

	static ProcessEvent paused (String reason) {
		Objects.requireNonNull(reason, "Pause reason cannot be null");
		return new ProcessPaused(reason, Instant.now());
	}

	static ProcessEvent resumed () {
		return new ProcessResumed(Instant.now());
	}

	static ProcessEvent retryScheduled (String reason, int attemptNumber) {
		Objects.requireNonNull(reason, "Retry reason cannot be null");

		if (attemptNumber < 1) {
			throw new IllegalArgumentException("Attempt number must be positive");
		}

		return new RetryScheduled(reason, attemptNumber, Instant.now());
	}

	record ProcessStarted(Instant occurredAt) implements ProcessEvent {
		public ProcessStarted {
			Objects.requireNonNull(occurredAt, "Occurred timestamp cannot be null");
		}
	}

	record StepAdvanced(ProcessStep step,
	                    Instant occurredAt) implements ProcessEvent {
		public StepAdvanced {
			Objects.requireNonNull(step, "Step cannot be null");
			Objects.requireNonNull(occurredAt, "Occurred timestamp cannot be null");
		}
	}

	record ProcessFailed(
		String reason,
		int retryCount,
		Instant occurredAt
	) implements ProcessEvent {
		public ProcessFailed {
			Objects.requireNonNull(reason, "Reason cannot be null");
			Objects.requireNonNull(occurredAt, "Occurred timestamp cannot be null");

			if (reason.trim().isEmpty()) {
				throw new IllegalArgumentException("Reason cannot be empty");
			}
		}
	}

	record ProcessCompleted(Instant occurredAt) implements ProcessEvent {
		public ProcessCompleted {
			Objects.requireNonNull(occurredAt, "Occurred timestamp cannot be null");
		}
	}

	record ProcessCancelled(String reason,
	                        Instant occurredAt) implements ProcessEvent {
		public ProcessCancelled {
			Objects.requireNonNull(reason, "Reason cannot be null");
			Objects.requireNonNull(occurredAt, "Occurred timestamp cannot be null");

			if (reason.trim().isEmpty()) {
				throw new IllegalArgumentException("Reason cannot be empty");
			}
		}
	}

	record ProcessPaused(
		String reason,
		Instant occurredAt
	) implements ProcessEvent {
		public ProcessPaused {
			Objects.requireNonNull(reason, "Reason cannot be null");
			Objects.requireNonNull(occurredAt, "Occurred timestamp cannot be null");
		}
	}

	record ProcessResumed(Instant occurredAt) implements ProcessEvent {
		public ProcessResumed {
			Objects.requireNonNull(occurredAt, "Occurred timestamp cannot be null");
		}
	}

	record RetryScheduled(
		String reason,
		int attemptNumber,
		Instant occurredAt
	) implements ProcessEvent {
		public RetryScheduled {
			Objects.requireNonNull(reason, "Reason cannot be null");
			Objects.requireNonNull(occurredAt, "Occurred timestamp cannot be null");

			if (attemptNumber < 1) {
				throw new IllegalArgumentException("Attempt number must be positive");
			}
		}
	}
}