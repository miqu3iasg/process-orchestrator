package com.miqu3iasg.process_orchestrator_service.application.service;

import com.miqu3iasg.process_orchestrator_service.application.command.FailProcessCommand;
import com.miqu3iasg.process_orchestrator_service.application.mapper.ProcessEventMapper;
import com.miqu3iasg.process_orchestrator_service.application.port.in.FailProcessUseCase;
import com.miqu3iasg.process_orchestrator_service.application.port.out.messaging.EventPublisherPort;
import com.miqu3iasg.process_orchestrator_service.application.port.out.persistence.ProcessRepositoryPort;
import com.miqu3iasg.process_orchestrator_service.domain.model.OnboardingProcess;
import com.miqu3iasg.process_orchestrator_service.domain.model.ProcessSnapshot;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FailProcessService extends ProcessApplicationServiceSupport implements FailProcessUseCase {
	public FailProcessService (
		ProcessRepositoryPort processRepositoryPort,
		EventPublisherPort eventPublisherPort,
		ProcessEventMapper processEventMapper
	) {
		super(processRepositoryPort, eventPublisherPort, processEventMapper);
	}

	@Override
	@Transactional
	public ProcessSnapshot failProcess (FailProcessCommand command) {
		OnboardingProcess process = loadProcess(command.processId());

		process.fail(command.reason());

		return saveAndPublish(process);
	}
}