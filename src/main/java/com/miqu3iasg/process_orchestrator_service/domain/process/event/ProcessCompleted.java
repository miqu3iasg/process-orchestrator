package com.miqu3iasg.process_orchestrator_service.domain.process.event;

import java.time.Instant;

public record ProcessCompleted(Instant instant) implements ProcessEvent {
	@Override
	public Instant occurredAt () {
		return null;
	}
}