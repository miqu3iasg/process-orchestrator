package com.miqu3iasg.process_orchestrator_service.application.service;

import com.miqu3iasg.process_orchestrator_service.application.mapper.ProcessEventMapper;
import com.miqu3iasg.process_orchestrator_service.application.port.out.messaging.EventPublisherPort;
import com.miqu3iasg.process_orchestrator_service.application.port.out.persistence.ProcessRepositoryPort;
import com.miqu3iasg.process_orchestrator_service.domain.event.ProcessEvent;
import com.miqu3iasg.process_orchestrator_service.domain.model.OnboardingProcess;
import com.miqu3iasg.process_orchestrator_service.domain.model.ProcessSnapshot;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public abstract class ProcessApplicationServiceSupport {
	protected final ProcessRepositoryPort processRepositoryPort;
	protected final EventPublisherPort eventPublisherPort;
	protected final ProcessEventMapper eventMapper;

	protected ProcessApplicationServiceSupport (
		ProcessRepositoryPort processRepositoryPort,
		EventPublisherPort eventPublisherPort,
		ProcessEventMapper eventMapper
	) {
		this.processRepositoryPort = processRepositoryPort;
		this.eventPublisherPort = eventPublisherPort;
		this.eventMapper = eventMapper;
	}

	protected OnboardingProcess loadProcess (UUID processId) {
		return processRepositoryPort
			.findById(processId)
			.orElseThrow(() -> new IllegalArgumentException("Process not found with id: " + processId));
	}

	protected ProcessSnapshot saveAndPublish (OnboardingProcess process) {
		List<ProcessEvent> uncommittedEvents = process.getUncommittedEvents();

		OnboardingProcess savedProcess = processRepositoryPort.save(process);

		savedProcess.markEventsAsCommitted();

		publishEvents(uncommittedEvents, savedProcess);

		return savedProcess.snapshot();
	}

	protected void publishEvents (List<ProcessEvent> events, OnboardingProcess process) {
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