package com.miqu3iasg.process_orchestrator_service.domain.model;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

public enum ProcessState {

	RUNNING("In execution") {
		@Override
		public Set<ProcessState> validTransitions () {
			return EnumSet.of(COMPLETED, FAILED);
		}
	},

	FAILED("Failed") {
		@Override
		public Set<ProcessState> validTransitions () {
			return EnumSet.noneOf(ProcessState.class);
		}
	},

	COMPLETED("Completed") {
		@Override
		public Set<ProcessState> validTransitions () {
			return EnumSet.noneOf(ProcessState.class);
		}
	},

	PAUSED("Paused") {
		@Override
		public Set<ProcessState> validTransitions () {
			return EnumSet.noneOf(ProcessState.class);
		}
	};

	private final String description;

	ProcessState (String description) {
		this.description = Objects.requireNonNull(description, "description must not be null");
	}

	public String getDescription () {
		return description;
	}

	public abstract Set<ProcessState> validTransitions ();

	public boolean canTransitionTo (ProcessState target) {
		Objects.requireNonNull(target, "target processState must not be null");

		return validTransitions().contains(target);
	}

	public boolean isTerminal () {
		return validTransitions().isEmpty();
	}

	public boolean isSuccessfulTerminal () {
		return this == COMPLETED;
	}

	public boolean isFailureTerminal () {
		return this == FAILED;
	}
}