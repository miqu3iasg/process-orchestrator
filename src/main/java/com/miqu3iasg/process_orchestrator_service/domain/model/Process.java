package com.miqu3iasg.process_orchestrator_service.domain.model;

import com.miqu3iasg.process_orchestrator_service.application.event.ProcessEvent;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class OnboardingProcess {
	private final UUID processId;
	private final ProcessType processType;
	private final Instant createdAt;
	private ProcessState processState;
	private ProcessStep currentStep;
	private Instant stateChangedAt;
	private Instant updatedAt;
	private int retryCount;
	private final List<ProcessEvent> events;
	private final List<ProcessEvent> uncommittedEvents;
	private final String correlationId;
	private boolean paused;
	private final int maxRetries;
	private final long maxProcessDurationInSeconds;

	private OnboardingProcess (Builder builder) {
		this.processId = builder.processId;
		this.correlationId = Objects.requireNonNull(builder.correlationId, "correlationId cannot be null");
		this.processType = Objects.requireNonNull(builder.processType, "ProcessType cannot be null");
		this.createdAt = builder.createdAt != null ? builder.createdAt : Instant.now();
		this.maxRetries = builder.maxRetries;
		this.maxProcessDurationInSeconds = builder.maxProcessDurationInSeconds;

		this.processState = ProcessState.RUNNING;
		this.currentStep = ProcessStep.STARTED;
		this.stateChangedAt = this.createdAt;
		this.updatedAt = this.createdAt;
		this.retryCount = 0;

		this.events = new ArrayList<>();
		this.uncommittedEvents = new ArrayList<>();
		this.paused = false;

		if (this.processId != null) {
			applyEvent(ProcessEvent.started(this.processId, this.processType, this.correlationId, this.createdAt));
		}
	}

	private OnboardingProcess (
		UUID processId,
		ProcessType processType,
		String correlationId,
		Instant createdAt,
		int maxRetries,
		long maxProcessDurationInSeconds
	) {
		this.processId = Objects.requireNonNull(processId, "processId cannot be null");
		this.processType = Objects.requireNonNull(processType, "processType cannot be null");
		this.correlationId = Objects.requireNonNull(correlationId, "correlationId cannot be null");
		this.createdAt = Objects.requireNonNull(createdAt, "createdAt cannot be null");

		if (maxRetries < 0) {
			throw new IllegalArgumentException("maxRetries cannot be negative");
		}
		if (maxProcessDurationInSeconds <= 0) {
			throw new IllegalArgumentException("maxProcessDurationInSeconds must be > 0");
		}

		this.maxRetries = maxRetries;
		this.maxProcessDurationInSeconds = maxProcessDurationInSeconds;

		this.processState = null;
		this.currentStep = null;
		this.stateChangedAt = null;
		this.updatedAt = null;
		this.retryCount = 0;
		this.paused = false;

		this.events = new ArrayList<>();
		this.uncommittedEvents = new ArrayList<>();
	}

	public static OnboardingProcess fromEvents (
		UUID processId,
		ProcessType processType,
		String correlationId,
		List<ProcessEvent> events
	) {
		OnboardingProcess process = builder()
			.processId(processId)
			.processType(processType)
			.correlationId(correlationId)
			.build();

		process.events.clear();
		process.uncommittedEvents.clear();

		events.forEach(process::applyEvent);

		return process;
	}

	public static OnboardingProcess rehydrate (
		UUID processId,
		ProcessType processType,
		String correlationId,
		Instant createdAt,
		ProcessState processState,
		ProcessStep currentStep,
		Instant stateChangedAt,
		Instant updatedAt,
		int retryCount,
		int maxRetries,
		long maxProcessDurationInSeconds,
		boolean paused,
		List<ProcessEvent> events
	) {
		OnboardingProcess process = new OnboardingProcess(
			processId,
			processType,
			correlationId,
			createdAt,
			maxRetries,
			maxProcessDurationInSeconds
		);

		process.processState = processState;
		process.currentStep = currentStep;
		process.stateChangedAt = stateChangedAt;
		process.updatedAt = updatedAt;
		process.retryCount = retryCount;
		process.paused = paused;
		process.events.addAll(events);

		return process;
	}

	public void advanceStep () {
		validateCanModify();
		validateNotExpired();

		ProcessStep nextStep = currentStep.next();

		applyEvent(ProcessEvent.stepAdvanced(processId, processType, correlationId, currentStep, nextStep, Instant.now()));
	}

	public void advanceToStep (ProcessStep targetStep) {
		validateCanModify();
		validateNotExpired();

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

		applyEvent(ProcessEvent.stepAdvanced(processId, processType, correlationId, currentStep, targetStep, Instant.now()));
	}

	public void fail (String reason) {
		validateCanModify();

		Objects.requireNonNull(reason, "Failure reason cannot be null");

		if (reason.trim().isEmpty()) {
			throw new IllegalArgumentException("Failure reason cannot be empty");
		}

		if (canRetry()) {
			retryCount++;
			applyEvent(ProcessEvent.retryScheduled(processId, processType, correlationId, reason, retryCount, Instant.now()));

			currentStep
				.previous()
				.ifPresent(step -> applyEvent(ProcessEvent.stepAdvanced(processId, processType, correlationId, currentStep, step, Instant.now())));

		} else {
			applyEvent(ProcessEvent.failed(processId, processType, correlationId, reason, retryCount, canRetry(), Instant.now()));
		}
	}

	public void complete () {
		validateCanModify();
		validateNotExpired();

		if (currentStep != ProcessStep.FINISHED) {
			throw new IllegalStateException(
				"Cannot complete process. Must be at FINISHED step, but is at: " + currentStep
			);
		}

		applyEvent(ProcessEvent.completed(processId, processType, correlationId, Instant.now()));
	}

	public void cancel (String reason) {
		validateCanModify();

		Objects.requireNonNull(reason, "Cancellation reason cannot be null");

		applyEvent(ProcessEvent.cancelled(processId, processType, correlationId, reason, Instant.now()));
	}

	public void pause (String reason) {
		validateCanModify();

		applyEvent(ProcessEvent.paused(processId, processType, correlationId, reason, Instant.now()));
	}

	public void resume () {
		if (processState != ProcessState.RUNNING || !isPaused()) {
			throw new IllegalStateException("Process is not paused");
		}

		applyEvent(ProcessEvent.resumed(processId, processType, correlationId, Instant.now()));
	}

	public UUID getProcessId () {
		return processId;
	}

	public ProcessType getProcessType () {
		return processType;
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

	public Instant getCreatedAt () {
		return createdAt;
	}

	public Instant getUpdatedAt () {
		return updatedAt;
	}

	public int getRetryCount () {
		return retryCount;
	}

	public List<ProcessEvent> getEvents () {
		return List.copyOf(events);
	}

	public List<ProcessEvent> getUncommittedEvents () {
		return List.copyOf(uncommittedEvents);
	}

	public void markEventsAsCommitted () {
		uncommittedEvents.clear();
	}

	public String getCorrelationId () {
		return correlationId;
	}

	public boolean isPaused () {
		return paused;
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

	public int getMaxRetries () {
		return maxRetries;
	}

	public long getMaxProcessDurationInSeconds () {
		return maxProcessDurationInSeconds;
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

	private void applyEvent (ProcessEvent event) {
		Objects.requireNonNull(event, "Event cannot be null");

		events.add(event);
		uncommittedEvents.add(event);

		switch (event) {
			case ProcessEvent.ProcessStarted e -> {
				this.currentStep = ProcessStep.STARTED;
				this.stateChangedAt = e.occurredAt();
			}

			case ProcessEvent.StepAdvanced e -> {
				this.currentStep = e.nextStep();
				this.updatedAt = e.occurredAt();
			}

			case ProcessEvent.ProcessFailed e -> {
				this.processState = ProcessState.FAILED;
				this.stateChangedAt = e.occurredAt();
				this.updatedAt = e.occurredAt();
			}

			case ProcessEvent.ProcessCompleted e -> {
				this.processState = ProcessState.COMPLETED;
				this.stateChangedAt = e.occurredAt();
				this.updatedAt = e.occurredAt();
			}

			case ProcessEvent.ProcessCancelled e -> {
				this.processState = ProcessState.FAILED;
				this.stateChangedAt = e.occurredAt();
				this.updatedAt = e.occurredAt();
			}

			case ProcessEvent.ProcessPaused e -> {
				this.paused = true;
				this.updatedAt = e.occurredAt();
			}

			case ProcessEvent.ProcessResumed e -> {
				this.paused = false;
				this.updatedAt = e.occurredAt();
			}

			case ProcessEvent.RetryScheduled e -> {
				this.retryCount = e.attemptNumber();
				this.updatedAt = e.occurredAt();
			}

			default -> throw new IllegalStateException("Unexpected value: " + event);
		}
	}

	private void validateCanModify () {
		if (isTerminal()) {
			throw new IllegalStateException(
				"Cannot modify process in terminal processState: " + processState
			);
		}
	}

	private void validateNotExpired () {
		if (isExpired()) {
			throw new IllegalStateException(
				String.format(
					"Process expired. Duration: %s, Max allowed: %s",
					getDuration(),
					maxProcessDurationInSeconds
				)
			);
		}
	}

	// Builder
	public static Builder builder () {
		return new Builder();
	}

	public static class Builder {
		private UUID processId;
		private ProcessType processType;
		private Instant createdAt;
		private int maxRetries = 3;
		private long maxProcessDurationInSeconds;
		private String correlationId;

		public Builder processId (UUID processId) {
			this.processId = processId;
			return this;
		}

		public Builder processType (ProcessType processType) {
			this.processType = processType;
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
				throw new IllegalArgumentException("Max duration cannot be negative");
			}

			this.maxProcessDurationInSeconds = maxProcessDurationInSeconds;

			return this;
		}

		public Builder correlationId (String correlationId) {
			this.correlationId = correlationId;
			return this;
		}

		public OnboardingProcess build () {
			return new OnboardingProcess(this);
		}
	}

	@Override
	public String toString () {
		return String.format(
			"OnboardingProcess[id=%s, type=%s, processState=%s, step=%s, retries=%d, events=%d, paused=%s]",
			processId,
			processType,
			processState,
			currentStep,
			retryCount,
			events.size(),
			paused
		);
	}
}