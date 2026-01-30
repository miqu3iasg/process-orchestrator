package com.miqu3iasg.process_orchestrator_service.infrastructure.adapter.out.messaging.config;

import com.miqu3iasg.process_orchestrator_service.infrastructure.adapter.out.messaging.exception.AwsMessagingException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sns.model.*;

import java.util.Objects;

public class SnsTopicManager {
	private static final Logger log = LoggerFactory.getLogger(SnsTopicManager.class);

	private final SnsClient snsClient;

	public SnsTopicManager (SnsClient snsClient) {
		this.snsClient = Objects.requireNonNull(snsClient, "SnsClient cannot be null");
	}

	public String createOrGetTopic (String topicName) {
		Objects.requireNonNull(topicName, "Topic name cannot be null");

		try {
			CreateTopicRequest request = CreateTopicRequest.builder()
				.name(topicName)
				.build();

			CreateTopicResponse response = snsClient.createTopic(request);

			String topicArn = response.topicArn();

			log.info("SNS topic ready: {} -> {}", topicName, topicArn);

			return topicArn;

		} catch (SnsException e) {
			log.error("Failed to create/verify SNS topic: {}", topicName, e);

			throw new AwsMessagingException("Failed to create/verify SNS topic: " + topicName, e);
		}
	}

	public String getTopicArn (String topicName) {
		Objects.requireNonNull(topicName, "Topic name cannot be null");

		try {
			ListTopicsResponse response = snsClient.listTopics();

			String topicArn = response.topics().stream()
				.map(Topic::topicArn)
				.filter(arn -> arn.endsWith(":" + topicName))
				.findFirst()
				.orElse(null);

			if (topicArn == null) {
				topicArn = findTopicWithPagination(topicName);
			}

			if (topicArn == null) {
				throw new AwsMessagingException("Topic not found: " + topicName);
			}

			log.debug("Found topic ARN: {} -> {}", topicName, topicArn);

			return topicArn;

		} catch (SnsException e) {
			log.error("Failed to get topic ARN for: {}", topicName, e);

			throw new AwsMessagingException("Failed to get topic ARN for: " + topicName, e);
		}
	}

	private String findTopicWithPagination (String topicName) {
		String nextToken = null;

		do {
			ListTopicsRequest.Builder requestBuilder = ListTopicsRequest.builder();

			if (nextToken != null) {
				requestBuilder.nextToken(nextToken);
			}

			ListTopicsResponse response = snsClient.listTopics(requestBuilder.build());

			String found = response.topics().stream()
				.map(Topic::topicArn)
				.filter(arn -> arn.endsWith(":" + topicName))
				.findFirst()
				.orElse(null);

			if (found != null) {
				return found;
			}

			nextToken = response.nextToken();

		} while (nextToken != null);

		return null;
	}

	public boolean topicExists (String topicArn) {
		Objects.requireNonNull(topicArn, "Topic ARN cannot be null");

		try {
			GetTopicAttributesRequest request = GetTopicAttributesRequest.builder()
				.topicArn(topicArn)
				.build();

			snsClient.getTopicAttributes(request);

			return true;

		} catch (NotFoundException e) {
			log.debug("Topic not found: {}", topicArn);

			return false;
		} catch (SnsException e) {
			log.warn("Error checking topic existence: {}", topicArn, e);

			return false;
		}
	}
}