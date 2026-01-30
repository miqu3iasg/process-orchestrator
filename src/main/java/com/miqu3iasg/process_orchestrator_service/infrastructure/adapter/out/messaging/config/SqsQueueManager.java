package com.miqu3iasg.process_orchestrator_service.infrastructure.adapter.out.messaging.config;

import com.miqu3iasg.process_orchestrator_service.infrastructure.adapter.out.messaging.exception.AwsMessagingException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public class SqsQueueManager {

	private static final Logger log = LoggerFactory.getLogger(SqsQueueManager.class);
	private static final String EMPTY_SQS_POLICY_JSON = "{\"Version\":\"2012-10-17\",\"Statement\":[]}";

	private final SqsClient sqsClient;
	private final AwsMessagingProperties properties;

	public SqsQueueManager (SqsClient sqsClient, AwsMessagingProperties properties) {
		this.sqsClient = Objects.requireNonNull(sqsClient, "SqsClient cannot be null");
		this.properties = Objects.requireNonNull(properties, "AwsMessagingProperties cannot be null");
	}

	public String createOrGetQueue (String queueName, String dlqArn) {
		Objects.requireNonNull(queueName, "Queue name cannot be null");

		try {
			Map<QueueAttributeName, String> attributes = buildQueueAttributes(dlqArn);

			CreateQueueRequest request = CreateQueueRequest.builder()
				.queueName(queueName)
				.attributes(attributes)
				.build();

			CreateQueueResponse response = sqsClient.createQueue(request);
			String queueUrl = response.queueUrl();

			String queueArn = getQueueArn(queueUrl);

			log.info("SQS queue ready: {} -> {} ({})", queueName, queueArn, queueUrl);

			return queueArn;
		} catch (SqsException e) {
			log.error("Failed to create/verify SQS queue: {}", queueName, e);

			throw new AwsMessagingException("Failed to create/verify SQS queue: " + queueName, e);
		}
	}

	private Map<QueueAttributeName, String> buildQueueAttributes (String dlqArn) {
		Map<QueueAttributeName, String> attributes = new HashMap<>();

		attributes.put(
			QueueAttributeName.VISIBILITY_TIMEOUT,
			String.valueOf(properties.getVisibilityTimeoutSeconds())
		);

		attributes.put(
			QueueAttributeName.MESSAGE_RETENTION_PERIOD,
			String.valueOf(properties.getMessageRetentionPeriodSeconds())
		);

		attributes.put(
			QueueAttributeName.RECEIVE_MESSAGE_WAIT_TIME_SECONDS,
			String.valueOf(properties.getReceiveMessageWaitTimeSeconds())
		);

		if (dlqArn != null && !dlqArn.trim().isEmpty()) {
			String redrivePolicy = buildRedrivePolicy(dlqArn);

			attributes.put(QueueAttributeName.REDRIVE_POLICY, redrivePolicy);

			log.debug("Added redrive policy for DLQ: {}", dlqArn);
		}

		return attributes;
	}

	private String buildRedrivePolicy (String dlqArn) {
		return String.format(
			"{\"deadLetterTargetArn\":\"%s\",\"maxReceiveCount\":%d}",
			dlqArn,
			properties.getRedriveMaxReceiveCount()
		);
	}

	public String getQueueUrl (String queueName) {
		Objects.requireNonNull(queueName, "Queue name cannot be null");

		try {
			GetQueueUrlRequest request = GetQueueUrlRequest.builder()
				.queueName(queueName)
				.build();

			GetQueueUrlResponse response = sqsClient.getQueueUrl(request);
			String queueUrl = response.queueUrl();

			log.debug("Retrieved queue URL: {} -> {}", queueName, queueUrl);

			return queueUrl;
		} catch (QueueDoesNotExistException e) {
			log.error("Queue does not exist: {}", queueName);

			throw new AwsMessagingException("Queue does not exist: " + queueName, e);
		} catch (SqsException e) {
			log.error("Failed to get queue URL for: {}", queueName, e);

			throw new AwsMessagingException("Failed to get queue URL for: " + queueName, e);
		}
	}

	public String getQueueArn (String queueUrl) {
		Objects.requireNonNull(queueUrl, "Queue URL cannot be null");

		try {
			GetQueueAttributesRequest request = GetQueueAttributesRequest.builder()
				.queueUrl(queueUrl)
				.attributeNames(QueueAttributeName.QUEUE_ARN)
				.build();

			GetQueueAttributesResponse response = sqsClient.getQueueAttributes(request);

			String queueArn = response.attributes().get(QueueAttributeName.QUEUE_ARN);

			if (queueArn == null || queueArn.trim().isEmpty()) {
				throw new AwsMessagingException("Queue ARN not found for URL: " + queueUrl);
			}

			log.debug("Retrieved queue ARN: {} -> {}", queueUrl, queueArn);

			return queueArn;
		} catch (SqsException e) {
			log.error("Failed to get queue ARN for URL: {}", queueUrl, e);

			throw new AwsMessagingException("Failed to get queue ARN for URL: " + queueUrl, e);
		}
	}

	public String getQueuePolicy (String queueUrl) {
		Objects.requireNonNull(queueUrl, "Queue URL cannot be null");

		try {
			GetQueueAttributesRequest request = GetQueueAttributesRequest.builder()
				.queueUrl(queueUrl)
				.attributeNames(QueueAttributeName.POLICY)
				.build();

			GetQueueAttributesResponse response = sqsClient.getQueueAttributes(request);
			String policy = response.attributes().get(QueueAttributeName.POLICY);

			if (policy == null || policy.trim().isEmpty()) {
				return EMPTY_SQS_POLICY_JSON;
			}

			return policy;
		} catch (SqsException e) {
			log.error("Failed to get queue policy for URL: {}", queueUrl, e);

			throw new AwsMessagingException("Failed to get queue policy for URL: " + queueUrl, e);
		}
	}

	public void setQueuePolicy (String queueUrl, String policy) {
		Objects.requireNonNull(queueUrl, "Queue URL cannot be null");
		Objects.requireNonNull(policy, "Policy cannot be null");

		try {
			SetQueueAttributesRequest request = SetQueueAttributesRequest.builder()
				.queueUrl(queueUrl)
				.attributes(Map.of(QueueAttributeName.POLICY, policy))
				.build();

			sqsClient.setQueueAttributes(request);

			log.debug("Updated queue policy for: {}", queueUrl);
		} catch (SqsException e) {
			log.error("Failed to set queue policy for URL: {}", queueUrl, e);
			throw new AwsMessagingException("Failed to set queue policy for URL: " + queueUrl, e);
		}
	}

	public boolean queueExists (String queueName) {
		Objects.requireNonNull(queueName, "Queue name cannot be null");

		try {
			getQueueUrl(queueName);

			return true;
		} catch (AwsMessagingException e) {
			return false;
		}
	}
}