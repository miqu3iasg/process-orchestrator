package com.miqu3iasg.process_orchestrator_service.infrastructure.adapter.out.messaging;

import com.miqu3iasg.process_orchestrator_service.application.event.ProcessDomainEvent;
import com.miqu3iasg.process_orchestrator_service.application.port.out.messaging.EventPublisherPort;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class EventPublisherAdapter implements EventPublisherPort {
	@Override
	public void publish (ProcessDomainEvent event) {

	}

	@Override
	public void publishAll (List<ProcessDomainEvent> events) {

	}
}