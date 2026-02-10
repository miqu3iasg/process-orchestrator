package com.miqu3iasg.process_orchestrator_service.infrastructure.adapter.out.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.miqu3iasg.process_orchestrator_service.application.port.out.messaging.EventPublisherPort;
import com.miqu3iasg.process_orchestrator_service.domain.event.ProcessEvent;
import com.miqu3iasg.process_orchestrator_service.infrastructure.adapter.out.messaging.config.AwsMessagingInfrastructureConfig;
import com.miqu3iasg.process_orchestrator_service.infrastructure.adapter.out.messaging.exception.EventPublishException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sns.model.MessageAttributeValue;
import software.amazon.awssdk.services.sns.model.PublishRequest;
import software.amazon.awssdk.services.sns.model.PublishResponse;
import software.amazon.awssdk.services.sns.model.SnsException;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

// TODO: Create tests for this
@Component
public class SnsEventPublisherAdapter implements EventPublisherPort {

	private static final Logger log = LoggerFactory.getLogger(SnsEventPublisherAdapter.class);

	private static final int SNS_MAX_PUBLISHABLE_MESSAGE_SIZE_BYTES = 256 * 1024;
	private static final String SNS_MESSAGE_SIZE_LIMIT_EXCEEDED_ERROR = "Message exceeds AWS SNS maximum publishable size";

	private final SnsClient snsClient;
	private final ObjectMapper objectMapper;
	private final AwsMessagingInfrastructureConfig awsMessagingInfrastructureConfig;

	public SnsEventPublisherAdapter (
		SnsClient snsClient,
		ObjectMapper objectMapper,
		AwsMessagingInfrastructureConfig awsMessagingInfrastructureConfig
	) {
		this.snsClient = snsClient;
		this.objectMapper = objectMapper;
		this.awsMessagingInfrastructureConfig = awsMessagingInfrastructureConfig;
	}


	@Override
	public void publish (ProcessEvent event) {
		try {
			requireNonNullEventFields(event);

			String topicArn = awsMessagingInfrastructureConfig.getProcessActionRequestedTopicArn();

			String messageBody = serializeEvent(event);

			ensureSnsMessageSizeWithinLimit(messageBody, event);

			Map<String, MessageAttributeValue> messageAttributes = buildMessageAttributes(event);

			PublishRequest publishRequest = PublishRequest.builder()
				.topicArn(topicArn)
				.message(messageBody)
				.messageAttributes(messageAttributes)
				.build();

			PublishResponse response = snsClient.publish(publishRequest);

			log.info("Successfully published event - Type: {}, ProcessId: {}, MessageId: {}, CorrelationId: {}, MessageSize: {}bytes",
				event.getClass().getSimpleName(),
				event.processId(),
				response.messageId(),
				event.correlationId(),
				messageBody.length()
			);

		} catch (JsonProcessingException e) {
			log.error("Serialization failure - ProcessId: {}, CorrelationId: {}, EventType: {}",
				event.processId(),
				event.correlationId(),
				event.getClass().getSimpleName(),
				e
			);

			throw new EventPublishException(
				"Failed to serialize event",
				e,
				event,
				EventPublishException.FailureType.SERIALIZATION
			);

		} catch (SnsException e) {
			String errorCode = e.awsErrorDetails() != null ? e.awsErrorDetails().errorCode() : "UNKNOWN";

			boolean isRetryable = isRetryableError(e);

			log.error("SNS publish failure - ProcessId: {}, CorrelationId: {}, ErrorCode: {}, Retryable: {}, StatusCode: {}",
				event.processId(),
				event.correlationId(),
				errorCode,
				isRetryable,
				e.statusCode(),
				e
			);

			throw new EventPublishException(
				"Failed to publish event to SNS",
				e,
				event,
				isRetryable
					? EventPublishException.FailureType.RETRYABLE_SNS
					: EventPublishException.FailureType.NON_RETRYABLE_SNS
			);

		} catch (Exception e) {
			log.error("Unexpected error publishing event - ProcessId: {}, CorrelationId: {}, EventType: {}",
				event.processId(),
				event.correlationId(),
				event.getClass().getSimpleName(),
				e
			);

			throw new EventPublishException(
				"Unexpected error during event publishing",
				e,
				event,
				EventPublishException.FailureType.UNKNOWN
			);
		}
	}

	private void requireNonNullEventFields (ProcessEvent event) {
		Objects.requireNonNull(event, "Event cannot be null");
		Objects.requireNonNull(event.processId(), "Process ID cannot be null");
		Objects.requireNonNull(event.processType(), "Process type cannot be null");
		Objects.requireNonNull(event.correlationId(), "Correlation ID cannot be null");
		Objects.requireNonNull(event.occurredAt(), "Occurred timestamp cannot be null");
	}

	private String serializeEvent (ProcessEvent event) throws JsonProcessingException {
		try {
			return objectMapper.writeValueAsString(event);
		} catch (JsonProcessingException e) {
			log.debug(
				"Failed to serialize event: {}",
				event
					.toString()
					.substring(0, Math.min(500, event.toString().length()))
			);

			throw e;
		}
	}

	private void ensureSnsMessageSizeWithinLimit (String messageBody, ProcessEvent event) {
		int messageSize = messageBody.getBytes(StandardCharsets.UTF_8).length;

		if (messageSize > SNS_MAX_PUBLISHABLE_MESSAGE_SIZE_BYTES) {
			log.error("Message size violation - ProcessId: {}, Size: {}bytes, Limit: {}bytes, EventType: {}",
				event.processId(),
				messageSize,
				SNS_MAX_PUBLISHABLE_MESSAGE_SIZE_BYTES,
				event.getClass().getSimpleName()
			);

			throw new IllegalArgumentException(
				String.format(
					"%s: %d bytes (limit: %d)",
					SNS_MESSAGE_SIZE_LIMIT_EXCEEDED_ERROR,
					messageSize,
					SNS_MAX_PUBLISHABLE_MESSAGE_SIZE_BYTES
				)
			);
		}
	}

	private Map<String, MessageAttributeValue> buildMessageAttributes (ProcessEvent event) {
		Map<String, MessageAttributeValue> attributes = new HashMap<>();

		addStringAttribute(attributes, "eventType", event.getClass().getSimpleName());
		addStringAttribute(attributes, "processId", event.processId().toString());
		addStringAttribute(attributes, "processType", event.processType().name());
		addStringAttribute(attributes, "correlationId", event.correlationId());
		addStringAttribute(attributes, "occurredAt", event.occurredAt().toString());
		addNumberAttribute(attributes, "timestamp", event.occurredAt().toEpochMilli());

		switch (event) {
			case ProcessEvent.ProcessFailed failed -> {
				addStringAttribute(attributes, "canRetry", String.valueOf(failed.canRetry()));
				addNumberAttribute(attributes, "retryCount", failed.retryCount());
				addStringAttribute(attributes, "failureReason", truncate(failed.reason(), 256));
			}

			case ProcessEvent.StepAdvanced advanced -> {
				addStringAttribute(attributes, "completedStep", advanced.completedStep().name());
				addStringAttribute(attributes, "nextStep", advanced.nextStep().name());
			}

			case ProcessEvent.RetryScheduled retry -> {
				addNumberAttribute(attributes, "attemptNumber", retry.attemptNumber());
			}

			case ProcessEvent.ProcessCancelled cancelled -> {
				addStringAttribute(attributes, "cancellationReason", truncate(cancelled.reason(), 256));
			}

			case ProcessEvent.ProcessPaused paused -> {
				addStringAttribute(attributes, "pauseReason", truncate(paused.reason(), 256));
			}

			default -> { } // No additional attributes
		}

		return attributes;
	}

	private void addStringAttribute (Map<String, MessageAttributeValue> attributes, String key, String value) {
		if (value != null && !value.isBlank()) {
			attributes.put(
				key,
				MessageAttributeValue.builder()
					.dataType("String")
					.stringValue(value)
					.build()
			);
		}
	}

	private void addNumberAttribute (Map<String, MessageAttributeValue> attributes, String key, Number value) {
		if (value != null) {
			attributes.put(
				key,
				MessageAttributeValue.builder()
				.dataType("Number")
				.stringValue(value.toString())
				.build()
			);
		}
	}

	private boolean isRetryableError (SnsException e) {
		if (e.awsErrorDetails() == null) {
			return false;
		}

		String errorCode = e.awsErrorDetails().errorCode();

		int statusCode = e.statusCode();

		return errorCode != null && (
			errorCode.equals("ServiceUnavailable") ||
				errorCode.equals("Throttling") ||
				errorCode.equals("RequestTimeout") ||
				errorCode.equals("InternalFailure") ||
				statusCode == 429 || // Too Many Requests
				statusCode == 500 || // Internal Server Error
				statusCode == 502 || // Bad Gateway
				statusCode == 503 || // Service Unavailable
				statusCode == 504    // Gateway Timeout
		);
	}

	private String truncate (String value, int maxLength) {
		if (value == null) {
			return null;
		}

		return value.length() > maxLength ? value.substring(0, maxLength) : value;
	}

	@Override
	public void publishAll (List<ProcessEvent> events) {
		events.forEach(this::publish);
	}
}
