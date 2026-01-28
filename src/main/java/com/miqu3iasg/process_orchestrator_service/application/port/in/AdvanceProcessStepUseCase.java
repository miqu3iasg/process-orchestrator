package com.miqu3iasg.process_orchestrator_service.application.port.in;

import com.miqu3iasg.process_orchestrator_service.application.command.AdvanceProcessStepCommand;
import com.miqu3iasg.process_orchestrator_service.domain.model.ProcessSnapshot;

public interface AdvanceProcessStepUseCase {
	ProcessSnapshot advanceProcessStep (AdvanceProcessStepCommand command);
}