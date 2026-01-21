package com.miqu3iasg.process_orchestrator_service.domain.process.event;

import com.miqu3iasg.process_orchestrator_service.domain.process.ProcessStep;

import java.time.Instant;

public record StepAdvanced(ProcessStep step, Instant instant) implements ProcessEvent {
	@Override
	public Instant occurredAt () {
		return null;
	}
}