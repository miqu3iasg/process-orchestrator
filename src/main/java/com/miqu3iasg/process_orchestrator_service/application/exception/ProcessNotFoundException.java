package com.miqu3iasg.process_orchestrator_service.application.exception;

import org.springframework.scheduling.support.SimpleTriggerContext;

import java.util.UUID;

public class ProcessNotFoundException extends RuntimeException {
	private final UUID processId;

	public ProcessNotFoundException (UUID processId) {
		super("Process not found: " + processId);

		this.processId = processId;
	}

	public ProcessNotFoundException (String message, UUID processId) {
		super(message + processId);

		this.processId = processId;
	}

	public UUID getProcessId () {
		return processId;
	}
}