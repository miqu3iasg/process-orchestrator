package com.miqu3iasg.process_orchestrator_service.infrastructure.adapter.out.messaging.config;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.miqu3iasg.process_orchestrator_service.infrastructure.adapter.out.messaging.exception.AwsMessagingException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sns.model.*;
import software.amazon.awssdk.services.sqs.SqsClient;

import java.util.Objects;

public class SnsToSqsSubscriptionManager {
	private static final Logger log = LoggerFactory.getLogger(SnsToSqsSubscriptionManager.class);
	private static final String SNS_SERVICE_PRINCIPAL = "sns.amazonaws.com";
	private static final String SQS_SEND_MESSAGE_ACTION = "sqs:SendMessage";
	private static final String POLICY_VERSION = "2012-10-17";

	private final SnsClient snsClient;
	private final SqsQueueManager queueManager;
	private final ObjectMapper objectMapper;

	public SnsToSqsSubscriptionManager (SnsClient snsClient, SqsClient sqsClient, SqsQueueManager queueManager) {
		this.snsClient = Objects.requireNonNull(snsClient, "SnsClient cannot be null");
		this.queueManager = Objects.requireNonNull(queueManager, "SqsQueueManager cannot be null");
		this.objectMapper = new ObjectMapper();
		Objects.requireNonNull(sqsClient, "SqsClient cannot be null");
	}

	public void subscribeQueueToTopic (String queueArn, String topicArn, String queueUrl) {
		Objects.requireNonNull(queueArn, "Queue ARN cannot be null");
		Objects.requireNonNull(topicArn, "Topic ARN cannot be null");
		Objects.requireNonNull(queueUrl, "Queue URL cannot be null");

		try {
			if (isQueueSubscribedToTopic(queueArn, topicArn)) {
				log.info("Queue {} already subscribed to topic {}; skipping", queueArn, topicArn);
				return;
			}

			updateQueuePolicyForTopic(queueUrl, queueArn, topicArn);

			createSubscription(queueArn, topicArn);

			log.info("Successfully subscribed queue {} to topic {}", queueArn, topicArn);

		} catch (SnsException e) {
			log.error("Failed to subscribe queue to topic. queueArn={}, topicArn={}", queueArn, topicArn, e);

			throw new AwsMessagingException("Failed to subscribe queue to topic", e);
		}
	}

	private boolean isQueueSubscribedToTopic (String queueArn, String topicArn) {
		String nextToken = null;

		do {
			ListSubscriptionsByTopicRequest.Builder requestBuilder = ListSubscriptionsByTopicRequest.builder()
				.topicArn(topicArn);

			if (nextToken != null) {
				requestBuilder.nextToken(nextToken);
			}

			ListSubscriptionsByTopicResponse response = snsClient.listSubscriptionsByTopic(requestBuilder.build());

			boolean found = response.subscriptions().stream()
				.anyMatch(sub -> sub.endpoint().equals(queueArn));

			if (found) {
				return true;
			}

			nextToken = response.nextToken();

		} while (nextToken != null);

		return false;
	}

	private void createSubscription (String queueArn, String topicArn) {
		SubscribeRequest request = SubscribeRequest.builder()
			.topicArn(topicArn)
			.protocol("sqs")
			.endpoint(queueArn)
			.build();

		SubscribeResponse response = snsClient.subscribe(request);

		log.debug("Created subscription: {} (subscription ARN: {})", queueArn, response.subscriptionArn());
	}

	private void updateQueuePolicyForTopic (String queueUrl, String queueArn, String topicArn) {
		try {
			String currentPolicyJson = queueManager.getQueuePolicy(queueUrl);

			JsonNode policyNode = objectMapper.readTree(currentPolicyJson);
			ArrayNode statements = (ArrayNode) policyNode.get("Statement");

			if (hasStatementForTopic(statements, topicArn)) {
				log.debug("Queue policy already includes statement for topic: {}", topicArn);

				return;
			}

			JsonNode newStatement = buildSnsStatement(queueArn, topicArn);

			statements.add(newStatement);

			String updatedPolicyJson = objectMapper.writeValueAsString(policyNode);

			queueManager.setQueuePolicy(queueUrl, updatedPolicyJson);

			log.info("Updated queue policy for {} to allow messages from topic {}", queueArn, topicArn);

		} catch (JsonProcessingException e) {
			log.error("Failed to parse/serialize queue policy. queueArn={}, topicArn={}", queueArn, topicArn, e);

			throw new AwsMessagingException("Failed to update queue policy", e);
		}
	}

	private boolean hasStatementForTopic (ArrayNode statements, String topicArn) {
		for (JsonNode statement : statements) {
			JsonNode condition = statement.path("Condition");
			JsonNode arnEquals = condition.path("ArnEquals");
			JsonNode sourceArn = arnEquals.path("aws:SourceArn");

			if (sourceArn.asText().equals(topicArn)) {
				log.debug("Found existing policy statement for topic: {}", topicArn);

				return true;
			}
		}

		return false;
	}

	/**
	 * Builds a policy statement that allows SNS to send messages to the queue.
	 * <p>
	 * Example statement:
	 * {
	 * "Effect": "Allow",
	 * "Principal": {"Service": "sns.amazonaws.com"},
	 * "Action": "sqs:SendMessage",
	 * "Resource": "<queue-arn>",
	 * "Condition": {
	 * "ArnEquals": {
	 * "aws:SourceArn": "<topic-arn>"
	 * }
	 * }
	 * }
	 */
	private JsonNode buildSnsStatement (String queueArn, String topicArn) {
		ObjectNode statement = objectMapper.createObjectNode();

		statement.put("Effect", "Allow");

		ObjectNode principal = statement.putObject("Principal");
		principal.put("Service", SNS_SERVICE_PRINCIPAL);

		statement.put("Action", SQS_SEND_MESSAGE_ACTION);
		statement.put("Resource", queueArn);

		ObjectNode condition = statement.putObject("Condition");
		ObjectNode arnEquals = condition.putObject("ArnEquals");
		arnEquals.put("aws:SourceArn", topicArn);

		return statement;
	}

	public void unsubscribe (String subscriptionArn) {
		Objects.requireNonNull(subscriptionArn, "Subscription ARN cannot be null");

		try {
			UnsubscribeRequest request = UnsubscribeRequest.builder()
				.subscriptionArn(subscriptionArn)
				.build();

			snsClient.unsubscribe(request);
			log.info("Unsubscribed: {}", subscriptionArn);

		} catch (SnsException e) {
			log.error("Failed to unsubscribe: {}", subscriptionArn, e);

			throw new AwsMessagingException("Failed to unsubscribe: " + subscriptionArn, e);
		}
	}

	public String getSubscriptionArn (String queueArn, String topicArn) {
		Objects.requireNonNull(queueArn, "Queue ARN cannot be null");
		Objects.requireNonNull(topicArn, "Topic ARN cannot be null");

		String nextToken = null;

		do {
			ListSubscriptionsByTopicRequest.Builder requestBuilder = ListSubscriptionsByTopicRequest.builder()
				.topicArn(topicArn);

			if (nextToken != null) {
				requestBuilder.nextToken(nextToken);
			}

			ListSubscriptionsByTopicResponse response = snsClient.listSubscriptionsByTopic(requestBuilder.build());

			String subscriptionArn = response.subscriptions().stream()
				.filter(sub -> sub.endpoint().equals(queueArn))
				.map(Subscription::subscriptionArn)
				.findFirst()
				.orElse(null);

			if (subscriptionArn != null) {
				return subscriptionArn;
			}

			nextToken = response.nextToken();

		} while (nextToken != null);

		return null;
	}
}