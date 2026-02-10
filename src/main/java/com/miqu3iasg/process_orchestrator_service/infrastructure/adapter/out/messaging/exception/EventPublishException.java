package com.miqu3iasg.process_orchestrator_service.infrastructure.adapter.out.messaging.exception;

import com.miqu3iasg.process_orchestrator_service.domain.event.ProcessEvent;

public class EventPublishException extends RuntimeException {

	public enum FailureType {
		SERIALIZATION,
		RETRYABLE_SNS,
		NON_RETRYABLE_SNS,
		UNKNOWN
	}

	private final ProcessEvent event;
	private final FailureType failureType;

	public EventPublishException(String message, Throwable cause, ProcessEvent event, FailureType failureType) {
		super(message, cause);
		this.event = event;
		this.failureType = failureType;
	}

	public ProcessEvent getEvent() {
		return event;
	}

	public FailureType getFailureType() {
		return failureType;
	}

	public boolean isRetryable() {
		return failureType == FailureType.RETRYABLE_SNS;
	}
}