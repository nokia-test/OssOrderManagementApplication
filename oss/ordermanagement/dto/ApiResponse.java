package com.oss.ordermanagement.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.oss.ordermanagement.entity.Order;
import com.nokia.oss.ordermanagement.entity.ProvisioningTask;
import com.nokia.oss.ordermanagement.entity.RetryLog;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

// API Response Wrapper
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApiResponse<T> {
    private boolean success;
    private String message;
    private T data;
    private String timestamp;
    private List<String> errors;
}

// Order DTOs
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderDto {
    private String orderId;
    private String customerId;
    private String customerName;
    private Order.OrderStatus status;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdOn;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedOn;

    private String createdBy;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime scheduledTime;

    private String description;
    private List<ProvisioningTaskDto> provisioningTasks;
    private int totalTasks;
    private int completedTasks;
    private int failedTasks;
}

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateOrderRequest {
    @NotBlank(message = "Customer ID is required")
    private String customerId;

    private String customerName;
    private String description;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime scheduledTime;

    @NotNull(message = "At least one provisioning task is required")
    private List<CreateProvisioningTaskRequest> provisioningTasks;
}

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateProvisioningTaskRequest {
    @NotBlank(message = "Task name is required")
    private String taskName;

    @NotBlank(message = "Request payload is required")
    private String requestPayload;

    @NotBlank(message = "NSP API endpoint is required")
    private String nspApiEndpoint;

    private boolean isSynchronous = true;
}

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProvisioningTaskDto {
    private String taskId;
    private String taskName;
    private String requestPayload;
    private String responsePayload;
    private String nspApiEndpoint;
    private ProvisioningTask.TaskStatus status;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdOn;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime completedOn;

    private String errorMessage;
    private boolean isSynchronous;
}

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderSearchRequest {
    private String customerId;
    private String customerName;
    private Order.OrderStatus status;
    private String dateFrom; // yyyy-MM-dd format
    private String dateTo;   // yyyy-MM-dd format
}

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderStatusResponse {
    private String orderId;
    private Order.OrderStatus status;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdOn;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedOn;

    private int totalTasks;
    private int completedTasks;
    private int failedTasks;
    private int inProgressTasks;
    private double completionPercentage;
}

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BulkRetryRequest {
    @NotNull(message = "Order IDs list cannot be null")
    private List<String> orderIds;
}

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BulkRetryResponse {
    private int totalOrders;
    private int successfulRetries;
    private int failedRetries;
    private List<String> successfulOrderIds;
    private List<String> failedOrderIds;
    private String message;
}

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderHistoryResponse {
    private OrderDto order;
    private List<RetryLogDto> retryLogs;
    private int totalRetryAttempts;
}

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RetryLogDto {
    private Long id;
    private Integer attemptCount;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime retryTimestamp;

    private String retryReason;
    private String retryBy;
    private RetryLog.RetryResult retryResult;
    private String errorDetails;
}

// NSP Integration DTOs
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NSPResponse {
    private boolean success;
    private int statusCode;
    private String responseBody;
    private String errorMessage;
    private Map<String, String> headers;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime timestamp;

    private String asyncRequestId; // For async requests
    private long processingTimeMs;
}

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NSPRequest {
    private String endpoint;
    private String payload;
    private boolean isSynchronous;
    private Map<String, String> headers;
    private int timeoutSeconds;
}

// Notification DTOs
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationRequest {
    private String recipient;
    private String subject;
    private String message;
    private NotificationType type;
    private Map<String, Object> templateData;

    public enum NotificationType {
        EMAIL, SMS, PUSH
    }
}

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationResponse {
    private boolean success;
    private String notificationId;
    private String errorMessage;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime sentAt;
}

// User Management DTOs
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserDto {
    private String userId;
    private String username;
    private String email;
    private String role;
    private boolean isActive;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdOn;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime lastLogin;
}

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateUserRequest {
    @NotBlank(message = "Username is required")
    private String username;

    @NotBlank(message = "Email is required")
    private String email;

    @NotBlank(message = "Password is required")
    private String password;

    @NotBlank(message = "Role is required")
    private String role;
}

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthenticationRequest {
    @NotBlank(message = "Username is required")
    private String username;

    @NotBlank(message = "Password is required")
    private String password;
}

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthenticationResponse {
    private String token;
    private String tokenType = "Bearer";
    private int expiresIn;
    private UserDto user;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime issuedAt;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime expiresAt;
}

// Dashboard DTOs
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardStatsResponse {
    private long totalOrders;
    private long pendingOrders;
    private long inProgressOrders;
    private long completedOrders;
    private long failedOrders;
    private double successRate;
    private List<OrdersByDateDto> ordersByDate;
    private List<OrdersByStatusDto> ordersByStatus;
}

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrdersByDateDto {
    private String date;
    private long count;
}

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrdersByStatusDto {
    private Order.OrderStatus status;
    private long count;
    private double percentage;
}

// Health Check DTOs
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HealthCheckResponse {
    private String status;
    private Map<String, ComponentHealth> components;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime timestamp;
}

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ComponentHealth {
    private String status;
    private String message;
    private Map<String, Object> details;
}
