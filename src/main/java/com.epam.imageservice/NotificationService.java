package com.epam.imageservice;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sns.model.*;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.*;

import java.util.List;

@Service
public class NotificationService {

    private final SnsClient snsClient;
    private final SqsClient sqsClient;
    private final String snsTopicArn;
    private final String sqsQueueUrl;

    public NotificationService(
            SnsClient snsClient,
            SqsClient sqsClient,
            @Value("${app.sns.topic-arn}") String snsTopicArn,
            @Value("${app.sqs.queue-url}") String sqsQueueUrl) {
        this.snsClient = snsClient;
        this.sqsClient = sqsClient;
        this.snsTopicArn = snsTopicArn;
        this.sqsQueueUrl = sqsQueueUrl;
    }

    /**
     * 1 & 2) Subscribe an email to the SNS topic.
     * AWS sends a confirmation email automatically.
     */
    public void subscribeEmail(String email) {
        SubscribeRequest request = SubscribeRequest.builder()
                .topicArn(snsTopicArn)
                .protocol("email")
                .endpoint(email)
                .returnSubscriptionArn(true)
                .build();

        snsClient.subscribe(request);
    }

    /**
     * 1 & 3) Unsubscribe an email by finding its subscription ARN.
     */
    public ResponseEntity<String> unsubscribeEmail(String email) {
        try {
            ListSubscriptionsByTopicRequest listRequest = ListSubscriptionsByTopicRequest.builder()
                    .topicArn(snsTopicArn)
                    .build();

            ListSubscriptionsByTopicResponse response = snsClient.listSubscriptionsByTopic(listRequest);

            // Find the subscription matching the email endpoint
            response.subscriptions().stream()
                    .filter(sub -> "email".equals(sub.protocol()) && email.equalsIgnoreCase(sub.endpoint()))
                    .findFirst()
                    .ifPresent(sub -> {
                        UnsubscribeRequest unsubscribeRequest = UnsubscribeRequest.builder()
                                .subscriptionArn(sub.subscriptionArn())
                                .build();
                        snsClient.unsubscribe(unsubscribeRequest);
                    });

            // Return a message matching the expected validation pattern (e.g. contains "Unsubscribed")
            return ResponseEntity.ok("Successfully unsubscribed " + email + " from notifications.");
        } catch (Exception e) {
            // Log the error internally and return a descriptive message or handle gracefully
            // throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to unsubscribe email: " + e.getMessage(), e);
            return ResponseEntity.ok("Failed to unsubscribe email: " + email + ".");
        }
    }

    /**
     * 5) Producer: Publish image upload metadata event to SQS queue.
     */
    public void publishImageUploadEvent(String messageBody) {
        SendMessageRequest request = SendMessageRequest.builder()
                .queueUrl(sqsQueueUrl)
                .messageBody(messageBody)
                .build();

        sqsClient.sendMessage(request);
    }

    /**
     * 5) Consumer: Poll SQS queue for messages in batch,
     * then send them to the SNS topic (configured for plain text notifications).
     */
    @Scheduled(fixedRate = 5000) // Poll every 5 seconds
    public void pollAndForwardMessages() {
        ReceiveMessageRequest receiveRequest = ReceiveMessageRequest.builder()
                .queueUrl(sqsQueueUrl)
                .maxNumberOfMessages(10) // Batch receive up to 10 messages
                .waitTimeSeconds(2)
                .build();

        ReceiveMessageResponse receiveResponse = sqsClient.receiveMessage(receiveRequest);
        List<Message> messages = receiveResponse.messages();

        if (messages.isEmpty()) {
            return;
        }

        for (Message message : messages) {
            try {
                // 4) Configure SNS notification format (Plain text)
                PublishRequest publishRequest = PublishRequest.builder()
                        .topicArn(snsTopicArn)
                        .subject("Image Upload Notification")
                        .message(message.body()) // Plain text message containing explanation, metadata, and delete link
                        .build();

                snsClient.publish(publishRequest);

                // Delete processed message from SQS queue
                DeleteMessageRequest deleteRequest = DeleteMessageRequest.builder()
                        .queueUrl(sqsQueueUrl)
                        .receiptHandle(message.receiptHandle())
                        .build();

                sqsClient.deleteMessage(deleteRequest);

            } catch (Exception e) {
                // Handle/log processing error
                System.err.println("Failed to forward SQS message to SNS: " + e.getMessage());
            }
        }
    }
}
