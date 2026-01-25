package com.miqu3iasg.process_orchestrator_service.infrastructure.adapter.out.persistence.converter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.jsontype.NamedType;
import com.miqu3iasg.process_orchestrator_service.domain.event.ProcessEvent;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

@Converter(autoApply = false)
public class ProcessEventListConverter implements AttributeConverter<List<ProcessEvent>, String> {
	private static final Logger log = LoggerFactory.getLogger(ProcessEventListConverter.class);
	private static final TypeReference<List<ProcessEvent>> TYPE_REF = new TypeReference<>() { };

	private final ObjectMapper mapper;

	public ProcessEventListConverter (ObjectMapper mapper) {
		this.mapper = (mapper != null ? mapper.copy() : new ObjectMapper());

		this.mapper.registerSubtypes(
			new NamedType(ProcessEvent.ProcessStarted.class, "process_started"),
			new NamedType(ProcessEvent.StepAdvanced.class, "step_advanced"),
			new NamedType(ProcessEvent.ProcessFailed.class, "process_failed"),
			new NamedType(ProcessEvent.ProcessCompleted.class, "process_completed"),
			new NamedType(ProcessEvent.ProcessCancelled.class, "process_cancelled"),
			new NamedType(ProcessEvent.ProcessPaused.class, "process_paused"),
			new NamedType(ProcessEvent.ProcessResumed.class, "process_resumed"),
			new NamedType(ProcessEvent.RetryScheduled.class, "retry_scheduled")
			// Register other events classes here as needed
		);

		log.debug("ProcessEventListConverter initialized with custom ObjectMapper");
	}

	@Override
	public String convertToDatabaseColumn (List<ProcessEvent> events) {
		if (events == null) return null;

		log.debug("Serializing ProcessEvent list (size={})", events.size());

		try {
			return mapper.writeValueAsString(events);
		} catch (JsonProcessingException e) {
			log.error("Failed to serialize ProcessEvent list (size={})", events.size(), e);

			throw new IllegalStateException("Failed to serialize ProcessEvent list to JSON", e);
		}
	}

	@Override
	public List<ProcessEvent> convertToEntityAttribute (String dbData) {
		if (dbData == null || dbData.isEmpty()) return null;

		log.debug("Deserializing ProcessEvent list from JSON (length={})", dbData.length());

		try {
			return mapper.readValue(dbData, TYPE_REF);
		} catch (JsonMappingException e) {
			throw new RuntimeException(e);
		} catch (JsonProcessingException e) {
			log.error("Failed to deserialize ProcessEvent list from JSON", e);

			throw new IllegalStateException("Failed to deserialize ProcessEvent list from JSON", e);
		}
	}
}