package com.nokia.oss.ordermanagement.dto;

import com.nokia.oss.ordermanagement.entity.Order;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderResponse {

    private String id;
    private String customerId;
    private String customerName;
    private String serviceType;
    private Order.OrderStatus status;
    private Order.Priority priority;
    private LocalDateTime createdOn;
    private LocalDateTime updatedOn;
    private LocalDateTime scheduledTime;   // renamed from scheduledDate to match method usage
    private String description;
    private Integer retryCount;
    private String errorMessage;
    private String createdBy;
    private List<ProvisioningTaskResponse> provisioningTasks;
    private List<RetryLogResponse> retryLogs;

    // New fields for task counts
    private Integer totalTasks;
    private Integer completedTasks;
    private Integer failedTasks;

    // Builder method
    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private String id;
        private String customerId;
        private String customerName;
        private String serviceType;
        private Order.OrderStatus status;
        private Order.Priority priority;
        private LocalDateTime createdOn;
        private LocalDateTime updatedOn;
        private LocalDateTime scheduledTime;
        private String description;
        private Integer retryCount;
        private String errorMessage;
        private String createdBy;
        private List<ProvisioningTaskResponse> provisioningTasks;
        private List<RetryLogResponse> retryLogs;
        private Integer totalTasks;
        private Integer completedTasks;
        private Integer failedTasks;

        public Builder id(String id) {
            this.id = id;
            return this;
        }

        public Builder customerId(String customerId) {
            this.customerId = customerId;
            return this;
        }

        public Builder customerName(String customerName) {
            this.customerName = customerName;
            return this;
        }

        public Builder serviceType(String serviceType) {
            this.serviceType = serviceType;
            return this;
        }

        public Builder status(Order.OrderStatus status) {
            this.status = status;
            return this;
        }

        public Builder priority(Order.Priority priority) {
            this.priority = priority;
            return this;
        }

        public Builder createdOn(LocalDateTime createdOn) {
            this.createdOn = createdOn;
            return this;
        }

        public Builder updatedOn(LocalDateTime updatedOn) {
            this.updatedOn = updatedOn;
            return this;
        }

        public Builder scheduledTime(LocalDateTime scheduledTime) {
            this.scheduledTime = scheduledTime;
            return this;
        }

        public Builder description(String description) {
            this.description = description;
            return this;
        }

        public Builder retryCount(Integer retryCount) {
            this.retryCount = retryCount;
            return this;
        }

        public Builder errorMessage(String errorMessage) {
            this.errorMessage = errorMessage;
            return this;
        }

        public Builder createdBy(String createdBy) {
            this.createdBy = createdBy;
            return this;
        }

        public Builder provisioningTasks(List<ProvisioningTaskResponse> provisioningTasks) {
            this.provisioningTasks = provisioningTasks;
            return this;
        }

        public Builder retryLogs(List<RetryLogResponse> retryLogs) {
            this.retryLogs = retryLogs;
            return this;
        }

        public Builder totalTasks(Integer totalTasks) {
            this.totalTasks = totalTasks;
            return this;
        }

        public Builder completedTasks(Integer completedTasks) {
            this.completedTasks = completedTasks;
            return this;
        }

        public Builder failedTasks(Integer failedTasks) {
            this.failedTasks = failedTasks;
            return this;
        }

        public OrderResponse build() {
            return new OrderResponse(
                    id, customerId, customerName, serviceType, status, priority, createdOn, updatedOn,
                    scheduledTime, description, retryCount, errorMessage, createdBy, provisioningTasks,
                    retryLogs, totalTasks, completedTasks, failedTasks
            );
        }
    }
}
