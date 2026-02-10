package com.miqu3iasg.process_orchestrator_service.application.port.out.persistence;

import com.miqu3iasg.process_orchestrator_service.domain.model.Process;
import com.miqu3iasg.process_orchestrator_service.domain.model.ProcessState;
import com.miqu3iasg.process_orchestrator_service.domain.model.ProcessType;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProcessRepositoryPort {
	Process save (Process process);

	Optional<Process> findById (UUID processId);

	Optional<Process> findByCorrelationId (String correlationId);

	List<Process> findByType (ProcessType type);

	List<Process> findByState (ProcessState state);

	List<Process> findByStateAndType (ProcessState state, ProcessType type);

	List<Process> findStaleProcesses (ProcessState state, Instant before);

	boolean existsById (UUID processId);

	void delete (UUID processId);

	long countByState (ProcessState state);
}