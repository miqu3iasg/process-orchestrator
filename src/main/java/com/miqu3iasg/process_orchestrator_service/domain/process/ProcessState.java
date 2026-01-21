package com.miqu3iasg.process_orchestrator_service.domain.process;

public enum ProcessState {
	RUNNING("In execution"),
	FAILED("Failed"),
	COMPLETED("Completed");

	private final String description;

	ProcessState (String description) {
		this.description = description;
	}
}