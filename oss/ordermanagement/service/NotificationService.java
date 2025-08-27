package com.oss.ordermanagement.service;

import com.nokia.oss.ordermanagement.entity.ProvisioningTask;
import com.oss.ordermanagement.dto.NotificationRequest;
import com.oss.ordermanagement.dto.NotificationResponse;
import com.oss.ordermanagement.entity.Order;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.concurrent.CompletableFuture;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final JavaMailSender mailSender;

    @Value("${notification.email.from}")
    private String fromEmail;

    @Value("${notification.email.enabled:true}")
    private boolean emailEnabled;

    @Async
    public CompletableFuture<NotificationResponse> sendOrderCompletionNotification(Order order) {
        log.info("Sending order completion notification for order: {}", order.getOrderId());

        try {
            if (emailEnabled && isValidEmail(order.getCreatedBy())) {
                String subject = "Order Completed Successfully - " + order.getOrderId();
                String message = buildOrderCompletionMessage(order);

                NotificationRequest request = NotificationRequest.builder()
                        .recipient(order.getCreatedBy())
                        .subject(subject)
                        .message(message)
                        .type(NotificationRequest.NotificationType.EMAIL)
                        .build();

                return sendEmailNotification(request);
            }

            return CompletableFuture.completedFuture(NotificationResponse.builder()
                    .success(true)
                    .notificationId("SKIPPED")
                    .sentAt(LocalDateTime.now())
                    .build());

        } catch (Exception e) {
            log.error("Error sending order completion notification: {}", e.getMessage(), e);
            return CompletableFuture.completedFuture(NotificationResponse.builder()
                    .success(false)
                    .errorMessage(e.getMessage())
                    .build());
        }
    }

    @Async
    public CompletableFuture<NotificationResponse> sendOrderFailureNotification(Order order) {
        log.info("Sending order failure notification for order: {}", order.getOrderId());

        try {
            if (emailEnabled && isValidEmail(order.getCreatedBy())) {
                String subject = "Order Failed - " + order.getOrderId();
                String message = buildOrderFailureMessage(order);

                NotificationRequest request = NotificationRequest.builder()
                        .recipient(order.getCreatedBy())
                        .subject(subject)
                        .message(message)
                        .type(NotificationRequest.NotificationType.EMAIL)
                        .build();

                return sendEmailNotification(request);
            }

            return CompletableFuture.completedFuture(NotificationResponse.builder()
                    .success(true)
                    .notificationId("SKIPPED")
                    .sentAt(LocalDateTime.now())
                    .build());

        } catch (Exception e) {
            log.error("Error sending order failure notification: {}", e.getMessage(), e);
            return CompletableFuture.completedFuture(NotificationResponse.builder()
                    .success(false)
                    .errorMessage(e.getMessage())
                    .build());
        }
    }

    public CompletableFuture<NotificationResponse> sendEmailNotification(NotificationRequest request) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(request.getRecipient());
            message.setSubject(request.getSubject());
            message.setText(request.getMessage());

            mailSender.send(message);

            log.info("Email notification sent successfully to: {}", request.getRecipient());

            return CompletableFuture.completedFuture(NotificationResponse.builder()
                    .success(true)
                    .notificationId(java.util.UUID.randomUUID().toString())
                    .sentAt(LocalDateTime.now())
                    .build());

        } catch (Exception e) {
            log.error("Failed to send email notification: {}", e.getMessage(), e);
            return CompletableFuture.completedFuture(NotificationResponse.builder()
                    .success(false)
                    .errorMessage(e.getMessage())
                    .build());
        }
    }

    private String buildOrderCompletionMessage(Order order) {
        StringBuilder message = new StringBuilder();
        message.append("Dear User,\n\n");
        message.append("Your order has been completed successfully.\n\n");
        message.append("Order Details:\n");
        message.append("Order ID: ").append(order.getOrderId()).append("\n");
        message.append("Customer ID: ").append(order.getCustomerId()).append("\n");
        message.append("Customer Name: ").append(order.getCustomerName()).append("\n");
        message.append("Status: ").append(order.getStatus()).append("\n");
        message.append("Completed On: ").append(order.getUpdatedOn()).append("\n");

        if (order.getDescription() != null) {
            message.append("Description: ").append(order.getDescription()).append("\n");
        }

        message.append("\nTotal Tasks: ").append(order.getProvisioningTasks().size()).append("\n");
        message.append("\nThank you for using OSS Order Management Tool.\n\n");
        message.append("Best regards,\n");
        message.append("OSS Team");

        return message.toString();
    }

    private String buildOrderFailureMessage(Order order) {
        StringBuilder message = new StringBuilder();
        message.append("Dear User,\n\n");
        message.append("Unfortunately, your order has failed during processing.\n\n");
        message.append("Order Details:\n");
        message.append("Order ID: ").append(order.getOrderId()).append("\n");
        message.append("Customer ID: ").append(order.getCustomerId()).append("\n");
        message.append("Customer Name: ").append(order.getCustomerName()).append("\n");
        message.append("Status: ").append(order.getStatus()).append("\n");
        message.append("Failed On: ").append(order.getUpdatedOn()).append("\n");

        if (order.getDescription() != null) {
            message.append("Description: ").append(order.getDescription()).append("\n");
        }

        // Count failed tasks
        long failedTasks = order.getProvisioningTasks().stream()
                .filter(task -> task.getStatus() == ProvisioningTask.TaskStatus.FAILED)
                .count();

        message.append("\nTotal Tasks: ").append(order.getProvisioningTasks().size()).append("\n");
        message.append("Failed Tasks: ").append(failedTasks).append("\n");

        message.append("\nYou can retry this order from the OSS Order Management portal.\n");
        message.append("\nFor technical support, please contact the OSS team.\n\n");
        message.append("Best regards,\n");
        message.append("OSS Team");

        return message.toString();
    }

    private boolean isValidEmail(String email) {
        return email != null && email.contains("@") && email.contains(".");
    }
}