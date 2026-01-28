package com.miqu3iasg.process_orchestrator_service.infrastructure.adapter.out.persistence.mapper;

import com.miqu3iasg.process_orchestrator_service.domain.model.OnboardingProcess;
import com.miqu3iasg.process_orchestrator_service.infrastructure.adapter.out.persistence.entity.ProcessPersistenceEntity;
import org.springframework.stereotype.Component;

@Component
public class ProcessPersistenceEntityMapper {

	public OnboardingProcess toDomain (ProcessPersistenceEntity processPersistenceEntity) {
		return OnboardingProcess.rehydrate(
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

	public ProcessPersistenceEntity toPersistenceEntity (OnboardingProcess onboardingProcess) {
		return new ProcessPersistenceEntity(
			onboardingProcess.getProcessId(),
			onboardingProcess.getProcessType(),
			onboardingProcess.getProcessState(),
			onboardingProcess.getCurrentStep(),
			onboardingProcess.getStateChangedAt(),
			onboardingProcess.getRetryCount(),
			onboardingProcess.getMaxRetries(),
			onboardingProcess.getMaxProcessDurationInSeconds(),
			onboardingProcess.getEvents(),
			onboardingProcess.getUncommittedEvents(),
			onboardingProcess.getCorrelationId(),
			onboardingProcess.isPaused(),
			null,
			onboardingProcess.getCreatedAt(),
			onboardingProcess.getUpdatedAt()
		);
	}
}