package com.miqu3iasg.process_orchestrator_service.application.command;

import java.util.Objects;

public record StartOnboardingCommand(
	int maxRetries,
	long maxProcessDurationInSeconds,
	String correlationId
) {
	public StartOnboardingCommand {
		if (maxRetries < 0) {
			throw new IllegalArgumentException("maxRetries must be >= 0");
		}

		if (maxProcessDurationInSeconds <= 0) {
			throw new IllegalArgumentException("maxProcessDurationInSeconds must be > 0");
		}

		Objects.requireNonNull(correlationId);

		if (correlationId.trim().isEmpty()) {
			throw new IllegalArgumentException("correlationId cannot be empty");
		}
	}
}