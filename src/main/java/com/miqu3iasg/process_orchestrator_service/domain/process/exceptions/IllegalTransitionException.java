package com.miqu3iasg.process_orchestrator_service.domain.process.exceptions;

public class IllegalTransitionException extends IllegalStateException {
	public IllegalTransitionException (String message) {
		super(message);
	}
}