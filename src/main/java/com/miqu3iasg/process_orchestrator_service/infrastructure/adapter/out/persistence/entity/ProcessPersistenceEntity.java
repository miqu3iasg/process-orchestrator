package com.miqu3iasg.process_orchestrator_service.infrastructure.adapter.out.persistence.entity;

import com.miqu3iasg.process_orchestrator_service.application.event.ProcessIntegrationEvent;
import com.miqu3iasg.process_orchestrator_service.domain.model.ProcessState;
import com.miqu3iasg.process_orchestrator_service.domain.model.ProcessStep;
import com.miqu3iasg.process_orchestrator_service.domain.model.ProcessType;
import com.miqu3iasg.process_orchestrator_service.infrastructure.adapter.out.persistence.converter.ProcessEventListConverter;
import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

@Entity
@Table(
	name = "processes",
	indexes = {
		@Index(name = "idx_process_state", columnList = "process_state"),
		@Index(name = "idx_process_type", columnList = "process_type"),
		@Index(name = "idx_created_at", columnList = "created_at"),
		@Index(name = "idx_state_type", columnList = "process_state, process_type"),
		@Index(name = "idx_correlation_id", columnList = "correlation_id")
	}
)
@Access(AccessType.FIELD)
public class ProcessPersistenceEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	@Column(name = "process_id", nullable = false, updatable = false)
	private UUID processId;

	@Enumerated(EnumType.STRING)
	@Column(name = "process_type", nullable = false, length = 50)
	private ProcessType processType;

	@Enumerated(EnumType.STRING)
	@Column(name = "process_state", nullable = false, length = 50)
	private ProcessState processState;

	@Enumerated(EnumType.STRING)
	@Column(name = "current_step", nullable = false, length = 100)
	private ProcessStep currentStep;

	@Column(name = "state_changed_at", nullable = false)
	private Instant stateChangedAt;

	@Column(name = "retry_count", nullable = false)
	private int retryCount = 0;

	@Column(name = "max_retries", nullable = false)
	private int maxRetries;

	@Column(name = "max_process_duration_in_seconds", nullable = false)
	private long maxProcessDurationInSeconds;

	@Convert(converter = ProcessEventListConverter.class)
	@Column(name = "events", columnDefinition = "jsonb")
	private List<ProcessIntegrationEvent> events = new ArrayList<>();

	@Convert(converter = ProcessEventListConverter.class)
	@Column(name = "uncommitted_events", columnDefinition = "jsonb")
	private List<ProcessIntegrationEvent> uncommittedEvents = new ArrayList<>();

	@Column(name = "correlation_id", nullable = false, length = 255)
	private String correlationId;

	@Column(name = "paused", nullable = false)
	private boolean paused = false;

	@Version
	@Column(name = "version", nullable = false)
	private Long version;

	@CreationTimestamp
	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@UpdateTimestamp
	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected ProcessPersistenceEntity () {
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
		List<ProcessIntegrationEvent> events,
		List<ProcessIntegrationEvent> uncommittedEvents,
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
		this.events = events != null ? new ArrayList<>(events) : new ArrayList<>();
		this.uncommittedEvents = uncommittedEvents != null ? new ArrayList<>(uncommittedEvents) : new ArrayList<>();
		this.correlationId = correlationId;
		this.paused = paused;
		this.version = version;
		this.createdAt = createdAt;
		this.updatedAt = updatedAt;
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

	public int getRetryCount () {
		return retryCount;
	}

	public int getMaxRetries () {
		return maxRetries;
	}

	public long getMaxProcessDurationInSeconds () {
		return maxProcessDurationInSeconds;
	}

	public List<ProcessIntegrationEvent> getEvents () {
		return Collections.unmodifiableList(events);
	}

	public List<ProcessIntegrationEvent> getUncommittedEvents () {
		return Collections.unmodifiableList(uncommittedEvents);
	}

	public String getCorrelationId () {
		return correlationId;
	}

	public boolean isPaused () {
		return paused;
	}

	public Long getVersion () {
		return version;
	}

	public Instant getCreatedAt () {
		return createdAt;
	}

	public Instant getUpdatedAt () {
		return updatedAt;
	}

	public void setProcessId (UUID processId) {
		this.processId = processId;
	}

	public void setProcessType (ProcessType processType) {
		this.processType = processType;
	}

	public void setProcessState (ProcessState processState) {
		this.processState = processState;
	}

	public void setCurrentStep (ProcessStep currentStep) {
		this.currentStep = currentStep;
	}

	public void setStateChangedAt (Instant stateChangedAt) {
		this.stateChangedAt = stateChangedAt;
	}

	public void setRetryCount (int retryCount) {
		this.retryCount = retryCount;
	}

	public void setMaxRetries (int maxRetries) {
		this.maxRetries = maxRetries;
	}

	public void setMaxProcessDurationInSeconds (long maxProcessDurationInSeconds) {
		this.maxProcessDurationInSeconds = maxProcessDurationInSeconds;
	}

	public void setEvents (List<ProcessIntegrationEvent> events) {
		this.events = events != null ? new ArrayList<>(events) : new ArrayList<>();
	}

	public void setUncommittedEvents (List<ProcessIntegrationEvent> uncommittedEvents) {
		this.uncommittedEvents = uncommittedEvents != null ? new ArrayList<>(uncommittedEvents) : new ArrayList<>();
	}

	public void setCorrelationId (String correlationId) {
		this.correlationId = correlationId;
	}

	public void setPaused (boolean paused) {
		this.paused = paused;
	}

	public void setVersion (Long version) {
		this.version = version;
	}

	public void setCreatedAt (Instant createdAt) {
		this.createdAt = createdAt;
	}

	public void setUpdatedAt (Instant updatedAt) {
		this.updatedAt = updatedAt;
	}

	@Override
	public boolean equals (Object o) {
		if (this == o) return true;

		if (!(o instanceof ProcessPersistenceEntity that)) return false;

		return processId != null && processId.equals(that.processId);
	}

	@Override
	public int hashCode () {
		return getClass().hashCode();
	}

	@Override
	public String toString () {
		return "ProcessPersistenceEntity{" +
			"processId=" + processId +
			", processType=" + processType +
			", processState=" + processState +
			", currentStep=" + currentStep +
			", retryCount=" + retryCount +
			", paused=" + paused +
			", version=" + version +
			'}';
	}
}