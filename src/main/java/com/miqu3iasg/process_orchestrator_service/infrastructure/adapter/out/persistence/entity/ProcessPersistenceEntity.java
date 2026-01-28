package com.miqu3iasg.process_orchestrator_service.infrastructure.adapter.out.persistence.entity;

import com.miqu3iasg.process_orchestrator_service.domain.event.ProcessEvent;
import com.miqu3iasg.process_orchestrator_service.domain.model.ProcessState;
import com.miqu3iasg.process_orchestrator_service.domain.model.ProcessStep;
import com.miqu3iasg.process_orchestrator_service.domain.model.ProcessType;
import com.miqu3iasg.process_orchestrator_service.infrastructure.adapter.out.persistence.converter.ProcessEventListConverter;
import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(
	name = "processes",
	indexes = {
		@Index(name = "idx_process_state", columnList = "process_state"),
		@Index(name = "idx_process_type", columnList = "process_type"),
		@Index(name = "idx_created_at", columnList = "created_at"),
		@Index(name = "idx_state_type", columnList = "process_state, process_type")
	}
)
@Access(AccessType.FIELD)
public class ProcessPersistenceEntity {
	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	@Column(name = "process_id", nullable = false, updatable = false)
	private UUID processId;

	@Enumerated(EnumType.STRING)
	@Column(name = "process_type", nullable = false)
	private ProcessType processType;

	@Enumerated(EnumType.STRING)
	@Column(name = "process_state", nullable = false)
	private ProcessState processState;

	@Enumerated(EnumType.STRING)
	@Column(name = "current_step", nullable = false)
	private ProcessStep currentStep;

	@Column(name = "state_changed_at", nullable = false)
	private Instant stateChangedAt;

	@Column(name = "retry_count", nullable = false)
	private int retryCount;

	@Column(name = "max_retries", nullable = false)
	private int maxRetries;

	@Column(name = "max_process_duration_in_seconds", nullable = false)
	private long maxProcessDurationInSeconds;

	@Convert(converter = ProcessEventListConverter.class)
	@Column(name = "events", columnDefinition = "jsonb", nullable = false)
	private List<ProcessEvent> events = new ArrayList<>();

	@Convert(converter = ProcessEventListConverter.class)
	@Column(name = "uncommitted_events", columnDefinition = "jsonb", nullable = false)
	private List<ProcessEvent> uncommittedEvents = new ArrayList<>();

	@Column(name = "correlation_id", nullable = false)
	private String correlationId;

	@Column(name = "paused", nullable = false)
	private boolean paused;

	@Version
	@Column(name = "version", nullable = false)
	private Long version;

	@CreationTimestamp
	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@UpdateTimestamp
	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	public ProcessPersistenceEntity () {

	}

	public ProcessPersistenceEntity (
		UUID processId,
		ProcessType processType,
		ProcessState processState,
		ProcessStep currentStep,
		Instant stateChangedAt,
		int retryCount,
		int maxRetries,
		long maxProcessDurationInSeconds,
		List<ProcessEvent> events,
		List<ProcessEvent> uncommittedEvents,
		String correlationId,
		boolean paused,
		Long version,
		Instant createdAt,
		Instant updatedAt
	) {
		this.processId = processId;
		this.processType = processType;
		this.processState = processState;
		this.currentStep = currentStep;
		this.stateChangedAt = stateChangedAt;
		this.retryCount = retryCount;
		this.maxRetries = maxRetries;
		this.maxProcessDurationInSeconds = maxProcessDurationInSeconds;
		this.events = events;
		this.uncommittedEvents = uncommittedEvents;
		this.correlationId = correlationId;
		this.paused = paused;
		this.version = version;
		this.createdAt = createdAt;
		this.updatedAt = updatedAt;
	}

	public UUID getProcessId () {
		return processId;
	}

	public void setProcessId (UUID processId) {
		this.processId = processId;
	}

	public ProcessType getProcessType () {
		return processType;
	}

	public void setProcessType (ProcessType processType) {
		this.processType = processType;
	}

	public ProcessState getProcessState () {
		return processState;
	}

	public void setProcessState (ProcessState processState) {
		this.processState = processState;
	}

	public ProcessStep getCurrentStep () {
		return currentStep;
	}

	public void setCurrentStep (ProcessStep currentStep) {
		this.currentStep = currentStep;
	}

	public Instant getStateChangedAt () {
		return stateChangedAt;
	}

	public void setStateChangedAt (Instant stateChangedAt) {
		this.stateChangedAt = stateChangedAt;
	}

	public int getRetryCount () {
		return retryCount;
	}

	public void setRetryCount (int retryCount) {
		this.retryCount = retryCount;
	}

	public int getMaxRetries () {
		return maxRetries;
	}

	public void setMaxRetries (int maxRetries) {
		this.maxRetries = maxRetries;
	}

	public long getMaxProcessDurationInSeconds () {
		return maxProcessDurationInSeconds;
	}

	public void setMaxProcessDurationInSeconds (long maxProcessDurationInSeconds) {
		this.maxProcessDurationInSeconds = maxProcessDurationInSeconds;
	}

	public List<ProcessEvent> getEvents () {
		return events;
	}

	public void setEvents (List<ProcessEvent> events) {
		this.events = events;
	}

	public List<ProcessEvent> getUncommittedEvents () {
		return uncommittedEvents;
	}

	public String getCorrelationId () {
		return correlationId;
	}

	public boolean isPaused () {
		return paused;
	}

	public void setPaused (boolean paused) {
		this.paused = paused;
	}

	public Long getVersion () {
		return version;
	}

	public void setVersion (Long version) {
		this.version = version;
	}

	public Instant getCreatedAt () {
		return createdAt;
	}

	public void setCreatedAt (Instant createdAt) {
		this.createdAt = createdAt;
	}

	public Instant getUpdatedAt () {
		return updatedAt;
	}

	public void setUpdatedAt (Instant updatedAt) {
		this.updatedAt = updatedAt;
	}
}