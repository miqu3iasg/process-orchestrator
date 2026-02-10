package com.miqu3iasg.process_orchestrator_service.application.port.in;

import com.miqu3iasg.process_orchestrator_service.application.command.GetProcessQuery;
import com.miqu3iasg.process_orchestrator_service.domain.model.ProcessSnapshot;

public interface GetProcessUseCase {
	ProcessSnapshot getProcess (GetProcessQuery query);
}