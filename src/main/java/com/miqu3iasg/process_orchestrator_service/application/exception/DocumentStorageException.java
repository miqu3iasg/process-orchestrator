package com.miqu3iasg.process_orchestrator_service.application.exception;

public class DocumentStorageException extends RuntimeException {
	public DocumentStorageException (String message) {
		super(message);
	}

	public DocumentStorageException (String message, Throwable cause) {
		super(message, cause);
	}
}