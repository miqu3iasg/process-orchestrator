package com.miqu3iasg.process_orchestrator_service.infrastructure.adapter.out.messaging.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sqs.SqsClient;

import java.net.URI;

@Configuration
public class AwsMessagingConfig {
	@Value("${aws.region:us-east-1}")
	private String region;

	@Value("${aws.endpoint:}")
	private String endpoint;

	@Value("${aws.accessKeyId:test}")
	private String accessKeyId;

	@Value("${aws.secretKey:test}")
	private String secretKey;

	@Bean
	@Primary
	public SnsClient snsClient () {
		var builder = SnsClient.builder()
			.region(Region.of(region))
			.credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKeyId, secretKey)));

		if (endpoint != null && !endpoint.isBlank()) {
			builder.endpointOverride(URI.create(endpoint));
		}

		return builder.build();
	}

	@Bean
	@Primary
	public SqsClient sqsClient () {
		var builder = SqsClient.builder()
			.region(Region.of(region))
			.credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKeyId, secretKey)));

		if (endpoint != null && !endpoint.isBlank()) {
			builder.endpointOverride(URI.create(endpoint));
		}

		return builder.build();
	}

	@Bean
	public SnsTopicManager snsTopicManager (SnsClient snsClient) {
		return new SnsTopicManager(snsClient);
	}

	@Bean
	public SqsQueueManager sqsQueueManager (SqsClient sqsClient, AwsMessagingProperties awsMessagingProperties) {
		return new SqsQueueManager(sqsClient, awsMessagingProperties);
	}

	@Bean
	public SnsToSqsSubscriptionManager subscriptionManager (
		SnsClient snsClient,
		SqsClient sqsClient,
		SqsQueueManager queueManager
	) {
		return new SnsToSqsSubscriptionManager(snsClient, sqsClient, queueManager);
	}
}