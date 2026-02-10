package com.miqu3iasg.process_orchestrator_service.infrastructure.adapter.out.persistence;

import com.miqu3iasg.process_orchestrator_service.application.exception.ProcessNotFoundException;
import com.miqu3iasg.process_orchestrator_service.application.port.out.persistence.ProcessRepositoryPort;
import com.miqu3iasg.process_orchestrator_service.domain.model.Process;
import com.miqu3iasg.process_orchestrator_service.domain.model.ProcessState;
import com.miqu3iasg.process_orchestrator_service.domain.model.ProcessType;
import com.miqu3iasg.process_orchestrator_service.infrastructure.adapter.out.persistence.entity.ProcessPersistenceEntity;
import com.miqu3iasg.process_orchestrator_service.infrastructure.adapter.out.persistence.jpa.ProcessJpaRepository;
import com.miqu3iasg.process_orchestrator_service.infrastructure.adapter.out.persistence.mapper.ProcessMapper;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
public class ProcessJpaRepositoryAdapter implements ProcessRepositoryPort {
	private final ProcessJpaRepository processJpaRepository;

	public ProcessJpaRepositoryAdapter (
		ProcessJpaRepository processJpaRepository
	) {
		this.processJpaRepository = processJpaRepository;
	}

	@Override
	public Process save (Process process) {
		ProcessPersistenceEntity entity = ProcessMapper.toPersistenceEntity(process);

		ProcessPersistenceEntity persistedEntity = processJpaRepository.save(entity);

		return ProcessMapper.toDomainEntity(persistedEntity);
	}

	@Override
	public Optional<Process> findById (UUID processId) {
		return processJpaRepository
			.findById(processId)
			.map(ProcessMapper::toDomainEntity);
	}

	@Override
	public Optional<Process> findByCorrelationId (String correlationId) {
		return processJpaRepository
			.findByCorrelationId(correlationId)
			.map(ProcessMapper::toDomainEntity);
	}

	@Override
	public List<Process> findByType (ProcessType type) {
		return processJpaRepository
			.findByProcessType(type)
			.stream()
			.map(ProcessMapper::toDomainEntity)
			.toList();
	}

	@Override
	public List<Process> findByState (ProcessState state) {
		return processJpaRepository
			.findByProcessState(state)
			.stream()
			.map(ProcessMapper::toDomainEntity)
			.toList();
	}

	@Override
	public List<Process> findByStateAndType (ProcessState state, ProcessType type) {
		return processJpaRepository
			.findByStateAndType(state, type)
			.stream()
			.map(ProcessMapper::toDomainEntity)
			.toList();
	}

	@Override
	public List<Process> findStaleProcesses (ProcessState state, Instant before) {
		return processJpaRepository
			.findStaleProcesses(state, before)
			.stream()
			.map(ProcessMapper::toDomainEntity)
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
