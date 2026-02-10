package com.miqu3iasg.process_orchestrator_service.application.exception;

public class EventPublishingException extends RuntimeException {

	public EventPublishingException (String message) {
		super(message);
	}

	public EventPublishingException (String message, Throwable cause) {
		super(message, cause);
	}
}