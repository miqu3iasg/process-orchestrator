package com.miqu3iasg.process_orchestrator_service.application.port.in;

import com.miqu3iasg.process_orchestrator_service.application.command.CompleteProcessCommand;
import com.miqu3iasg.process_orchestrator_service.domain.model.ProcessSnapshot;

public interface CompleteProcessUseCase {
	ProcessSnapshot completeProcess (CompleteProcessCommand command);
}