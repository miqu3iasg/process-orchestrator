package com.miqu3iasg.process_orchestrator_service.domain.process.event;

import com.miqu3iasg.process_orchestrator_service.domain.process.ProcessStep;

import java.time.Instant;

public sealed interface ProcessEvent permits ProcessStarted, StepAdvanced, ProcessFailed, ProcessCompleted {

	Instant occurredAt ();

	static ProcessEvent started () {
		return new ProcessStarted(Instant.now());
	}

	static ProcessEvent stepAdvanced (ProcessStep step) {
		return new StepAdvanced(step, Instant.now());
	}

	static ProcessEvent failed (String reason) {
		return new ProcessFailed(reason, Instant.now());
	}

	static ProcessEvent completed () {
		return new ProcessCompleted(Instant.now());
	}

}