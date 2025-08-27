package com.nokia.oss.ordermanagement.dto;

import java.util.List;

/**
 * Aggregated view of an Order with its retry history.
 */
public class OrderHistoryResponse {

    private OrderResponse order;
    private List<RetryLogResponse> retryLogs;

    public OrderHistoryResponse() {}

    public OrderHistoryResponse(OrderResponse order, List<RetryLogResponse> retryLogs) {
        this.order = order;
        this.retryLogs = retryLogs;
    }

    public OrderResponse getOrder() { return order; }
    public void setOrder(OrderResponse order) { this.order = order; }

    public List<RetryLogResponse> getRetryLogs() { return retryLogs; }
    public void setRetryLogs(List<RetryLogResponse> retryLogs) { this.retryLogs = retryLogs; }

    // Builder
    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private OrderResponse order;
        private List<RetryLogResponse> retryLogs;

        public Builder order(OrderResponse order) {
            this.order = order;
            return this;
        }

        public Builder retryLogs(List<RetryLogResponse> retryLogs) {
            this.retryLogs = retryLogs;
            return this;
        }

        public OrderHistoryResponse build() {
            return new OrderHistoryResponse(order, retryLogs);
        }
    }
}
