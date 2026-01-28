package com.miqu3iasg.process_orchestrator_service.application.port.in;

import com.miqu3iasg.process_orchestrator_service.application.command.StartOnboardingCommand;
import com.miqu3iasg.process_orchestrator_service.domain.model.ProcessSnapshot;

public interface StartOnboardingUseCase {
	ProcessSnapshot startOnboarding (StartOnboardingCommand command);
}