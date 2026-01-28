package com.miqu3iasg.process_orchestrator_service.application.service;

import com.miqu3iasg.process_orchestrator_service.application.command.StartOnboardingCommand;
import com.miqu3iasg.process_orchestrator_service.application.mapper.ProcessEventMapper;
import com.miqu3iasg.process_orchestrator_service.application.port.in.StartOnboardingUseCase;
import com.miqu3iasg.process_orchestrator_service.application.port.out.messaging.EventPublisherPort;
import com.miqu3iasg.process_orchestrator_service.application.port.out.persistence.ProcessRepositoryPort;
import com.miqu3iasg.process_orchestrator_service.domain.event.ProcessEvent;
import com.miqu3iasg.process_orchestrator_service.domain.model.OnboardingProcess;
import com.miqu3iasg.process_orchestrator_service.domain.model.ProcessSnapshot;
import com.miqu3iasg.process_orchestrator_service.domain.model.ProcessType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class StartOnboardingService implements StartOnboardingUseCase {
	private final ProcessRepositoryPort processRepositoryPort;
	private final EventPublisherPort eventPublisherPort;
	private final ProcessEventMapper eventMapper;

	public StartOnboardingService (
		ProcessRepositoryPort processRepositoryPort,
		EventPublisherPort eventPublisherPort,
		ProcessEventMapper processEventMapper
	) {
		this.processRepositoryPort = processRepositoryPort;
		this.eventPublisherPort = eventPublisherPort;
		this.eventMapper = processEventMapper;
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

		List<ProcessEvent> uncommittedEvents = process.getUncommittedEvents();

		OnboardingProcess savedProcess = processRepositoryPort.save(process);

		savedProcess.markEventsAsCommitted();

		publishEvents(uncommittedEvents, savedProcess);

		return savedProcess.snapshot();
	}

	private void publishEvents (List<ProcessEvent> events, OnboardingProcess process) {
		events.stream()
			.map(event -> eventMapper.toIntegrationEvent(
				event,
				process.getProcessId(),
				process.getProcessType(),
				process.getCorrelationId()
			))
			.forEach(eventPublisherPort::publish);
	}
}