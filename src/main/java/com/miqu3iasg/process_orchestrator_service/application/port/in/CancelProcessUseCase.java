package com.miqu3iasg.process_orchestrator_service.application.port.in;

import com.miqu3iasg.process_orchestrator_service.application.command.CancelProcessCommand;
import com.miqu3iasg.process_orchestrator_service.domain.model.ProcessSnapshot;

public interface CancelProcessUseCase {
	ProcessSnapshot cancelProcess (CancelProcessCommand command);
}