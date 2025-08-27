package com.nokia.oss.ordermanagement.service;

import com.nokia.oss.ordermanagement.entity.Order;
import com.nokia.oss.ordermanagement.entity.Order.OrderStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {

    private static final Logger logger = LoggerFactory.getLogger(NotificationService.class);

    @Autowired(required = false)
    private JavaMailSender emailSender;

    @Value("${notification.email.enabled:false}")
    private Boolean emailEnabled;

    @Value("${notification.email.from:noreply.nokia.com}")
    private String fromEmail;

    @Value("${notification.sms.enabled:false}")
    private Boolean smsEnabled;

    @Async("notificationExecutor")
    public void sendOrderStatusNotification(Order order, OrderStatus previousStatus, OrderStatus newStatus) {

        if (!emailEnabled && !smsEnabled) {
            return;
        }

        try {
            String subject = String.format("Order %s Status Update", order.getId());
            String message = buildNotificationMessage(order, previousStatus, newStatus);

            if (emailEnabled && emailSender != null) {
                sendEmailNotification(order, subject, message);
            }

            if (smsEnabled) {
                sendSmsNotification(order, message);
            }

        } catch (Exception e) {
            logger.error("Failed to send notification for order: " + order.getId(), e);
        }
    }

    private void sendEmailNotification(Order order, String subject, String message) {
        try {
            SimpleMailMessage email = new SimpleMailMessage();
            email.setFrom(fromEmail);
            email.setTo("admin.nokia.com"); // In real implementation, get from user/customer data
            email.setSubject(subject);
            email.setText(message);

            emailSender.send(email);
            logger.info("Email notification sent for order: {}", order.getId());

        } catch (Exception e) {
            logger.error("Failed to send email notification", e);
        }
    }

    private void sendSmsNotification(Order order, String message) {
        // SMS implementation would go here
        // Integration with SMS service provider like Twilio, AWS SNS, etc.
        logger.info("SMS notification would be sent for order: {}", order.getId());
    }

    private String buildNotificationMessage(Order order, OrderStatus previousStatus, OrderStatus newStatus) {
        StringBuilder message = new StringBuilder();
        message.append("Order Status Update\n\n");
        message.append("Order ID: ").append(order.getId()).append("\n");
        message.append("Customer: ").append(order.getCustomerName()).append("\n");
        message.append("Service Type: ").append(order.getServiceType()).append("\n");
        message.append("Previous Status: ").append(previousStatus).append("\n");
        message.append("New Status: ").append(newStatus).append("\n");

        if (order.getErrorMessage() != null && newStatus == OrderStatus.FAILED) {
            message.append("Error: ").append(order.getErrorMessage()).append("\n");
        }

        message.append("Updated: ").append(order.getUpdatedOn()).append("\n");

        return message.toString();
    }

    public void sendOrderFailureNotification(Order order) {

    }
}
