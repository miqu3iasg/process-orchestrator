package com.miqu3iasg.process_orchestrator_service.application.mapper;

import com.miqu3iasg.process_orchestrator_service.application.event.ProcessDomainEvent;
import com.miqu3iasg.process_orchestrator_service.domain.event.ProcessEvent;
import com.miqu3iasg.process_orchestrator_service.domain.model.ProcessType;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class ProcessEventMapper {

	public ProcessDomainEvent toIntegrationEvent (
		ProcessEvent event,
		UUID processId,
		ProcessType processType,
		String correlationId
	) {
		return switch (event) {
			case ProcessEvent.ProcessStarted e ->
				new ProcessDomainEvent.OnboardingStarted(
					processId,
					processType,
					e.occurredAt(),
					correlationId
				);

			case ProcessEvent.StepAdvanced e -> new ProcessDomainEvent.StepCompleted(
				processId,
				processType,
				e.step().previous().orElse(e.step()), // completed step
				e.step(), // next step
				e.occurredAt(),
				correlationId
			);

			case ProcessEvent.ProcessCompleted e ->
				new ProcessDomainEvent.ProcessFinished(
					processId,
					processType,
					e.occurredAt(),
					correlationId
				);

			case ProcessEvent.ProcessFailed e ->
				new ProcessDomainEvent.ProcessFailedEvent(
					processId,
					processType,
					e.reason(),
					e.retryCount(),
					false,
					e.occurredAt(),
					correlationId
				);

			case ProcessEvent.ProcessCancelled e ->
				new ProcessDomainEvent.ProcessCancelledEvent(
					processId,
					processType,
					e.reason(),
					e.occurredAt(),
					correlationId
				);

			case ProcessEvent.ProcessPaused e ->
				new ProcessDomainEvent.ProcessPausedEvent(
					processId,
					processType,
					e.reason(),
					e.occurredAt(),
					correlationId
				);

			case ProcessEvent.ProcessResumed e ->
				new ProcessDomainEvent.ProcessResumedEvent(
					processId,
					processType,
					e.occurredAt(),
					correlationId
				);

			case ProcessEvent.RetryScheduled e ->
				new ProcessDomainEvent.ProcessFailedEvent(
					processId,
					processType,
					e.reason(),
					e.attemptNumber(),
					true, // canRetry is true for scheduled retries
					e.occurredAt(),
					correlationId
				);

			default ->
				throw new IllegalArgumentException("Unknown event type: " + event.getClass().getName());
		};
	}
}