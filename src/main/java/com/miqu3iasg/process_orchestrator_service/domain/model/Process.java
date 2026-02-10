package com.miqu3iasg.process_orchestrator_service.domain.model;

import com.miqu3iasg.process_orchestrator_service.domain.event.ProcessEvent;
import com.miqu3iasg.process_orchestrator_service.domain.exception.ProcessStateException;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class Process {
	private UUID processId;
	private final ProcessType processType;
	private final String correlationId;
	private final Instant createdAt;
	private final int maxRetries;
	private final long maxProcessDurationInSeconds;
	private ProcessState processState;
	private ProcessStep currentStep;
	private Instant stateChangedAt;
	private Instant updatedAt;
	private int retryCount;
	private boolean paused;
	private final List<ProcessEvent> events;
	private final List<ProcessEvent> pendingEvents;

	private Process (
		ProcessType processType,
		String correlationId,
		Instant createdAt,
		int maxRetries,
		long maxProcessDurationInSeconds
	) {
		this.processType = Objects.requireNonNull(processType, "processType cannot be null");
		this.correlationId = Objects.requireNonNull(correlationId, "correlationId cannot be null");
		this.createdAt = Objects.requireNonNull(createdAt, "createdAt cannot be null");
		this.maxRetries = validateMaxRetries(maxRetries);
		this.maxProcessDurationInSeconds = validateMaxDuration(maxProcessDurationInSeconds);

		this.events = new ArrayList<>();
		this.pendingEvents = new ArrayList<>();

		this.processState = ProcessState.PENDING;
		this.currentStep = ProcessStep.CREATED;
		this.stateChangedAt = createdAt;
		this.updatedAt = createdAt;
		this.retryCount = 0;
		this.paused = false;
	}

	// Factory methods - Process creation and event sourcing

	public static Process create (
		ProcessType processType,
		String correlationId,
		int maxRetries,
		long maxProcessDurationInSeconds
	) {
		return new Process(
			processType,
			correlationId,
			Instant.now(),
			maxRetries,
			maxProcessDurationInSeconds
		);
	}

	public static Process fromEvents (
		UUID processId,
		ProcessType processType,
		String correlationId,
		Instant createdAt,
		int maxRetries,
		long maxProcessDurationInSeconds,
		List<ProcessEvent> events
	) {
		Objects.requireNonNull(events, "Events cannot be null");

		if (events.isEmpty()) {
			throw new IllegalArgumentException("Events cannot be empty for event sourcing reconstruction");
		}

		Process process = new Process(
			processType,
			correlationId,
			createdAt,
			maxRetries,
			maxProcessDurationInSeconds
		);

		events.forEach(process::applyEvent);

		process.pendingEvents.clear();

		return process;
	}

	public static Process rehydrate (
		UUID processId,
		ProcessType processType,
		String correlationId,
		Instant createdAt,
		int maxRetries,
		long maxProcessDurationInSeconds,
		ProcessState processState,
		ProcessStep currentStep,
		Instant stateChangedAt,
		Instant updatedAt,
		int retryCount,
		boolean paused,
		List<ProcessEvent> historicalEvents
	) {
		Process process = new Process(
			processType,
			correlationId,
			createdAt,
			maxRetries,
			maxProcessDurationInSeconds
		);

		process.processId = processId;
		process.processState = processState;
		process.currentStep = currentStep;
		process.stateChangedAt = stateChangedAt;
		process.updatedAt = updatedAt;
		process.retryCount = retryCount;
		process.paused = paused;

		if (historicalEvents != null && !historicalEvents.isEmpty()) {
			process.events.addAll(historicalEvents);
		}


		return process;
	}

	// Domain methods - Event sourcing

	public void start () {
		if (processState != ProcessState.PENDING) {
			throw new IllegalStateException(
				"Cannot start process. Process must be in PENDING state, but is in: " + processState
			);
		}

		if (currentStep != ProcessStep.CREATED) {
			throw new IllegalStateException(
				"Cannot start process. Process must be at CREATED step, but is at: " + currentStep
			);
		}

		applyEvent(ProcessEvent.started(
			processId,
			processType,
			correlationId,
			Instant.now()
		));
	}

	public void advanceToNextStep () {
		enforceInvariants();

		ProcessStep nextStep = currentStep.next();

		applyEvent(ProcessEvent.stepAdvanced(
			processId,
			processType,
			correlationId,
			currentStep,
			nextStep,
			Instant.now()
		));
	}

	public void advanceToStep (ProcessStep targetStep) {
		enforceInvariants();
		validateStepTransition(targetStep);

		applyEvent(ProcessEvent.stepAdvanced(
			processId,
			processType,
			correlationId,
			currentStep,
			targetStep,
			Instant.now()
		));
	}

	public void fail (String reason) {
		guardAgainstTerminalState();
		validateFailureReason(reason);

		if (canRetry()) {
			scheduleRetry(reason);
		} else {
			markAsFailed(reason);
		}
	}

	public void complete () {
		enforceInvariants();
		validateCompletionPreconditions();

		applyEvent(ProcessEvent.completed(
			processId,
			processType,
			correlationId,
			Instant.now()
		));
	}

	public void cancel (String reason) {
		guardAgainstTerminalState();
		Objects.requireNonNull(reason, "Cancellation reason cannot be null");

		applyEvent(ProcessEvent.cancelled(
			processId,
			processType,
			correlationId,
			reason,
			Instant.now()
		));
	}

	public void pause (String reason) {
		guardAgainstTerminalState();

		applyEvent(ProcessEvent.paused(
			processId,
			processType,
			correlationId,
			reason,
			Instant.now()
		));
	}

	public void resume () {
		validateResumePreconditions();

		applyEvent(ProcessEvent.resumed(
			processId,
			processType,
			correlationId,
			Instant.now()
		));
	}

	// Query methods - State accessors

	public UUID getProcessId () {
		return processId;
	}

	public ProcessType getProcessType () {
		return processType;
	}

	public String getCorrelationId () {
		return correlationId;
	}

	public Instant getCreatedAt () {
		return createdAt;
	}

	public ProcessState getProcessState () {
		return processState;
	}

	public ProcessStep getCurrentStep () {
		return currentStep;
	}

	public Instant getStateChangedAt () {
		return stateChangedAt;
	}

	public Instant getUpdatedAt () {
		return updatedAt;
	}

	public int getRetryCount () {
		return retryCount;
	}

	public int getMaxRetries () {
		return maxRetries;
	}

	public long getMaxProcessDurationInSeconds () {
		return maxProcessDurationInSeconds;
	}

	public boolean isPaused () {
		return paused;
	}

	public List<ProcessEvent> getEvents () {
		return List.copyOf(events);
	}

	public List<ProcessEvent> getPendingEvents () {
		return List.copyOf(pendingEvents);
	}

	public void clearPendingEvents () {
		pendingEvents.clear();
	}

	public <T extends ProcessEvent> List<T> getEventsOfType (Class<T> eventType) {
		return events.stream()
			.filter(eventType::isInstance)
			.map(eventType::cast)
			.toList();
	}

	public Duration getDuration () {
		return Duration.between(createdAt, updatedAt);
	}

	public Duration getTimeInCurrentState () {
		return Duration.between(stateChangedAt, Instant.now());
	}

	public boolean isTerminal () {
		return processState.isTerminal();
	}

	public boolean isCompleted () {
		return processState == ProcessState.COMPLETED;
	}

	public boolean isFailed () {
		return processState == ProcessState.FAILED;
	}

	public boolean canRetry () {
		return retryCount < maxRetries && !isTerminal();
	}

	public boolean isExpired () {
		return getDuration().compareTo(Duration.ofSeconds(maxProcessDurationInSeconds)) > 0;
	}

	// Snapshot Creation

	public ProcessSnapshot snapshot () {
		return new ProcessSnapshot(
			processId,
			processType,
			processState,
			currentStep,
			stateChangedAt,
			retryCount,
			createdAt,
			updatedAt,
			getDuration(),
			events.size(),
			isTerminal(),
			isPaused()
		);
	}

	// Private methods - Event application

	private void applyEvent (ProcessEvent event) {
		Objects.requireNonNull(event, "Event cannot be null");

		events.add(event);
		pendingEvents.add(event);

		switch (event) {
			case ProcessEvent.ProcessStarted e -> handleProcessStarted(e);
			case ProcessEvent.StepAdvanced e -> handleStepAdvanced(e);
			case ProcessEvent.ProcessFailed e -> handleProcessFailed(e);
			case ProcessEvent.ProcessCompleted e -> handleProcessCompleted(e);
			case ProcessEvent.ProcessCancelled e -> handleProcessCancelled(e);
			case ProcessEvent.ProcessPaused e -> handleProcessPaused(e);
			case ProcessEvent.ProcessResumed e -> handleProcessResumed(e);
			case ProcessEvent.RetryScheduled e -> handleRetryScheduled(e);
			default ->
				throw new IllegalStateException("Unexpected event type: " + event.getClass().getName());
		}
	}

	// Event handlers

	private void handleProcessStarted (ProcessEvent.ProcessStarted event) {
		this.currentStep = ProcessStep.STARTED;
		this.stateChangedAt = event.occurredAt();
	}

	private void handleStepAdvanced (ProcessEvent.StepAdvanced event) {
		this.currentStep = event.nextStep();
		this.updatedAt = event.occurredAt();
	}

	private void handleProcessFailed (ProcessEvent.ProcessFailed event) {
		this.processState = ProcessState.FAILED;
		this.stateChangedAt = event.occurredAt();
		this.updatedAt = event.occurredAt();
	}

	private void handleProcessCompleted (ProcessEvent.ProcessCompleted event) {
		this.processState = ProcessState.COMPLETED;
		this.stateChangedAt = event.occurredAt();
		this.updatedAt = event.occurredAt();
	}

	private void handleProcessCancelled (ProcessEvent.ProcessCancelled event) {
		this.processState = ProcessState.FAILED;
		this.stateChangedAt = event.occurredAt();
		this.updatedAt = event.occurredAt();
	}

	private void handleProcessPaused (ProcessEvent.ProcessPaused event) {
		this.paused = true;
		this.updatedAt = event.occurredAt();
	}

	private void handleProcessResumed (ProcessEvent.ProcessResumed event) {
		this.paused = false;
		this.updatedAt = event.occurredAt();
	}

	private void handleRetryScheduled (ProcessEvent.RetryScheduled event) {
		this.retryCount = event.attemptNumber();
		this.updatedAt = event.occurredAt();
	}

	// Business logic helpers

	private void scheduleRetry (String reason) {
		retryCount++;

		applyEvent(ProcessEvent.retryScheduled(
			processId,
			processType,
			correlationId,
			reason,
			retryCount,
			Instant.now()
		));

		currentStep.previous().ifPresent(previousStep ->
			applyEvent(ProcessEvent.stepAdvanced(
				processId,
				processType,
				correlationId,
				currentStep,
				previousStep,
				Instant.now()
			))
		);
	}

	private void markAsFailed (String reason) {
		applyEvent(ProcessEvent.failed(
			processId,
			processType,
			correlationId,
			reason,
			retryCount,
			canRetry(),
			Instant.now()
		));
	}

	// Validation and guards

	private void enforceInvariants () {
		guardAgainstTerminalState();
		guardAgainstExpiration();
	}

	private void guardAgainstTerminalState () {
		if (isTerminal()) {
			throw new IllegalStateException(
				"Cannot modify process in terminal state: " + processState
			);
		}
	}

	private void guardAgainstExpiration () {
		if (isExpired()) {
			throw new IllegalStateException(
				String.format(
					"Process expired. Duration: %s, Max allowed: %s seconds",
					getDuration(),
					maxProcessDurationInSeconds
				)
			);
		}
	}

	private void validateStepTransition (ProcessStep targetStep) {
		if (!currentStep.canTransitionTo(targetStep)) {
			throw new IllegalStateException(
				String.format(
					"Cannot transition from %s to %s. Valid transitions: %s",
					currentStep,
					targetStep,
					currentStep.getValidTransitions()
				)
			);
		}
	}

	private void validateFailureReason (String reason) {
		Objects.requireNonNull(reason, "Failure reason cannot be null");

		if (reason.trim().isEmpty()) {
			throw new IllegalArgumentException("Failure reason cannot be empty");
		}
	}

	private void validateCompletionPreconditions () {
		if (currentStep != ProcessStep.FINISHED) {
			throw new IllegalStateException(
				"Cannot complete process. Must be at FINISHED step, but is at: " + currentStep
			);
		}
	}

	private void validateResumePreconditions () {
		if (processState.isTerminal()) {
			throw new ProcessStateException(
				"Cannot resume process in terminal state: " + processState
			);
		}

		if (!isPaused()) {
			throw new ProcessStateException(
				"Cannot resume process because it is not paused. Current state: " + processState
			);
		}
	}

	private int validateMaxRetries (int maxRetries) {
		if (maxRetries < 0) {
			throw new IllegalArgumentException("maxRetries cannot be negative");
		}

		return maxRetries;
	}

	private long validateMaxDuration (long maxProcessDurationInSeconds) {
		if (maxProcessDurationInSeconds <= 0) {
			throw new IllegalArgumentException("maxProcessDurationInSeconds must be greater than 0");
		}

		return maxProcessDurationInSeconds;
	}

	// Builder Pattern

	/**
	 * Returns a new Builder instance for fluent Process construction.
	 *
	 * @return a new Builder
	 */
	public static Builder builder () {
		return new Builder();
	}

	/**
	 * Builder for creating new Process instances with a fluent API.
	 *
	 * <p>The builder provides sensible defaults and validation for all parameters.
	 * After setting the desired values, call {@link #build()} to create the Process.
	 *
	 * <p><strong>Required fields:</strong>
	 * <ul>
	 *   <li>processType</li>
	 *   <li>correlationId</li>
	 *   <li>maxProcessDurationInSeconds</li>
	 * </ul>
	 *
	 * <p><strong>Optional fields (with defaults):</strong>
	 * <ul>
	 *   <li>createdAt (defaults to Instant.now())</li>
	 *   <li>maxRetries (defaults to 3)</li>
	 * </ul>
	 *
	 * <p><strong>Example usage:</strong>
	 * <pre>{@code
	 * Process process = Process.builder()
	 *     .processType(ProcessType.ONBOARDING)
	 *     .correlationId("correlation-123")
	 *     .maxProcessDurationInSeconds(3600)
	 *     .maxRetries(5)
	 *     .build();
	 * }</pre>
	 */
	public static class Builder {
		private ProcessType processType;
		private String correlationId;
		private Instant createdAt;
		private int maxRetries = 3; // Default value
		private long maxProcessDurationInSeconds;

		public Builder processType (ProcessType processType) {
			this.processType = processType;
			return this;
		}

		public Builder correlationId (String correlationId) {
			this.correlationId = correlationId;
			return this;
		}

		public Builder createdAt (Instant createdAt) {
			this.createdAt = createdAt;
			return this;
		}

		public Builder maxRetries (int maxRetries) {
			if (maxRetries < 0) {
				throw new IllegalArgumentException("Max retries cannot be negative");
			}
			this.maxRetries = maxRetries;
			return this;
		}

		public Builder maxProcessDurationInSeconds (long maxProcessDurationInSeconds) {
			if (maxProcessDurationInSeconds <= 0) {
				throw new IllegalArgumentException("Max duration must be greater than 0");
			}
			this.maxProcessDurationInSeconds = maxProcessDurationInSeconds;
			return this;
		}

		/**
		 * Builds a new Process instance with the configured parameters.
		 *
		 * <p>This method delegates to {@link Process#create(ProcessType, String, int, long)}
		 * to ensure consistent initialization logic.
		 *
		 * @return a new Process instance
		 * @throws NullPointerException     if any required field is null
		 * @throws IllegalArgumentException if maxProcessDurationInSeconds was not set
		 */
		public Process build () {
			Objects.requireNonNull(processType, "processType is required");
			Objects.requireNonNull(correlationId, "correlationId is required");

			if (maxProcessDurationInSeconds == 0) {
				throw new IllegalArgumentException("maxProcessDurationInSeconds is required and must be > 0");
			}

			// Delegate to the create factory method
			return Process.create(
				processType,
				correlationId,
				maxRetries,
				maxProcessDurationInSeconds
			);
		}
	}

	// Object methods

	@Override
	public String toString () {
		return String.format(
			"Process[id=%s, type=%s, state=%s, step=%s, retries=%d/%d, events=%d, paused=%s]",
			processId,
			processType,
			processState,
			currentStep,
			retryCount,
			maxRetries,
			events.size(),
			paused
		);
	}
}