package com.miqu3iasg.process_orchestrator_service.application.command;

import com.miqu3iasg.process_orchestrator_service.domain.model.ProcessStep;

import java.util.Objects;
import java.util.UUID;

public record AdvanceProcessStepCommand(
	UUID processId,
	String correlationId,
	ProcessStep targetStep
) {
	public AdvanceProcessStepCommand {
		Objects.requireNonNull(processId);
		Objects.requireNonNull(correlationId);

		if (correlationId.trim().isEmpty()) {
			throw new IllegalArgumentException("correlationId cannot be empty");
		}
	}
}