package com.miqu3iasg.process_orchestrator_service.infrastructure.adapter.out.messaging.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.validation.annotation.Validated;

@Configuration
@ConfigurationProperties(prefix = "aws.messaging")
@Validated
public class AwsMessagingProperties {

	/**
	 * Whether to automatically create topics, queues, and subscriptions on startup.
	 * - true: Suitable for dev/test environments
	 * - false: Suitable for production where infrastructure is managed externally
	 */
	private boolean autoCreate = true;

	@NotBlank(message = "Process action requested topic name cannot be blank")
	private String processActionRequestedTopicName = "process-action-requested-topic";
	@NotBlank(message = "Process state changed topic name cannot be blank")
	private String processStateChangedTopicName = "process-state-changed-topic";

	@NotBlank(message = "Process action requested queue name cannot be blank")
	private String processActionRequestedQueueName = "process-action-requested-queue";
	@NotBlank(message = "Process state changed queue name cannot be blank")
	private String processStateChangedQueueName = "process-state-changed-queue";

	@NotBlank(message = "Process action requested DLQ name cannot be blank")
	private String processActionRequestedDlqName = "process-action-requested-dlq";
	@NotBlank(message = "Process state changed DLQ name cannot be blank")
	private String processStateChangedDlqName = "process-state-changed-dlq";

	/**
	 * Visibility timeout in seconds (1 to 43200 / 12 hours).
	 * The length of time during which a message received from a queue will be invisible to other consumers.
	 */
	@Min(value = 1, message = "Visibility timeout must be at least 1 second")
	@Max(value = 43200, message = "Visibility timeout cannot exceed 43200 seconds (12 hours)")
	private int visibilityTimeoutSeconds = 300;

	/**
	 * Message retention period in seconds (60 to 1209600 / 14 days).
	 * The length of time that Amazon SQS retains a message.
	 */
	@Min(value = 60, message = "Message retention period must be at least 60 seconds")
	@Max(value = 1209600, message = "Message retention period cannot exceed 1209600 seconds (14 days)")
	private int messageRetentionPeriodSeconds = 1209600;

	/**
	 * Receive message wait time in seconds (0 to 20).
	 * The maximum amount of time that a long polling receive call waits for a message to become available.
	 * 0 = short polling, >0 = long polling (recommended for cost efficiency).
	 */
	@Min(value = 0, message = "Receive message wait time must be at least 0 seconds")
	@Max(value = 20, message = "Receive message wait time cannot exceed 20 seconds")
	private int receiveMessageWaitTimeSeconds = 20;

	/**
	 * Maximum number of times a message can be received before being sent to the DLQ.
	 */
	@Min(value = 1, message = "Redrive max receive count must be at least 1")
	@Max(value = 1000, message = "Redrive max receive count cannot exceed 1000")
	private int redriveMaxReceiveCount = 3;

	public boolean isAutoCreate () {
		return autoCreate;
	}

	public void setAutoCreate (boolean autoCreate) {
		this.autoCreate = autoCreate;
	}

	public String getProcessActionRequestedTopicName () {
		return processActionRequestedTopicName;
	}

	public void setProcessActionRequestedTopicName (String processActionRequestedTopicName) {
		this.processActionRequestedTopicName = processActionRequestedTopicName;
	}

	public String getProcessStateChangedTopicName () {
		return processStateChangedTopicName;
	}

	public void setProcessStateChangedTopicName (String processStateChangedTopicName) {
		this.processStateChangedTopicName = processStateChangedTopicName;
	}

	public String getProcessActionRequestedQueueName () {
		return processActionRequestedQueueName;
	}

	public void setProcessActionRequestedQueueName (String processActionRequestedQueueName) {
		this.processActionRequestedQueueName = processActionRequestedQueueName;
	}

	public String getProcessStateChangedQueueName () {
		return processStateChangedQueueName;
	}

	public void setProcessStateChangedQueueName (String processStateChangedQueueName) {
		this.processStateChangedQueueName = processStateChangedQueueName;
	}

	public String getProcessActionRequestedDlqName () {
		return processActionRequestedDlqName;
	}

	public void setProcessActionRequestedDlqName (String processActionRequestedDlqName) {
		this.processActionRequestedDlqName = processActionRequestedDlqName;
	}

	public String getProcessStateChangedDlqName () {
		return processStateChangedDlqName;
	}

	public void setProcessStateChangedDlqName (String processStateChangedDlqName) {
		this.processStateChangedDlqName = processStateChangedDlqName;
	}

	public int getVisibilityTimeoutSeconds () {
		return visibilityTimeoutSeconds;
	}

	public void setVisibilityTimeoutSeconds (int visibilityTimeoutSeconds) {
		this.visibilityTimeoutSeconds = visibilityTimeoutSeconds;
	}

	public int getMessageRetentionPeriodSeconds () {
		return messageRetentionPeriodSeconds;
	}

	public void setMessageRetentionPeriodSeconds (int messageRetentionPeriodSeconds) {
		this.messageRetentionPeriodSeconds = messageRetentionPeriodSeconds;
	}

	public int getReceiveMessageWaitTimeSeconds () {
		return receiveMessageWaitTimeSeconds;
	}

	public void setReceiveMessageWaitTimeSeconds (int receiveMessageWaitTimeSeconds) {
		this.receiveMessageWaitTimeSeconds = receiveMessageWaitTimeSeconds;
	}

	public int getRedriveMaxReceiveCount () {
		return redriveMaxReceiveCount;
	}

	public void setRedriveMaxReceiveCount (int redriveMaxReceiveCount) {
		this.redriveMaxReceiveCount = redriveMaxReceiveCount;
	}

	@Override
	public String toString () {
		return "AwsMessagingProperties{" +
			"autoCreate=" + autoCreate +
			", processActionRequestedTopicName='" + processActionRequestedTopicName + '\'' +
			", processStateChangedTopicName='" + processStateChangedTopicName + '\'' +
			", processActionRequestedQueueName='" + processActionRequestedQueueName + '\'' +
			", processStateChangedQueueName='" + processStateChangedQueueName + '\'' +
			", processActionRequestedDlqName='" + processActionRequestedDlqName + '\'' +
			", processStateChangedDlqName='" + processStateChangedDlqName + '\'' +
			", visibilityTimeoutSeconds=" + visibilityTimeoutSeconds +
			", messageRetentionPeriodSeconds=" + messageRetentionPeriodSeconds +
			", receiveMessageWaitTimeSeconds=" + receiveMessageWaitTimeSeconds +
			", redriveMaxReceiveCount=" + redriveMaxReceiveCount +
			'}';
	}
}