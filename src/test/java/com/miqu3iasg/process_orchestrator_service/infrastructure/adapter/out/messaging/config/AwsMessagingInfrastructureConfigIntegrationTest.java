package com.miqu3iasg.process_orchestrator_service.infrastructure.adapter.out.messaging.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.localstack.LocalStackContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sns.model.ListTopicsResponse;
import software.amazon.awssdk.services.sns.model.Topic;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.*;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.testcontainers.containers.localstack.LocalStackContainer.Service.SNS;
import static org.testcontainers.containers.localstack.LocalStackContainer.Service.SQS;


@SpringBootTest
@Testcontainers
@ActiveProfiles("integration-test")
class AwsMessagingInfrastructureConfigIntegrationTest {

	private static final DockerImageName LOCALSTACK_IMAGE = DockerImageName.parse("localstack/localstack:4.12.0");
	private static final DockerImageName POSTGRES_IMAGE = DockerImageName.parse("postgres:16-alpine");

	@Container
	static PostgreSQLContainer postgres = new PostgreSQLContainer(POSTGRES_IMAGE)
		.withDatabaseName("test_db")
		.withUsername("test")
		.withPassword("test")
		.withReuse(true);

	@Container
	static LocalStackContainer localstack = new LocalStackContainer(LOCALSTACK_IMAGE)
		.withServices(SQS, SNS)
		.withReuse(true);

	@Autowired
	private AwsMessagingInfrastructureConfig config;

	@Autowired
	private AwsMessagingProperties properties;

	@Autowired
	private SqsClient sqsClient;

	@Autowired
	private SnsClient snsClient;

	@DynamicPropertySource
	static void configureProperties (DynamicPropertyRegistry registry) {
		// PostgreSQL properties
		registry.add("spring.datasource.url", postgres::getJdbcUrl);
		registry.add("spring.datasource.username", postgres::getUsername);
		registry.add("spring.datasource.password", postgres::getPassword);
		registry.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");

		// AWS properties
		registry.add("aws.region", () -> localstack.getRegion());
		registry.add("aws.endpoint", () -> localstack.getEndpoint().toString());
		registry.add("aws.accessKeyId", localstack::getAccessKey);
		registry.add("aws.secretAccessKey", localstack::getSecretKey);

		// Configure messaging properties
		registry.add("aws.messaging.auto-create", () -> true);
		registry.add("aws.messaging.process-action-requested-topic-name", () -> "process-action-requested-topic");
		registry.add("aws.messaging.process-state-changed-topic-name", () -> "process-state-changed-topic");
		registry.add("aws.messaging.process-action-requested-queue-name", () -> "process-action-requested-queue");
		registry.add("aws.messaging.process-state-changed-queue-name", () -> "process-state-changed-queue");
		registry.add("aws.messaging.process-action-requested-dlq-name", () -> "process-action-requested-dlq");
		registry.add("aws.messaging.process-state-changed-dlq-name", () -> "process-state-changed-dlq");
		registry.add("aws.messaging.visibility-timeout-seconds", () -> 30);
		registry.add("aws.messaging.message-retention-period-seconds", () -> 345600);
		registry.add("aws.messaging.receive-message-wait-time-seconds", () -> 20);
		registry.add("aws.messaging.redrive-max-receive-count", () -> 3);
	}

	@Nested
	@DisplayName("Topic Creation Tests")
	class TopicCreationTests {

		@Test
		@DisplayName("Should create process-action-requested topic")
		void shouldCreateProcessActionRequestedTopic () {
			ListTopicsResponse response = snsClient.listTopics();
			List<Topic> topics = response.topics();

			assertThat(topics)
				.extracting(Topic::topicArn)
				.anyMatch(arn -> arn.contains("process-action-requested-topic"));
		}

		@Test
		@DisplayName("Should create process-state-changed topic")
		void shouldCreateProcessStateChangedTopic () {
			ListTopicsResponse response = snsClient.listTopics();
			List<Topic> topics = response.topics();

			assertThat(topics)
				.extracting(Topic::topicArn)
				.anyMatch(arn -> arn.contains("process-state-changed-topic"));
		}

		@Test
		@DisplayName("Should return valid topic ARNs from configuration")
		void shouldReturnValidTopicArns () {
			String actionRequestedTopicArn = config.getProcessActionRequestedTopicArn();
			String stateChangedTopicArn = config.getProcessStateChangedTopicArn();

			assertThat(actionRequestedTopicArn)
				.isNotBlank()
				.contains("arn:aws:sns")
				.contains("process-action-requested-topic");

			assertThat(stateChangedTopicArn)
				.isNotBlank()
				.contains("arn:aws:sns")
				.contains("process-state-changed-topic");
		}
	}

	@Nested
	@DisplayName("Queue Creation Tests")
	class QueueCreationTests {

		@Test
		@DisplayName("Should create all required queues including DLQs")
		void shouldCreateAllQueues () {
			ListQueuesResponse response = sqsClient.listQueues();
			List<String> queueUrls = response.queueUrls();

			assertThat(queueUrls).hasSize(4);
			assertThat(queueUrls)
				.anyMatch(url -> url.contains("process-action-requested-queue"))
				.anyMatch(url -> url.contains("process-state-changed-queue"))
				.anyMatch(url -> url.contains("process-action-requested-dlq"))
				.anyMatch(url -> url.contains("process-state-changed-dlq"));
		}

		@Test
		@DisplayName("Should configure main queues with correct attributes")
		void shouldConfigureMainQueuesWithCorrectAttributes () {
			String queueUrl = config.getProcessActionRequestedQueueUrl();

			GetQueueAttributesResponse attributes = sqsClient.getQueueAttributes(
				GetQueueAttributesRequest.builder()
					.queueUrl(queueUrl)
					.attributeNames(QueueAttributeName.ALL)
					.build()
			);

			Map<QueueAttributeName, String> attrs = attributes.attributes();

			assertThat(attrs)
				.containsEntry(QueueAttributeName.VISIBILITY_TIMEOUT, "30")
				.containsEntry(QueueAttributeName.MESSAGE_RETENTION_PERIOD, "345600")
				.containsEntry(QueueAttributeName.RECEIVE_MESSAGE_WAIT_TIME_SECONDS, "20")
				.containsKey(QueueAttributeName.REDRIVE_POLICY);

			String redrivePolicy = attrs.get(QueueAttributeName.REDRIVE_POLICY);
			assertThat(redrivePolicy)
				.contains("\"maxReceiveCount\":3")
				.contains("process-action-requested-dlq");
		}

		@Test
		@DisplayName("Should configure DLQs without redrive policy")
		void shouldConfigureDlqsWithoutRedrivePolicy () {
			ListQueuesResponse response = sqsClient.listQueues(
				ListQueuesRequest.builder()
					.queueNamePrefix("process-action-requested-dlq")
					.build()
			);

			String dlqUrl = response.queueUrls().get(0);

			GetQueueAttributesResponse attributes = sqsClient.getQueueAttributes(
				GetQueueAttributesRequest.builder()
					.queueUrl(dlqUrl)
					.attributeNames(QueueAttributeName.REDRIVE_POLICY)
					.build()
			);

			assertThat(attributes.attributes())
				.doesNotContainKey(QueueAttributeName.REDRIVE_POLICY);
		}

		@Test
		@DisplayName("Should return valid queue URLs from configuration")
		void shouldReturnValidQueueUrls () {
			String actionRequestedQueueUrl = config.getProcessActionRequestedQueueUrl();
			String stateChangedQueueUrl = config.getProcessStateChangedQueueUrl();

			assertThat(actionRequestedQueueUrl)
				.isNotBlank()
				.startsWith("http")
				.contains("process-action-requested-queue");

			assertThat(stateChangedQueueUrl)
				.isNotBlank()
				.startsWith("http")
				.contains("process-state-changed-queue");
		}
	}

	@Nested
	@DisplayName("Topic-Queue Subscription Tests")
	class SubscriptionTests {

		@Test
		@DisplayName("Should subscribe process-action-requested queue to topic")
		void shouldSubscribeActionRequestedQueueToTopic () {
			String topicArn = config.getProcessActionRequestedTopicArn();

			var subscriptions = snsClient.listSubscriptionsByTopic(
				software.amazon.awssdk.services.sns.model.ListSubscriptionsByTopicRequest.builder()
					.topicArn(topicArn)
					.build()
			);

			assertThat(subscriptions.subscriptions())
				.isNotEmpty()
				.anyMatch(sub ->
					sub.protocol().equals("sqs") &&
						sub.endpoint().contains("process-action-requested-queue")
				);
		}

		@Test
		@DisplayName("Should subscribe process-state-changed queue to topic")
		void shouldSubscribeStateChangedQueueToTopic () {
			String topicArn = config.getProcessStateChangedTopicArn();

			var subscriptions = snsClient.listSubscriptionsByTopic(
				software.amazon.awssdk.services.sns.model.ListSubscriptionsByTopicRequest.builder()
					.topicArn(topicArn)
					.build()
			);

			assertThat(subscriptions.subscriptions())
				.isNotEmpty()
				.anyMatch(sub ->
					sub.protocol().equals("sqs") &&
						sub.endpoint().contains("process-state-changed-queue")
				);
		}

		@Test
		@DisplayName("Should configure queue policy to allow SNS to send messages")
		void shouldConfigureQueuePolicyForSns () {
			String queueUrl = config.getProcessActionRequestedQueueUrl();

			GetQueueAttributesResponse attributes = sqsClient.getQueueAttributes(
				GetQueueAttributesRequest.builder()
					.queueUrl(queueUrl)
					.attributeNames(QueueAttributeName.POLICY)
					.build()
			);

			String policy = attributes.attributes().get(QueueAttributeName.POLICY);

			assertThat(policy)
				.isNotBlank()
				.contains("sns.amazonaws.com")
				.contains("SQS:SendMessage");
		}
	}

	@Nested
	@DisplayName("End-to-End Message Flow Tests")
	class MessageFlowTests {

		@Test
		@DisplayName("Should successfully publish message to topic and receive in queue")
		void shouldPublishAndReceiveMessage () throws InterruptedException {
			String topicArn = config.getProcessActionRequestedTopicArn();
			String queueUrl = config.getProcessActionRequestedQueueUrl();

			// Publish message to topic
			String messageBody = "{\"action\":\"start\",\"processId\":\"12345\"}";
			snsClient.publish(
				software.amazon.awssdk.services.sns.model.PublishRequest.builder()
					.topicArn(topicArn)
					.message(messageBody)
					.build()
			);

			// Give SNS time to deliver to SQS
			Thread.sleep(1000);

			// Receive message from queue
			ReceiveMessageResponse response = sqsClient.receiveMessage(
				ReceiveMessageRequest.builder()
					.queueUrl(queueUrl)
					.maxNumberOfMessages(1)
					.waitTimeSeconds(5)
					.build()
			);

			assertThat(response.messages()).isNotEmpty();

			Message message = response.messages().get(0);
			assertThat(message.body())
				.contains(messageBody);

			// Cleanup
			sqsClient.deleteMessage(
				DeleteMessageRequest.builder()
					.queueUrl(queueUrl)
					.receiptHandle(message.receiptHandle())
					.build()
			);
		}

		@Test
		@DisplayName("Should route failed messages to DLQ after max retries")
		void shouldRouteFailedMessagesToDlq () throws InterruptedException {
			String queueUrl = config.getProcessActionRequestedQueueUrl();

			// Get DLQ URL
			ListQueuesResponse dlqResponse = sqsClient.listQueues(
				ListQueuesRequest.builder()
					.queueNamePrefix("process-action-requested-dlq")
					.build()
			);
			String dlqUrl = dlqResponse.queueUrls().get(0);

			// Send message directly to main queue (simulating processing failure)
			sqsClient.sendMessage(
				SendMessageRequest.builder()
					.queueUrl(queueUrl)
					.messageBody("{\"test\":\"dlq-routing\"}")
					.build()
			);

			// Simulate max receive count by receiving and not deleting
			for (int i = 0; i < 4; i++) {
				ReceiveMessageResponse response = sqsClient.receiveMessage(
					ReceiveMessageRequest.builder()
						.queueUrl(queueUrl)
						.visibilityTimeout(1)
						.waitTimeSeconds(2)
						.build()
				);

				if (response.messages().isEmpty()) {
					break;
				}

				Thread.sleep(1500);
			}

			// Check if message moved to DLQ
			Thread.sleep(2000);
			ReceiveMessageResponse dlqResponse2 = sqsClient.receiveMessage(
				ReceiveMessageRequest.builder()
					.queueUrl(dlqUrl)
					.waitTimeSeconds(5)
					.build()
			);

			assertThat(dlqResponse2.messages())
				.isNotEmpty()
				.anyMatch(msg -> msg.body().contains("dlq-routing"));

			// Cleanup DLQ
			if (!dlqResponse2.messages().isEmpty()) {
				sqsClient.deleteMessage(
					DeleteMessageRequest.builder()
						.queueUrl(dlqUrl)
						.receiptHandle(dlqResponse2.messages().get(0).receiptHandle())
						.build()
				);
			}
		}
	}
}
