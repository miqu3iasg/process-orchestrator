package com.miqu3iasg.process_orchestrator_service.application.event;

import com.miqu3iasg.process_orchestrator_service.domain.model.ProcessStep;
import com.miqu3iasg.process_orchestrator_service.domain.model.ProcessType;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public sealed interface ProcessDomainEvent permits
	ProcessDomainEvent.OnboardingStarted,
	ProcessDomainEvent.StepCompleted,
	ProcessDomainEvent.ProcessFinished,
	ProcessDomainEvent.ProcessFailedEvent,
	ProcessDomainEvent.ProcessCancelledEvent,
	ProcessDomainEvent.ProcessPausedEvent,
	ProcessDomainEvent.ProcessResumedEvent {

	UUID processId ();

	ProcessType processType ();

	Instant occurredAt ();

	String correlationId ();

	record OnboardingStarted(
		UUID processId,
		ProcessType processType,
		Instant occurredAt,
		String correlationId
	) implements ProcessDomainEvent {
		public OnboardingStarted {
			Objects.requireNonNull(processId);
			Objects.requireNonNull(processType);
			Objects.requireNonNull(occurredAt);
			Objects.requireNonNull(correlationId);
		}
	}

	record StepCompleted(
		UUID processId,
		ProcessType processType,
		ProcessStep completedStep,
		ProcessStep nextStep,
		Instant occurredAt,
		String correlationId
	) implements ProcessDomainEvent {
		public StepCompleted {
			Objects.requireNonNull(processId);
			Objects.requireNonNull(processType);
			Objects.requireNonNull(completedStep);
			Objects.requireNonNull(nextStep);
			Objects.requireNonNull(occurredAt);
			Objects.requireNonNull(correlationId);
		}
	}

	record ProcessFinished(
		UUID processId,
		ProcessType processType,
		Instant occurredAt,
		String correlationId
	) implements ProcessDomainEvent {
		public ProcessFinished {
			Objects.requireNonNull(processId);
			Objects.requireNonNull(processType);
			Objects.requireNonNull(occurredAt);
			Objects.requireNonNull(correlationId);
		}
	}

	record ProcessFailedEvent(
		UUID processId,
		ProcessType processType,
		String reason,
		int retryCount,
		boolean canRetry,
		Instant occurredAt,
		String correlationId
	) implements ProcessDomainEvent {
		public ProcessFailedEvent {
			Objects.requireNonNull(processId);
			Objects.requireNonNull(processType);
			Objects.requireNonNull(reason);
			Objects.requireNonNull(occurredAt);
			Objects.requireNonNull(correlationId);
		}
	}

	record ProcessCancelledEvent(
		UUID processId,
		ProcessType processType,
		String reason,
		Instant occurredAt,
		String correlationId
	) implements ProcessDomainEvent {
		public ProcessCancelledEvent {
			Objects.requireNonNull(processId);
			Objects.requireNonNull(processType);
			Objects.requireNonNull(reason);
			Objects.requireNonNull(occurredAt);
			Objects.requireNonNull(correlationId);
		}
	}

	record ProcessPausedEvent(
		UUID processId,
		ProcessType processType,
		String reason,
		Instant occurredAt,
		String correlationId
	) implements ProcessDomainEvent {
		public ProcessPausedEvent {
			Objects.requireNonNull(processId);
			Objects.requireNonNull(processType);
			Objects.requireNonNull(reason);
			Objects.requireNonNull(occurredAt);
			Objects.requireNonNull(correlationId);
		}
	}

	record ProcessResumedEvent(
		UUID processId,
		ProcessType processType,
		Instant occurredAt,
		String correlationId
	) implements ProcessDomainEvent {
		public ProcessResumedEvent {
			Objects.requireNonNull(processId);
			Objects.requireNonNull(processType);
			Objects.requireNonNull(occurredAt);
			Objects.requireNonNull(correlationId);
		}
	}
}