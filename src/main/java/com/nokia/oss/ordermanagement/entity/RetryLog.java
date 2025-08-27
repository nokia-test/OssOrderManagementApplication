package com.nokia.oss.ordermanagement.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "retry_logs")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RetryLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @Column(name = "attempt_count", nullable = false)
    private Integer attemptCount;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime timestamp;

    @Column(name = "retry_reason", columnDefinition = "TEXT")
    private String retryReason;

    @Column(name = "initiated_by")
    private String initiatedBy;

    @Enumerated(EnumType.STRING)
    @Column(name = "retry_result")
    private RetryResult retryResult;

    // New parameter
    @Column(name = "retry_timestamp")
    private LocalDateTime retryTimestamp;

    // Builder method
    public static Builder builder() {
        return new Builder();
    }

    // Static inner Builder class
    public static class Builder {
        private Long id;
        private Order order;
        private Integer attemptCount;
        private LocalDateTime timestamp;
        private String retryReason;
        private String initiatedBy;
        private RetryResult retryResult;
        private LocalDateTime retryTimestamp; // new field in builder

        public Builder id(Long id) {
            this.id = id;
            return this;
        }

        public Builder order(Order order) {
            this.order = order;
            return this;
        }

        public Builder attemptCount(Integer attemptCount) {
            this.attemptCount = attemptCount;
            return this;
        }

        public Builder timestamp(LocalDateTime timestamp) {
            this.timestamp = timestamp;
            return this;
        }

        public Builder retryReason(String retryReason) {
            this.retryReason = retryReason;
            return this;
        }

        public Builder initiatedBy(String initiatedBy) {
            this.initiatedBy = initiatedBy;
            return this;
        }

        public Builder retryResult(RetryResult retryResult) {
            this.retryResult = retryResult;
            return this;
        }

        public Builder retryTimestamp(LocalDateTime retryTimestamp) {
            this.retryTimestamp = retryTimestamp;
            return this;
        }

        public RetryLog build() {
            return new RetryLog(id, order, attemptCount, timestamp, retryReason, initiatedBy, retryResult, retryTimestamp);
        }
    }

    // Convenience getters for mapping code
    public String getRetryBy() { return this.initiatedBy; }
    public String getErrorDetails() { return this.retryReason; }
    public java.time.LocalDateTime getRetryTimestamp() { return this.timestamp != null ? this.timestamp : this.retryTimestamp; }

    public enum RetryResult {
        SUCCESS, FAILED, IN_PROGRESS
    }
}
