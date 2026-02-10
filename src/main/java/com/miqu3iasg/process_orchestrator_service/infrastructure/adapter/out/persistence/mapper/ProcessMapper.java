package com.miqu3iasg.process_orchestrator_service.infrastructure.adapter.out.persistence.mapper;

import com.miqu3iasg.process_orchestrator_service.domain.model.Process;
import com.miqu3iasg.process_orchestrator_service.infrastructure.adapter.out.persistence.entity.ProcessPersistenceEntity;
import org.springframework.stereotype.Component;

// TODO: Fix this mapper
@Component
public class ProcessPersistenceEntityMapper {

	public Process toDomain (ProcessPersistenceEntity processPersistenceEntity) {
		return Process.rehydrate(
			processPersistenceEntity.getProcessId(),
			processPersistenceEntity.getProcessType(),
			processPersistenceEntity.getCorrelationId(),
			processPersistenceEntity.getCreatedAt(),
			processPersistenceEntity.getProcessState(),
			processPersistenceEntity.getCurrentStep(),
			processPersistenceEntity.getStateChangedAt(),
			processPersistenceEntity.getUpdatedAt(),
			processPersistenceEntity.getRetryCount(),
			processPersistenceEntity.getMaxRetries(),
			processPersistenceEntity.getMaxProcessDurationInSeconds(),
			processPersistenceEntity.isPaused(),
			processPersistenceEntity.getEvents()
		);
	}

	public ProcessPersistenceEntity toPersistenceEntity (Process process) {
		return new ProcessPersistenceEntity(
			process.getProcessId(),
			process.getProcessType(),
			process.getProcessState(),
			process.getCurrentStep(),
			process.getStateChangedAt(),
			process.getRetryCount(),
			process.getMaxRetries(),
			process.getMaxProcessDurationInSeconds(),
			process.getEvents(),
			process.getUncommittedEvents(),
			process.getCorrelationId(),
			process.isPaused(),
			null,
			process.getCreatedAt(),
			process.getUpdatedAt()
		);
	}
}