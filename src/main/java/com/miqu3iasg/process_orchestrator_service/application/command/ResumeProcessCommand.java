package com.miqu3iasg.process_orchestrator_service.application.command;

import java.util.Objects;
import java.util.UUID;

public record ResumeProcessCommand (UUID processId) {
	public ResumeProcessCommand {
		Objects.requireNonNull(processId);
	}
}