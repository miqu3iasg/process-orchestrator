package com.miqu3iasg.process_orchestrator_service.application.exception;

public class DuplicateProcessException extends RuntimeException {

	private final String correlationId;

	public DuplicateProcessException(String message) {
		super(message);
		this.correlationId = extractCorrelationId(message);
	}

	public DuplicateProcessException(String correlationId, String message) {
		super(message);
		this.correlationId = correlationId;
	}

	public String getCorrelationId() {
		return correlationId;
	}

	private static String extractCorrelationId(String message) {
		// Basic extraction, can be improved based on message format
		return null;
	}
}