package com.nokia.oss.ordermanagement.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RetryLogResponse {

    private Long id;
    private Integer attemptCount;
    private LocalDateTime timestamp;
    private String retryReason;
    private String initiatedBy;
    private String retryResult;

    // Builder
    public static Builder builder() { return new Builder(); }
    public static class Builder {
        private Long id;
        private Integer attemptCount;
        private java.time.LocalDateTime timestamp;
        private String retryReason;
        private String initiatedBy;
        private String retryResult;

        public Builder id(Long id) { this.id = id; return this; }
        public Builder attemptCount(Integer attemptCount) { this.attemptCount = attemptCount; return this; }
        public Builder timestamp(java.time.LocalDateTime timestamp) { this.timestamp = timestamp; return this; }
        public Builder retryReason(String retryReason) { this.retryReason = retryReason; return this; }
        public Builder initiatedBy(String initiatedBy) { this.initiatedBy = initiatedBy; return this; }
        public Builder retryResult(String retryResult) { this.retryResult = retryResult; return this; }

        public RetryLogResponse build() {
            return new RetryLogResponse(id, attemptCount, timestamp, retryReason, initiatedBy, retryResult);
        }
    }
}
