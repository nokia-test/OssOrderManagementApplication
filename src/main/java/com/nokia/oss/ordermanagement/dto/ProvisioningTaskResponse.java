package com.nokia.oss.ordermanagement.dto;

import java.time.LocalDateTime;

public class ProvisioningTaskResponse {

    private String taskId;
    private String taskName;
    private String requestPayload;
    private String responsePayload;
    private String nspApiEndpoint;
    private String status;
    private LocalDateTime createdOn;
    private LocalDateTime completedOn;
    private String errorMessage;
    private boolean isSynchronous;
    private LocalDateTime retryTimestamp;  // Newly added

    // Private constructor to enforce Builder usage
    private ProvisioningTaskResponse(Builder builder) {
        this.taskId = builder.taskId;
        this.taskName = builder.taskName;
        this.requestPayload = builder.requestPayload;
        this.responsePayload = builder.responsePayload;
        this.nspApiEndpoint = builder.nspApiEndpoint;
        this.status = builder.status;
        this.createdOn = builder.createdOn;
        this.completedOn = builder.completedOn;
        this.errorMessage = builder.errorMessage;
        this.isSynchronous = builder.isSynchronous;
        this.retryTimestamp = builder.retryTimestamp;
    }

    // Static method to start building
    public static Builder builder() {
        return new Builder();
    }

    // Builder inner class
    public static class Builder {
        private String taskId;
        private String taskName;
        private String requestPayload;
        private String responsePayload;
        private String nspApiEndpoint;
        private String status;
        private LocalDateTime createdOn;
        private LocalDateTime completedOn;
        private String errorMessage;
        private boolean isSynchronous;
        private LocalDateTime retryTimestamp;

        public Builder taskId(String taskId) {
            this.taskId = taskId;
            return this;
        }

        public Builder taskName(String taskName) {
            this.taskName = taskName;
            return this;
        }

        public Builder requestPayload(String requestPayload) {
            this.requestPayload = requestPayload;
            return this;
        }

        public Builder responsePayload(String responsePayload) {
            this.responsePayload = responsePayload;
            return this;
        }

        public Builder nspApiEndpoint(String nspApiEndpoint) {
            this.nspApiEndpoint = nspApiEndpoint;
            return this;
        }

        public Builder status(String status) {
            this.status = status;
            return this;
        }

        public Builder createdOn(LocalDateTime createdOn) {
            this.createdOn = createdOn;
            return this;
        }

        public Builder completedOn(LocalDateTime completedOn) {
            this.completedOn = completedOn;
            return this;
        }

        public Builder errorMessage(String errorMessage) {
            this.errorMessage = errorMessage;
            return this;
        }

        public Builder isSynchronous(boolean isSynchronous) {
            this.isSynchronous = isSynchronous;
            return this;
        }

        public Builder retryTimestamp(LocalDateTime retryTimestamp) {
            this.retryTimestamp = retryTimestamp;
            return this;
        }

        public ProvisioningTaskResponse build() {
            return new ProvisioningTaskResponse(this);
        }
    }
}
