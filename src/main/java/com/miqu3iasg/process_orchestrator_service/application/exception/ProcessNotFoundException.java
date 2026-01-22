package com.miqu3iasg.process_orchestrator_service.application.exception;

import java.util.UUID;

public class ProcessNotFoundException extends RuntimeException {
	private final UUID processId;

	public ProcessNotFoundException (UUID processId) {
		super("Process not found: " + processId);

		this.processId = processId;
	}

	public UUID getProcessId () {
		return processId;
	}
}