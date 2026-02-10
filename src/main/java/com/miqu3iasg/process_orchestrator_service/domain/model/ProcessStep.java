package com.miqu3iasg.process_orchestrator_service.domain.model;

import com.miqu3iasg.process_orchestrator_service.domain.exception.IllegalTransitionException;

import java.util.*;
import java.util.stream.Collectors;

public enum ProcessStep {
	CREATED("Created"),
	STARTED("Started"),
	VALIDATE_DATA("Validate data"),
	GENERATE_CONTRACT("Contract generation"),
	STORE_DOCUMENT("Store document"),
	SEND_NOTIFICATION("Send notification"),
	FINISHED("Finished");

	private final String description;

	private static final Map<ProcessStep, Set<ProcessStep>> TRANSITION_GRAPH;

	static {
		Map<ProcessStep, Set<ProcessStep>> graph = new EnumMap<>(ProcessStep.class);

		graph.put(CREATED, EnumSet.of(STARTED));
		graph.put(STARTED, EnumSet.of(VALIDATE_DATA));
		graph.put(VALIDATE_DATA, EnumSet.of(GENERATE_CONTRACT));
		graph.put(GENERATE_CONTRACT, EnumSet.of(STORE_DOCUMENT));
		graph.put(STORE_DOCUMENT, EnumSet.of(SEND_NOTIFICATION));
		graph.put(SEND_NOTIFICATION, EnumSet.of(FINISHED));
		graph.put(FINISHED, EnumSet.noneOf(ProcessStep.class));

		TRANSITION_GRAPH = Collections.unmodifiableMap(graph);

		validateTransitionGraph();
	}

	ProcessStep (String description) {
		this.description = Objects.requireNonNull(description, "Description cannot be null");
	}

	private static void validateTransitionGraph () {
		Set<ProcessStep> allSteps = EnumSet.allOf(ProcessStep.class);

		if (!TRANSITION_GRAPH.keySet().equals(allSteps)) {
			Set<ProcessStep> missing = EnumSet.copyOf(allSteps);

			missing.removeAll(TRANSITION_GRAPH.keySet());

			throw new IllegalStateException(
				"Transition graph incomplete. Missing steps: " + missing
			);
		}

		Set<ProcessStep> referencedSteps = TRANSITION_GRAPH.values().stream()
			.flatMap(Set::stream)
			.collect(Collectors.toSet());

		if (!allSteps.containsAll(referencedSteps)) {
			Set<ProcessStep> invalid = new HashSet<>(referencedSteps);

			invalid.removeAll(allSteps);

			throw new IllegalStateException(
				"Transition graph contains invalid step references: " + invalid
			);
		}
	}

	public ProcessStep next () {
		Set<ProcessStep> nextSteps = getValidTransitions();

		if (nextSteps.isEmpty()) {
			throw new IllegalStateException(
				String.format("Step '%s' is terminal and has no next step", this)
			);
		}

		if (nextSteps.size() > 1) {
			throw new IllegalStateException(
				String.format(
					"Step '%s' has multiple possible transitions: %s. Use transitionTo() with explicit target.",
					this,
					nextSteps
				)
			);
		}

		return nextSteps.iterator().next();
	}

	public Optional<ProcessStep> previous () {
		return switch (this) {
			case CREATED -> Optional.empty();
			case STARTED -> Optional.of(CREATED);
			case VALIDATE_DATA -> Optional.of(STARTED);
			case GENERATE_CONTRACT -> Optional.of(VALIDATE_DATA);
			case STORE_DOCUMENT -> Optional.of(GENERATE_CONTRACT);
			case SEND_NOTIFICATION -> Optional.of(STORE_DOCUMENT);
			case FINISHED -> Optional.of(SEND_NOTIFICATION);
		};
	}

	public boolean canTransitionTo (ProcessStep target) {
		Objects.requireNonNull(target, "Target step cannot be null");

		return getValidTransitions().contains(target);
	}

	public ProcessStep transitionTo (ProcessStep target) {
		if (!canTransitionTo(target)) {
			throw new IllegalTransitionException(
				String.format(
					"Invalid transition from '%s' to '%s'. Valid transitions: %s",
					this,
					target,
					getValidTransitions()
				)
			);
		}
		return target;
	}

	public Set<ProcessStep> getValidTransitions () {
		return Collections.unmodifiableSet(
			TRANSITION_GRAPH.getOrDefault(this, EnumSet.noneOf(ProcessStep.class))
		);
	}

	public boolean isTerminal () {
		return getValidTransitions().isEmpty();
	}

	public boolean isInitial () {
		return TRANSITION_GRAPH.values().stream()
			.flatMap(Set::stream)
			.noneMatch(step -> step == this);
	}

	public String getDescription () {
		return description;
	}

	public static Set<ProcessStep> getInitialSteps () {
		return EnumSet.allOf(ProcessStep.class).stream()
			.filter(ProcessStep::isInitial)
			.collect(Collectors.toCollection(() -> EnumSet.noneOf(ProcessStep.class)));
	}

	public static Set<ProcessStep> getTerminalSteps () {
		return EnumSet.allOf(ProcessStep.class).stream()
			.filter(ProcessStep::isTerminal)
			.collect(Collectors.toCollection(() -> EnumSet.noneOf(ProcessStep.class)));
	}

	@Override
	public String toString () {
		return String.format("%s(%s)", name(), description);
	}
}