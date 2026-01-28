package com.miqu3iasg.process_orchestrator_service.application.service;

import com.miqu3iasg.process_orchestrator_service.application.command.AdvanceProcessStepCommand;
import com.miqu3iasg.process_orchestrator_service.application.mapper.ProcessEventMapper;
import com.miqu3iasg.process_orchestrator_service.application.port.in.AdvanceProcessStepUseCase;
import com.miqu3iasg.process_orchestrator_service.application.port.out.messaging.EventPublisherPort;
import com.miqu3iasg.process_orchestrator_service.application.port.out.persistence.ProcessRepositoryPort;
import com.miqu3iasg.process_orchestrator_service.domain.model.OnboardingProcess;
import com.miqu3iasg.process_orchestrator_service.domain.model.ProcessSnapshot;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdvanceProcessStepService extends ProcessApplicationServiceSupport implements AdvanceProcessStepUseCase {

	public AdvanceProcessStepService (
		ProcessRepositoryPort processRepositoryPort,
		EventPublisherPort eventPublisherPort,
		ProcessEventMapper eventMapper
	) {
		super(processRepositoryPort, eventPublisherPort, eventMapper);
	}

	@Override
	@Transactional
	public ProcessSnapshot advanceProcessStep (AdvanceProcessStepCommand command) {
		OnboardingProcess process = loadProcess(command.processId());

		process.advanceStep();

		return saveAndPublish(process);
	}
}