package com.miqu3iasg.process_orchestrator_service.application.command;

import com.miqu3iasg.process_orchestrator_service.domain.model.ProcessType;

import java.util.Objects;

public record StartProcessCommand(
	int maxRetries,
	long maxProcessDurationInSeconds,
	String correlationId,
	ProcessType processType
) {
	public StartProcessCommand {
		if (maxRetries < 0) {
			throw new IllegalArgumentException(
				"Max retries cannot be negative: " + maxRetries
			);
		}

		if (maxProcessDurationInSeconds <= 0) {
			throw new IllegalArgumentException(
				"Max process duration must be positive: " + maxProcessDurationInSeconds
			);
		}

		if (correlationId == null || correlationId.isBlank()) {
			throw new IllegalArgumentException("Correlation ID cannot be null or empty");
		}

		if (processType() == null) {
			throw new IllegalArgumentException("Process type cannot be null");
		}
	}
}