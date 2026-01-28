package com.miqu3iasg.process_orchestrator_service.application.service;

import com.miqu3iasg.process_orchestrator_service.application.command.GetProcessCommand;
import com.miqu3iasg.process_orchestrator_service.application.exception.ProcessNotFoundException;
import com.miqu3iasg.process_orchestrator_service.application.port.in.GetProcessUseCase;
import com.miqu3iasg.process_orchestrator_service.application.port.out.persistence.ProcessRepositoryPort;
import com.miqu3iasg.process_orchestrator_service.domain.model.OnboardingProcess;
import com.miqu3iasg.process_orchestrator_service.domain.model.ProcessSnapshot;
import org.springframework.stereotype.Service;

@Service
public class GetProcessService implements GetProcessUseCase {
	private final ProcessRepositoryPort processRepositoryPort;

	public GetProcessService (ProcessRepositoryPort processRepositoryPort) {
		this.processRepositoryPort = processRepositoryPort;
	}

	@Override
	public ProcessSnapshot getProcess (GetProcessCommand command) {
		return processRepositoryPort
			.findById(command.processId())
			.map(OnboardingProcess::snapshot)
			.orElseThrow(() -> new ProcessNotFoundException("Process not found with id:", command.processId()));
	}
}