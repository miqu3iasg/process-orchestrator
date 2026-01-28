package com.miqu3iasg.process_orchestrator_service.application.service;

import com.miqu3iasg.process_orchestrator_service.application.command.ResumeProcessCommand;
import com.miqu3iasg.process_orchestrator_service.application.mapper.ProcessEventMapper;
import com.miqu3iasg.process_orchestrator_service.application.port.in.ResumeProcessUseCase;
import com.miqu3iasg.process_orchestrator_service.application.port.out.messaging.EventPublisherPort;
import com.miqu3iasg.process_orchestrator_service.application.port.out.persistence.ProcessRepositoryPort;
import com.miqu3iasg.process_orchestrator_service.domain.model.OnboardingProcess;
import com.miqu3iasg.process_orchestrator_service.domain.model.ProcessSnapshot;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ResumeProcessService extends ProcessApplicationServiceSupport implements ResumeProcessUseCase {
	public ResumeProcessService (
		ProcessRepositoryPort processRepositoryPort,
		EventPublisherPort eventPublisherPort,
		ProcessEventMapper processEventMapper
	) {
		super(processRepositoryPort, eventPublisherPort, processEventMapper);
	}

	@Override
	@Transactional
	public ProcessSnapshot resumeProcess (ResumeProcessCommand command) {
		OnboardingProcess process = loadProcess(command.processId());

		process.resume();

		return saveAndPublish(process);
	}
}