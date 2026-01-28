package com.miqu3iasg.process_orchestrator_service.application.service;

import com.miqu3iasg.process_orchestrator_service.application.command.CancelProcessCommand;
import com.miqu3iasg.process_orchestrator_service.application.mapper.ProcessEventMapper;
import com.miqu3iasg.process_orchestrator_service.application.port.in.CancelProcessUseCase;
import com.miqu3iasg.process_orchestrator_service.application.port.out.messaging.EventPublisherPort;
import com.miqu3iasg.process_orchestrator_service.application.port.out.persistence.ProcessRepositoryPort;
import com.miqu3iasg.process_orchestrator_service.domain.model.OnboardingProcess;
import com.miqu3iasg.process_orchestrator_service.domain.model.ProcessSnapshot;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CancelProcessService extends ProcessApplicationServiceSupport implements CancelProcessUseCase {
	public CancelProcessService (
		ProcessRepositoryPort processRepositoryPort,
		EventPublisherPort eventPublisherPort,
		ProcessEventMapper processEventMapper
	) {
		super(processRepositoryPort, eventPublisherPort, processEventMapper);
	}

	@Override
	@Transactional
	public ProcessSnapshot cancelProcess (CancelProcessCommand command) {
		OnboardingProcess process = loadProcess(command.processId());

		process.cancel(command.reason());

		return saveAndPublish(process);
	}
}