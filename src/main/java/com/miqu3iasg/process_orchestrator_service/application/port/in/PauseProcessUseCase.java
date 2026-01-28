package com.miqu3iasg.process_orchestrator_service.application.port.in;

import com.miqu3iasg.process_orchestrator_service.application.command.PauseProcessCommand;
import com.miqu3iasg.process_orchestrator_service.domain.model.ProcessSnapshot;

public interface PauseProcessUseCase {
	ProcessSnapshot pauseProcess (PauseProcessCommand command);
}