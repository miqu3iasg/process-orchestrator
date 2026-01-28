package com.miqu3iasg.process_orchestrator_service.application.command;

import java.util.Objects;
import java.util.UUID;

public record FailProcessCommand(UUID processId, String reason) {
	public FailProcessCommand {
		Objects.requireNonNull(processId);
		Objects.requireNonNull(reason);

		if (reason.trim().isEmpty()) {
			throw new IllegalArgumentException("reason cannot be empty");
		}
	}
}