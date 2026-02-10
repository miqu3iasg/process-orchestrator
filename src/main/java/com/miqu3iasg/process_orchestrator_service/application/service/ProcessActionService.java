package com.miqu3iasg.process_orchestrator_service.application.service;

import com.miqu3iasg.process_orchestrator_service.application.command.*;
import com.miqu3iasg.process_orchestrator_service.application.exception.DuplicateProcessException;
import com.miqu3iasg.process_orchestrator_service.application.exception.EventPublishingException;
import com.miqu3iasg.process_orchestrator_service.application.exception.ProcessNotFoundException;
import com.miqu3iasg.process_orchestrator_service.application.port.in.*;
import com.miqu3iasg.process_orchestrator_service.application.port.out.messaging.EventPublisherPort;
import com.miqu3iasg.process_orchestrator_service.application.port.out.persistence.ProcessRepositoryPort;
import com.miqu3iasg.process_orchestrator_service.domain.event.ProcessEvent;
import com.miqu3iasg.process_orchestrator_service.domain.model.Process;
import com.miqu3iasg.process_orchestrator_service.domain.model.ProcessSnapshot;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class ProcessActionService implements
	StartProcessUseCase,
	AdvanceProcessStepUseCase,
	CompleteProcessUseCase,
	CancelProcessUseCase,
	FailProcessUseCase,
	PauseProcessUseCase,
	ResumeProcessUseCase {

	private static final Logger log = LoggerFactory.getLogger(ProcessActionService.class);

	private final ProcessRepositoryPort processRepository;
	private final EventPublisherPort eventPublisher;

	public ProcessActionService (
		ProcessRepositoryPort processRepository,
		EventPublisherPort eventPublisher
	) {
		this.processRepository = processRepository;
		this.eventPublisher = eventPublisher;
	}

	@Override
	@Transactional
	public ProcessSnapshot startProcess (StartProcessCommand command) {
		log.info("Starting process: type={}, correlationId={}", command.processType(), command.correlationId());

		ensureProcessNotDuplicated(command.correlationId());

		Process process = Process.create(
			command.processType(),
			command.correlationId(),
			command.maxRetries(),
			command.maxProcessDurationInSeconds()
		);

		process = persistForIdGeneration(process);

		process.start();

		return saveAndPublishEvents(process, "started");
	}

	private Process persistForIdGeneration (Process process) {
		Process persisted = processRepository.save(process);

		log.debug("Process entity persisted with ID: {}", persisted.getProcessId());

		return persisted;
	}

	@Override
	@Transactional
	public ProcessSnapshot advanceProcessStep (AdvanceProcessStepCommand command) {
		log.info("Advancing process step: processId={}, targetStep={}", command.processId(), command.targetStep());

		Process process = findProcessOrThrow(command.processId());

		if (command.targetStep() != null) {
			process.advanceToStep(command.targetStep());

			log.info("Process advanced to specific step: processId={}, step={}", command.processId(), command.targetStep());
		} else {
			process.advanceToNextStep();

			log.info("Process advanced to next step: processId={}", command.processId());
		}

		return saveAndPublishEvents(process, "advanced");
	}

	@Override
	@Transactional
	public ProcessSnapshot completeProcess (CompleteProcessCommand command) {
		log.info("Completing process: processId={}", command.processId());

		Process process = findProcessOrThrow(command.processId());

		process.complete();

		return saveAndPublishEvents(process, "completed");
	}

	@Override
	@Transactional
	public ProcessSnapshot cancelProcess (CancelProcessCommand command) {
		log.info("Cancelling process: processId={}, reason={}", command.processId(), command.reason());

		Process process = findProcessOrThrow(command.processId());

		process.cancel(command.reason());

		return saveAndPublishEvents(process, "cancelled");
	}

	@Override
	@Transactional
	public ProcessSnapshot failProcess (FailProcessCommand command) {
		log.info("Failing process: processId={}, reason={}", command.processId(), command.reason());

		Process process = findProcessOrThrow(command.processId());

		process.fail(command.reason());

		return saveAndPublishEvents(process, "failed");
	}

	@Override
	@Transactional
	public ProcessSnapshot pauseProcess (PauseProcessCommand command) {
		log.info("Pausing process: processId={}, reason={}", command.processId(), command.reason());

		Process process = findProcessOrThrow(command.processId());

		process.pause(command.reason());

		return saveAndPublishEvents(process, "paused");
	}

	@Override
	@Transactional
	public ProcessSnapshot resumeProcess (ResumeProcessCommand command) {
		log.info("Resuming process: processId={}", command.processId());

		Process process = findProcessOrThrow(command.processId());

		process.resume();

		return saveAndPublishEvents(process, "resumed");
	}

	private Process findProcessOrThrow (UUID processId) {
		return processRepository
			.findById(processId)
			.orElseThrow(() -> new ProcessNotFoundException(processId));
	}


	private ProcessSnapshot saveAndPublishEvents (Process process, String operation) {
		List<ProcessEvent> eventsToPublish = extractAndClearEvents(process);
		int eventCount = eventsToPublish.size();

		if (eventCount == 0) {
			log.debug("Skipping persistence: no domain events to handle. processId={}, operation={}, state={}",
				process.getProcessId(),
				operation,
				process.getProcessState()
			);
			return process.snapshot();
		}

		log.debug(
			"Persisting process with pending domain events. processId={}, operation={}, eventCount={}, state={}",
			process.getProcessId(),
			operation,
			eventCount,
			process.getProcessState()
		);

		Process savedProcess = processRepository.save(process);

		log.info(
			"Process persisted successfully. processId={}, correlationId={}, operation={}, state={}",
			savedProcess.getProcessId(),
			savedProcess.getCorrelationId(),
			operation,
			savedProcess.getProcessState()
		);

		publishEvents(eventsToPublish, savedProcess.getProcessId());

		log.info(
			"Domain events published successfully. processId={}, correlationId={}, operation={}, eventCount={}",
			savedProcess.getProcessId(),
			savedProcess.getCorrelationId(),
			operation,
			eventCount
		);

		return savedProcess.snapshot();
	}

	private List<ProcessEvent> extractAndClearEvents (Process process) {
		List<ProcessEvent> events = List.copyOf(process.getPendingEvents());

		process.clearPendingEvents();

		return events;
	}

	private void publishEvents (List<ProcessEvent> events, UUID processId) {
		try {
			eventPublisher.publishAll(events);

			log.debug("Published {} event(s) for process: {}", events.size(), processId);
		} catch (Exception e) {
			log.error(
				"Critical: Failed to publish {} event(s) for process: {}",
				events.size(),
				processId,
				e
			);

			throw new EventPublishingException(
				String.format(
					"Failed to publish %d event(s) for process: %s. Transaction will be rolled back.",
					events.size(),
					processId
				),
				e
			);
		}
	}

	private void ensureProcessNotDuplicated (String correlationId) {
		processRepository.findByCorrelationId(correlationId)
			.ifPresent(existingProcess -> {
				log.warn(
					"Attempted to create duplicate process with correlationId: {}, existing processId: {}",
					correlationId,
					existingProcess.getProcessId()
				);

				throw new DuplicateProcessException(
					String.format("Process already exists with correlation ID: %s (processId: %s, state: %s)",
						correlationId,
						existingProcess.getProcessId(),
						existingProcess.getProcessState().toString())
				);
			});
	}
}
