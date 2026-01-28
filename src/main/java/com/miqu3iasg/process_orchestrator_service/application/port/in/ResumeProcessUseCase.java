package com.miqu3iasg.process_orchestrator_service.application.port.in;

import com.miqu3iasg.process_orchestrator_service.application.command.ResumeProcessCommand;
import com.miqu3iasg.process_orchestrator_service.domain.model.ProcessSnapshot;

public interface ResumeProcessUseCase {
	ProcessSnapshot resumeProcess (ResumeProcessCommand command);
}