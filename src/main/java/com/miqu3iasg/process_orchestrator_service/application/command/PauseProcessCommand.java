package com.miqu3iasg.process_orchestrator_service.application.command;

import java.util.Objects;
import java.util.UUID;

public record PauseProcessCommand(UUID processId, String reason) {
	public PauseProcessCommand {
		Objects.requireNonNull(processId);
		Objects.requireNonNull(reason);

		if (reason.trim().isEmpty()) {
			throw new IllegalArgumentException("correlationId cannot be empty");
		}
	}
}