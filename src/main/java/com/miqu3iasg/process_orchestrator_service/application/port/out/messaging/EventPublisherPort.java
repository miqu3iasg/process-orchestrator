package com.miqu3iasg.process_orchestrator_service.application.port.out.messaging;

import com.miqu3iasg.process_orchestrator_service.domain.event.ProcessEvent;

import java.util.List;

public interface EventPublisherPort {
	void publish (ProcessEvent event);

	void publishAll (List<ProcessEvent> events);
}