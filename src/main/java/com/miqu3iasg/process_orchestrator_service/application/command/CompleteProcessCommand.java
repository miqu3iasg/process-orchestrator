package com.miqu3iasg.process_orchestrator_service.application.command;

import java.util.Objects;
import java.util.UUID;

public record CompleteProcessCommand(
	UUID processId
) {
	public CompleteProcessCommand {
		Objects.requireNonNull(processId);
	}
}