package com.miqu3iasg.process_orchestrator_service.application.mapper;

import com.miqu3iasg.process_orchestrator_service.domain.event.ProcessEvent;
import com.miqu3iasg.process_orchestrator_service.application.event.ProcessIntegrationEvent;

public final class ProcessEventMapper {

	private ProcessEventMapper () {
		throw new UnsupportedOperationException("Utility class cannot be instantiated");
	}

	public static ProcessIntegrationEvent toIntegrationEvent (ProcessEvent domainEvent) {
		return switch (domainEvent) {
			case ProcessEvent.ProcessStarted event ->
				new ProcessIntegrationEvent.ProcessStarted(
					event.processId(),
					event.processType(),
					event.occurredAt(),
					event.correlationId()
				);

			case ProcessEvent.StepAdvanced event ->
				new ProcessIntegrationEvent.StepAdvanced(
					event.processId(),
					event.processType(),
					event.completedStep(),
					event.nextStep(),
					event.occurredAt(),
					event.correlationId()
				);

			case ProcessEvent.ProcessCompleted event ->
				new ProcessIntegrationEvent.ProcessCompleted(
					event.processId(),
					event.processType(),
					event.occurredAt(),
					event.correlationId()
				);

			case ProcessEvent.ProcessFailed event ->
				new ProcessIntegrationEvent.ProcessFailed(
					event.processId(),
					event.processType(),
					event.reason(),
					event.retryCount(),
					event.canRetry(),
					event.occurredAt(),
					event.correlationId()
				);

			case ProcessEvent.ProcessCancelled event ->
				new ProcessIntegrationEvent.ProcessCancelled(
					event.processId(),
					event.processType(),
					event.reason(),
					event.occurredAt(),
					event.correlationId()
				);

			case ProcessEvent.ProcessPaused event ->
				new ProcessIntegrationEvent.ProcessPaused(
					event.processId(),
					event.processType(),
					event.reason(),
					event.occurredAt(),
					event.correlationId()
				);

			case ProcessEvent.ProcessResumed event ->
				new ProcessIntegrationEvent.ProcessResumed(
					event.processId(),
					event.processType(),
					event.occurredAt(),
					event.correlationId()
				);

			case ProcessEvent.RetryScheduled event ->
				new ProcessIntegrationEvent.RetryScheduled(
					event.processId(),
					event.processType(),
					event.correlationId(),
					event.reason(),
					event.attemptNumber(),
					event.occurredAt()
				);
		};
	}

	public static ProcessEvent toDomainEvent (ProcessIntegrationEvent integrationEvent) {
		return switch (integrationEvent) {
			case ProcessIntegrationEvent.ProcessStarted event ->
				new ProcessEvent.ProcessStarted(
					event.processId(),
					event.processType(),
					event.occurredAt(),
					event.correlationId()
				);

			case ProcessIntegrationEvent.StepAdvanced event ->
				new ProcessEvent.StepAdvanced(
					event.processId(),
					event.processType(),
					event.completedStep(),
					event.nextStep(),
					event.occurredAt(),
					event.correlationId()
				);

			case ProcessIntegrationEvent.ProcessCompleted event ->
				new ProcessEvent.ProcessCompleted(
					event.processId(),
					event.processType(),
					event.occurredAt(),
					event.correlationId()
				);

			case ProcessIntegrationEvent.ProcessFailed event ->
				new ProcessEvent.ProcessFailed(
					event.processId(),
					event.processType(),
					event.reason(),
					event.retryCount(),
					event.canRetry(),
					event.occurredAt(),
					event.correlationId()
				);

			case ProcessIntegrationEvent.ProcessCancelled event ->
				new ProcessEvent.ProcessCancelled(
					event.processId(),
					event.processType(),
					event.reason(),
					event.occurredAt(),
					event.correlationId()
				);

			case ProcessIntegrationEvent.ProcessPaused event ->
				new ProcessEvent.ProcessPaused(
					event.processId(),
					event.processType(),
					event.reason(),
					event.occurredAt(),
					event.correlationId()
				);

			case ProcessIntegrationEvent.ProcessResumed event ->
				new ProcessEvent.ProcessResumed(
					event.processId(),
					event.processType(),
					event.occurredAt(),
					event.correlationId()
				);

			case ProcessIntegrationEvent.RetryScheduled event ->
				new ProcessEvent.RetryScheduled(
					event.processId(),
					event.processType(),
					event.correlationId(),
					event.reason(),
					event.attemptNumber(),
					event.occurredAt()
				);
		};
	}
}