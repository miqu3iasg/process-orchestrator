package com.miqu3iasg.process_orchestrator_service.infrastructure.adapter.out.persistence.converter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.jsontype.NamedType;
import com.miqu3iasg.process_orchestrator_service.application.event.ProcessIntegrationEvent;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collections;
import java.util.List;

@Converter
public class ProcessEventListConverter implements AttributeConverter<List<ProcessIntegrationEvent>, String> {
	private static final Logger log = LoggerFactory.getLogger(ProcessEventListConverter.class);
	private static final TypeReference<List<ProcessIntegrationEvent>> TYPE_REF = new TypeReference<>() { };

	private final ObjectMapper mapper;

	public ProcessEventListConverter (ObjectMapper mapper) {
		this.mapper = (mapper != null ? mapper.copy() : new ObjectMapper());

		this.mapper.registerSubtypes(
			new NamedType(ProcessIntegrationEvent.ProcessStarted.class, "process_started"),
			new NamedType(ProcessIntegrationEvent.StepAdvanced.class, "step_advanced"),
			new NamedType(ProcessIntegrationEvent.ProcessFailed.class, "process_failed"),
			new NamedType(ProcessIntegrationEvent.ProcessCompleted.class, "process_completed"),
			new NamedType(ProcessIntegrationEvent.ProcessCancelled.class, "process_cancelled"),
			new NamedType(ProcessIntegrationEvent.ProcessPaused.class, "process_paused"),
			new NamedType(ProcessIntegrationEvent.ProcessResumed.class, "process_resumed"),
			new NamedType(ProcessIntegrationEvent.RetryScheduled.class, "retry_scheduled")
		);

		log.debug("ProcessEventListConverter initialized with custom ObjectMapper");
	}

	@Override
	public String convertToDatabaseColumn (List<ProcessIntegrationEvent> events) {
		if (events == null || events.isEmpty()) {
			return null;
		}

		log.debug("Serializing ProcessIntegrationEvent list (size={})", events.size());

		try {
			return mapper.writeValueAsString(events);
		} catch (JsonProcessingException e) {
			log.error("Failed to serialize ProcessIntegrationEvent list (size={})", events.size(), e);

			throw new IllegalStateException("Failed to serialize ProcessIntegrationEvent list to JSON", e);
		}
	}

	@Override
	public List<ProcessIntegrationEvent> convertToEntityAttribute (String dbData) {
		if (dbData == null || dbData.trim().isEmpty()) {
			return Collections.emptyList();
		}

		log.debug("Deserializing ProcessIntegrationEvent list from JSON (length={})", dbData.length());

		try {
			List<ProcessIntegrationEvent> events = mapper.readValue(dbData, TYPE_REF);

			return events != null ? events : Collections.emptyList();
		} catch (JsonProcessingException e) {
			log.error("Failed to deserialize ProcessIntegrationEvent list from JSON: {}", dbData, e);

			throw new IllegalStateException("Failed to deserialize ProcessIntegrationEvent list from JSON", e);
		}
	}
}