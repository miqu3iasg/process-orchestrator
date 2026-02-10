package com.miqu3iasg.process_orchestrator_service.infrastructure.adapter.out.persistence.jpa;

import com.miqu3iasg.process_orchestrator_service.domain.model.ProcessState;
import com.miqu3iasg.process_orchestrator_service.domain.model.ProcessType;
import com.miqu3iasg.process_orchestrator_service.infrastructure.adapter.out.persistence.entity.ProcessPersistenceEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProcessJpaRepository extends JpaRepository<ProcessPersistenceEntity, UUID> {
	List<ProcessPersistenceEntity> findByProcessState (ProcessState state);

	List<ProcessPersistenceEntity> findByProcessType (ProcessType type);

	@Query("SELECT p FROM ProcessPersistenceEntity p WHERE p.processState = :state AND p.processType = :type")
	List<ProcessPersistenceEntity> findByStateAndType (
		@Param("state") ProcessState state,
		@Param("type") ProcessType type
	);

	long countByProcessState (ProcessState state);

	@Query("SELECT p FROM ProcessPersistenceEntity p WHERE p.processState = :state AND p.updatedAt < :before")
	List<ProcessPersistenceEntity> findStaleProcesses (
		@Param("state") ProcessState state,
		@Param("before") Instant before
	);

	boolean existsByProcessId (UUID processId);

	Optional<ProcessPersistenceEntity> findByCorrelationId (String correlationId);
}