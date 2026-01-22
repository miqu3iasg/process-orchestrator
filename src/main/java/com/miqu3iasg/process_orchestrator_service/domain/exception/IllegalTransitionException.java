package com.miqu3iasg.process_orchestrator_service.domain.exception;

import com.miqu3iasg.process_orchestrator_service.domain.model.ProcessStep;

import java.util.Optional;

public class IllegalTransitionException extends IllegalStateException {
	private final ProcessStep from;
	private final ProcessStep to;

	public IllegalTransitionException (String message) {
		super(message);
		this.from = null;
		this.to = null;
	}

	public IllegalTransitionException (ProcessStep from, ProcessStep to, String message) {
		super(message);
		this.from = from;
		this.to = to;
	}

	public Optional<ProcessStep> getFrom () {
		return Optional.ofNullable(from);
	}

	public Optional<ProcessStep> getTo () {
		return Optional.ofNullable(to);
	}
}