package com.miqu3iasg.process_orchestrator_service.domain.exception;

public class ProcessStateException extends RuntimeException {
	public ProcessStateException (String message) {
		super(message);
	}

	public ProcessStateException (String message, Throwable cause) {
		super(message, cause);
	}

	public ProcessStateException (Throwable cause) {
		super(cause);
	}
}