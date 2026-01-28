package com.miqu3iasg.process_orchestrator_service.application.service;

import com.miqu3iasg.process_orchestrator_service.application.command.StartOnboardingCommand;
import com.miqu3iasg.process_orchestrator_service.application.mapper.ProcessEventMapper;
import com.miqu3iasg.process_orchestrator_service.application.port.in.StartOnboardingUseCase;
import com.miqu3iasg.process_orchestrator_service.application.port.out.messaging.EventPublisherPort;
import com.miqu3iasg.process_orchestrator_service.application.port.out.persistence.ProcessRepositoryPort;
import com.miqu3iasg.process_orchestrator_service.domain.model.OnboardingProcess;
import com.miqu3iasg.process_orchestrator_service.domain.model.ProcessSnapshot;
import com.miqu3iasg.process_orchestrator_service.domain.model.ProcessType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StartOnboardingService extends ProcessApplicationServiceSupport implements StartOnboardingUseCase {

	public StartOnboardingService (
		ProcessRepositoryPort processRepositoryPort,
		EventPublisherPort eventPublisherPort,
		ProcessEventMapper processEventMapper
	) {
		super(processRepositoryPort, eventPublisherPort, processEventMapper);
	}

	@Override
	@Transactional
	public ProcessSnapshot startOnboarding (StartOnboardingCommand command) {
		OnboardingProcess process = OnboardingProcess.builder()
			.processType(ProcessType.CUSTOMER_ONBOARDING)
			.maxRetries(command.maxRetries())
			.maxProcessDurationInSeconds(command.maxProcessDurationInSeconds())
			.correlationId(command.correlationId())
			.build();

		return saveAndPublish(process);
	}
}