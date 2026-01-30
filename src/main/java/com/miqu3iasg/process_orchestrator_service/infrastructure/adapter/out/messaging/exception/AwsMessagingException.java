package com.miqu3iasg.process_orchestrator_service.infrastructure.adapter.out.messaging.exception;

public class AwsMessagingException extends RuntimeException {

	public AwsMessagingException (String message) {
		super(message);
	}

	public AwsMessagingException (String message, Throwable cause) {
		super(message, cause);
	}

	public AwsMessagingException (Throwable cause) {
		super(cause);
	}
}