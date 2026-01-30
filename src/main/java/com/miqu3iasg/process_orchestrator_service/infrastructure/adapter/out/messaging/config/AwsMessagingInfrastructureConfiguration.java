package com.miqu3iasg.process_orchestrator_service.infrastructure.adapter.out.messaging.config;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

@Configuration
public class AwsMessagingInfrastructureConfiguration {
	private static final Logger log = LoggerFactory.getLogger(AwsMessagingInfrastructureConfiguration.class);

	private final AwsMessagingProperties properties;
	private final SnsTopicManager topicManager;
	private final SqsQueueManager queueManager;
	private final SnsToSqsSubscriptionManager snsToSqsSubscriptionManager;

	private final Map<String, String> topicArn = new ConcurrentHashMap<>();
	private final Map<String, String> queueUrl = new ConcurrentHashMap<>();
	private final Map<String, String> queueArn = new ConcurrentHashMap<>();

	private final List<MessagingConfig> messagingConfigs = new ArrayList<>();

	private volatile boolean initialized = false;

	public AwsMessagingInfrastructureConfiguration (
		AwsMessagingProperties properties,
		SnsTopicManager topicManager,
		SqsQueueManager queueManager,
		SnsToSqsSubscriptionManager snsToSqsSubscriptionManager
	) {
		this.properties = Objects.requireNonNull(properties, "AwsMessagingProperties cannot be null");
		this.topicManager = Objects.requireNonNull(topicManager, "SnsTopicManager cannot be null");
		this.queueManager = Objects.requireNonNull(queueManager, "SqsQueueManager cannot be null");
		this.snsToSqsSubscriptionManager = Objects.requireNonNull(snsToSqsSubscriptionManager,
			"SnsToSqsSubscriptionManager cannot be null");
	}

	@PostConstruct
	public void initialize () {
		if (initialized) {
			log.warn("TopicAndQueueConfig already initialized, skipping");

			return;
		}

		try {
			validateConfiguration();
			setupMessagingConfigs();

			if (properties.isAutoCreate()) {
				log.info("Auto-create enabled: Initializing AWS messaging infrastructure...");

				createInfrastructure();

				log.info("AWS messaging infrastructure initialized successfully");
			} else {
				log.info("Auto-create disabled: Loading existing AWS resources...");

				loadExistingResources();

				log.info("Existing AWS resources loaded successfully");
			}

			initialized = true;
		} catch (Exception e) {
			log.error("Failed to initialize AWS messaging infrastructure", e);

			throw new IllegalStateException("AWS messaging infrastructure initialization failed", e);
		}
	}

	private void validateConfiguration () {
		log.debug("Validating AWS messaging configuration...");

		validateNotBlank(properties.getProcessActionRequestedTopicName(), "processActionRequestedTopicName");
		validateNotBlank(properties.getProcessStateChangedTopicName(), "processStateChangedTopicName");

		validateNotBlank(properties.getProcessActionRequestedQueueName(), "processActionRequestedQueueName");
		validateNotBlank(properties.getProcessStateChangedQueueName(), "processStateChangedQueueName");

		validateNotBlank(properties.getProcessActionRequestedDlqName(), "processActionRequestedDlqName");
		validateNotBlank(properties.getProcessStateChangedDlqName(), "processStateChangedDlqName");

		validatePositive(properties.getVisibilityTimeoutSeconds(), "visibilityTimeoutSeconds", 1, 43200);
		validatePositive(properties.getMessageRetentionPeriodSeconds(), "messageRetentionPeriodSeconds", 60, 1209600);
		validatePositive(properties.getReceiveMessageWaitTimeSeconds(), "receiveMessageWaitTimeSeconds", 0, 20);
		validatePositive(properties.getRedriveMaxReceiveCount(), "redriveMaxReceiveCount", 1, 1000);

		log.debug("Configuration validation completed successfully");
	}

	private void validateNotBlank (String value, String fieldName) {
		if (value == null || value.trim().isEmpty()) {
			throw new IllegalArgumentException(fieldName + " cannot be null or empty");
		}
	}

	private void validatePositive (int value, String fieldName, int min, int max) {
		if (value < min || value > max) {
			throw new IllegalArgumentException(
				String.format("%s must be between %d and %d, but was %d", fieldName, min, max, value));
		}
	}

	private void setupMessagingConfigs () {
		messagingConfigs.add(new MessagingConfig(
			properties.getProcessActionRequestedTopicName(),
			properties.getProcessActionRequestedQueueName(),
			properties.getProcessActionRequestedDlqName()
		));

		messagingConfigs.add(new MessagingConfig(
			properties.getProcessStateChangedTopicName(),
			properties.getProcessStateChangedQueueName(),
			properties.getProcessStateChangedDlqName()
		));
	}

	private void createInfrastructure () {
		for (MessagingConfig config : messagingConfigs) {
			try {
				log.info("Processing messaging config: topic={}, queue={}, dlq={}",
					config.topicName(), config.queueName(), config.dlqName());

				String dlqArn = queueManager.createOrGetQueue(config.dlqName(), null);
				log.debug("DLQ ready: {} -> {}", config.dlqName(), dlqArn);

				String queueArn = queueManager.createOrGetQueue(config.queueName(), dlqArn);
				String queueUrl = queueManager.getQueueUrl(config.queueName());
				log.debug("Queue ready: {} -> {} ({})", config.queueName(), queueArn, queueUrl);

				String topicArn = topicManager.createOrGetTopic(config.topicName());
				log.debug("Topic ready: {} -> {}", config.topicName(), topicArn);

				snsToSqsSubscriptionManager.subscribeQueueToTopic(queueArn, topicArn, queueUrl);
				log.debug("Subscription verified: {} -> {}", topicArn, queueArn);

				this.topicArn.put(config.topicName(), topicArn);
				this.queueUrl.put(config.queueName(), queueUrl);
				this.queueArn.put(config.queueName(), queueArn);

				log.info("Successfully configured messaging infrastructure for {}", config.topicName());
			} catch (Exception e) {
				log.error("Failed to create infrastructure for config: {}", config, e);

				throw new RuntimeException("Infrastructure creation failed for: " + config.topicName(), e);
			}
		}

		log.info("All topics, queues, and subscriptions configured successfully");
	}

	private void loadExistingResources () {
		for (MessagingConfig config : messagingConfigs) {
			try {
				String queueUrl = queueManager.getQueueUrl(config.queueName());

				this.queueUrl.put(config.queueName(), queueUrl);

				log.debug("Loaded queue URL: {} -> {}", config.queueName(), queueUrl);

				String queueArn = queueManager.getQueueArn(queueUrl);

				this.queueArn.put(config.queueName(), queueArn);

				log.debug("Loaded queue ARN: {} -> {}", config.queueName(), queueArn);

				String topicArn = topicManager.getTopicArn(config.topicName());

				this.topicArn.put(config.topicName(), topicArn);

				log.debug("Loaded topic ARN: {} -> {}", config.topicName(), topicArn);

			} catch (Exception e) {
				log.error("Failed to load existing resources for config: {}", config, e);

				throw new RuntimeException("Failed to load existing resources for: " + config.topicName(), e);
			}
		}

		log.info("Successfully loaded all existing AWS resources");
	}

	@PreDestroy
	public void teardown () {
		log.info("Shutting down AwsMessagingInfrastructureConfiguration");

		topicArn.clear();
		queueUrl.clear();
		queueArn.clear();

		initialized = false;
	}

	public String getProcessActionRequestedTopicArn () {
		return getTopicArnOrLoad(properties.getProcessActionRequestedTopicName());
	}

	public String getProcessStateChangedTopicArn () {
		return getTopicArnOrLoad(properties.getProcessStateChangedTopicName());
	}

	public String getProcessActionRequestedQueueUrl () {
		return getQueueUrlOrLoad(properties.getProcessActionRequestedQueueName());
	}

	public String getProcessStateChangedQueueUrl () {
		return getQueueUrlOrLoad(properties.getProcessStateChangedQueueName());
	}

	private String getTopicArnOrLoad (String topicName) {
		return topicArn.computeIfAbsent(topicName, name -> {
			log.debug("Topic ARN not in cache, fetching: {}", name);

			return topicManager.getTopicArn(name);
		});
	}

	private String getQueueUrlOrLoad (String queueName) {
		return queueUrl.computeIfAbsent(queueName, name -> {
			log.debug("Queue URL not in cache, fetching: {}", name);

			return queueManager.getQueueUrl(name);
		});
	}

	private record MessagingConfig(
		String topicName,
		String queueName,
		String dlqName
	) {
		private MessagingConfig {
			Objects.requireNonNull(topicName, "topicName cannot be null");
			Objects.requireNonNull(queueName, "queueName cannot be null");
			Objects.requireNonNull(dlqName, "dlqName cannot be null");
		}
	}
}