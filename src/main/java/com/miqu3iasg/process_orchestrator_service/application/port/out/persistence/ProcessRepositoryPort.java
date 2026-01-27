package com.miqu3iasg.process_orchestrator_service.application.port.out.persistence;

import com.miqu3iasg.process_orchestrator_service.domain.model.OnboardingProcess;
import com.miqu3iasg.process_orchestrator_service.domain.model.ProcessState;
import com.miqu3iasg.process_orchestrator_service.domain.model.ProcessType;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProcessRepositoryPort {
	OnboardingProcess save (OnboardingProcess process);

	Optional<OnboardingProcess> findById (UUID processId);

	List<OnboardingProcess> findByType (ProcessType type);

	List<OnboardingProcess> findByState (ProcessState state);

	List<OnboardingProcess> findByStateAndType (ProcessState state, ProcessType type);

	List<OnboardingProcess> findStaleProcesses (ProcessState state, Instant before);

	boolean existsById (UUID processId);

	void delete (UUID processId);

	long countByState (ProcessState state);
}