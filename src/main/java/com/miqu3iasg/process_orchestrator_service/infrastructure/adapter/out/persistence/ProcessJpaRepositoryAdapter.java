package com.miqu3iasg.process_orchestrator_service.infrastructure.adapter.out.persistence;

import com.miqu3iasg.process_orchestrator_service.application.exception.ProcessNotFoundException;
import com.miqu3iasg.process_orchestrator_service.application.port.out.persistence.ProcessRepositoryPort;
import com.miqu3iasg.process_orchestrator_service.domain.model.OnboardingProcess;
import com.miqu3iasg.process_orchestrator_service.domain.model.ProcessState;
import com.miqu3iasg.process_orchestrator_service.domain.model.ProcessType;
import com.miqu3iasg.process_orchestrator_service.infrastructure.adapter.out.persistence.entity.ProcessPersistenceEntity;
import com.miqu3iasg.process_orchestrator_service.infrastructure.adapter.out.persistence.jpa.ProcessJpaRepository;
import com.miqu3iasg.process_orchestrator_service.infrastructure.adapter.out.persistence.mapper.ProcessPersistenceEntityMapper;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
public class ProcessJpaRepositoryAdapter implements ProcessRepositoryPort {
	private final ProcessPersistenceEntityMapper processPersistenceEntityMapper;
	private final ProcessJpaRepository processJpaRepository;

	public ProcessJpaRepositoryAdapter (
		ProcessPersistenceEntityMapper processPersistenceEntityMapper,
		ProcessJpaRepository processJpaRepository
	) {
		this.processPersistenceEntityMapper = processPersistenceEntityMapper;
		this.processJpaRepository = processJpaRepository;
	}

	@Override
	public OnboardingProcess save (OnboardingProcess process) {
		ProcessPersistenceEntity entity = processPersistenceEntityMapper.toPersistenceEntity(process);

		ProcessPersistenceEntity persistedEntity = processJpaRepository.save(entity);

		return processPersistenceEntityMapper.toDomain(persistedEntity);
	}

	@Override
	public Optional<OnboardingProcess> findById (UUID processId) {
		return processJpaRepository
			.findById(processId)
			.map(processPersistenceEntityMapper::toDomain);
	}

	@Override
	public List<OnboardingProcess> findByType (ProcessType type) {
		return processJpaRepository
			.findByProcessType(type)
			.stream()
			.map(processPersistenceEntityMapper::toDomain)
			.toList();
	}

	@Override
	public List<OnboardingProcess> findByState (ProcessState state) {
		return processJpaRepository
			.findByProcessState(state)
			.stream()
			.map(processPersistenceEntityMapper::toDomain)
			.toList();
	}

	@Override
	public List<OnboardingProcess> findByStateAndType (ProcessState state, ProcessType type) {
		return processJpaRepository
			.findByStateAndType(state, type)
			.stream()
			.map(processPersistenceEntityMapper::toDomain)
			.toList();
	}

	@Override
	public List<OnboardingProcess> findStaleProcesses (ProcessState state, Instant before) {
		return processJpaRepository
			.findStaleProcesses(state, before)
			.stream()
			.map(processPersistenceEntityMapper::toDomain)
			.toList();
	}

	@Override
	public boolean existsById (UUID processId) {
		return processJpaRepository.existsByProcessId(processId);
	}

	@Override
	public void delete (UUID processId) {
		boolean isExistingEntity = processJpaRepository.existsById(processId);

		if (!isExistingEntity) {
			throw new ProcessNotFoundException("Process not found.", processId);
		}

		processJpaRepository.deleteById(processId);
	}

	@Override
	public long countByState (ProcessState state) {
		return processJpaRepository.countByProcessState(state);
	}
}