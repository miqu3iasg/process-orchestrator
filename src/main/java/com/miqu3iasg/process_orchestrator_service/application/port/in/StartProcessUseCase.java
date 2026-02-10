package com.miqu3iasg.process_orchestrator_service.application.port.in;

import com.miqu3iasg.process_orchestrator_service.application.command.StartProcessCommand;
import com.miqu3iasg.process_orchestrator_service.domain.model.ProcessSnapshot;

public interface StartProcessUseCase {
	ProcessSnapshot startProcess (StartProcessCommand command);
}