package com.miqu3iasg.process_orchestrator_service.infrastructure.adapter.out.persistence.mapper;

import com.miqu3iasg.process_orchestrator_service.application.event.ProcessIntegrationEvent;
import com.miqu3iasg.process_orchestrator_service.application.mapper.ProcessEventMapper;
import com.miqu3iasg.process_orchestrator_service.domain.event.ProcessEvent;
import com.miqu3iasg.process_orchestrator_service.domain.model.Process;
import com.miqu3iasg.process_orchestrator_service.infrastructure.adapter.out.persistence.entity.ProcessPersistenceEntity;

import java.util.List;

public class ProcessMapper {

	private ProcessMapper () {
		throw new UnsupportedOperationException("Utility class");
	}

	public static ProcessPersistenceEntity toPersistenceEntity (Process process) {
		if (process == null) {
			throw new IllegalArgumentException("Process cannot be null");
		}

		return new ProcessPersistenceEntity(
			process.getProcessId(),
			process.getProcessType(),
			process.getProcessState(),
			process.getCurrentStep(),
			process.getStateChangedAt(),
			process.getRetryCount(),
			process.getMaxRetries(),
			process.getMaxProcessDurationInSeconds(),
			toIntegrationEvents(process.getEvents()),
			toIntegrationEvents(process.getPendingEvents()),
			process.getCorrelationId(),
			process.isPaused(),
			null,
			process.getCreatedAt(),
			process.getUpdatedAt()
		);
	}

	public static Process toDomainEntity (ProcessPersistenceEntity entity) {
		if (entity == null) {
			throw new IllegalArgumentException("ProcessPersistenceEntity cannot be null");
		}

		return Process.rehydrate(
			entity.getProcessId(),
			entity.getProcessType(),
			entity.getCorrelationId(),
			entity.getCreatedAt(),
			entity.getMaxRetries(),
			entity.getMaxProcessDurationInSeconds(),
			entity.getProcessState(),
			entity.getCurrentStep(),
			entity.getStateChangedAt(),
			entity.getUpdatedAt(),
			entity.getRetryCount(),
			entity.isPaused(),
			toDomainEvents(entity.getEvents())
		);
	}

	public static void updatePersistenceEntity (Process process, ProcessPersistenceEntity entity) {
		if (process == null) {
			throw new IllegalArgumentException("Process cannot be null");
		}

		if (entity == null) {
			throw new IllegalArgumentException("ProcessPersistenceEntity cannot be null");
		}

		entity.setProcessState(process.getProcessState());
		entity.setCurrentStep(process.getCurrentStep());
		entity.setStateChangedAt(process.getStateChangedAt());
		entity.setRetryCount(process.getRetryCount());
		entity.setPaused(process.isPaused());
		entity.setUpdatedAt(process.getUpdatedAt());
		entity.setEvents(toIntegrationEvents(process.getEvents()));
		entity.setUncommittedEvents(toIntegrationEvents(process.getPendingEvents()));
	}

	private static List<ProcessIntegrationEvent> toIntegrationEvents (List<ProcessEvent> events) {
		return events.stream()
			.map(ProcessEventMapper::toIntegrationEvent)
			.toList();
	}

	private static List<ProcessEvent> toDomainEvents (List<ProcessIntegrationEvent> events) {
		return events.stream()
			.map(ProcessEventMapper::toDomainEvent)
			.toList();
	}
}