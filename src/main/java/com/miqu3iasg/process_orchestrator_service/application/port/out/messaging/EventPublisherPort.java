package com.miqu3iasg.process_orchestrator_service.application.port.out.messaging;

import com.miqu3iasg.process_orchestrator_service.application.event.ProcessDomainEvent;

import java.util.List;

public interface EventPublisherPort {
	void publish (ProcessDomainEvent event);

	void publishAll (List<ProcessDomainEvent> events);
}