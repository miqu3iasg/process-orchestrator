package com.miqu3iasg.process_orchestrator_service.application.service;

import com.miqu3iasg.process_orchestrator_service.application.command.GetProcessQuery;
import com.miqu3iasg.process_orchestrator_service.application.exception.ProcessNotFoundException;
import com.miqu3iasg.process_orchestrator_service.application.port.in.GetProcessUseCase;
import com.miqu3iasg.process_orchestrator_service.application.port.out.persistence.ProcessRepositoryPort;
import com.miqu3iasg.process_orchestrator_service.domain.model.Process;
import com.miqu3iasg.process_orchestrator_service.domain.model.ProcessSnapshot;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ProcessQueryService implements GetProcessUseCase {

	private static final Logger log = LoggerFactory.getLogger(ProcessQueryService.class);

	private final ProcessRepositoryPort processRepository;

	public ProcessQueryService (ProcessRepositoryPort processRepository) {
		this.processRepository = processRepository;
	}

	@Override
	@Cacheable(value = "processes", key = "#command.processId()", unless = "#result == null")
	public ProcessSnapshot getProcess (GetProcessQuery query) {
		log.debug("Querying process: processId={}", query.processId());

		return processRepository
			.findById(query.processId())
			.map(Process::snapshot)
			.orElseThrow(() -> new ProcessNotFoundException(query.processId()));
	}
}

// TODO: Use two databases, one for read and other for write