package com.nokia.oss.ordermanagement.dto;

import com.nokia.oss.ordermanagement.entity.Order;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class NSPResponse {

    private boolean success;
    private int statusCode;
    private String responseBody;
    private String errorMessage;
    private HashMap<String, String> headers;
    private LocalDateTime timestamp;
    private String asyncRequestId; // For async requests
    private long processingTimeMs;

    // Static method to get Builder instance
    public static Builder builder() {
        return new Builder();
    }

    // Static inner Builder class
    public static class Builder {
        private boolean success;
        private int statusCode;
        private String responseBody;
        private String errorMessage;
        private HashMap<String, String> headers = new HashMap<>();
        private LocalDateTime timestamp;
        private String asyncRequestId;
        private long processingTimeMs;

        public Builder success(boolean success) {
            this.success = success;
            return this;
        }

        public Builder statusCode(int statusCode) {
            this.statusCode = statusCode;
            return this;
        }

        public Builder responseBody(String responseBody) {
            this.responseBody = responseBody;
            return this;
        }

        public Builder errorMessage(String errorMessage) {
            this.errorMessage = errorMessage;
            return this;
        }

        public Builder headers(HashMap<String, String> headers) {
            this.headers = headers;
            return this;
        }

        public Builder timestamp(LocalDateTime timestamp) {
            this.timestamp = timestamp;
            return this;
        }

        public Builder asyncRequestId(String asyncRequestId) {
            this.asyncRequestId = asyncRequestId;
            return this;
        }

        public Builder processingTimeMs(long processingTimeMs) {
            this.processingTimeMs = processingTimeMs;
            return this;
        }

        // The final build method
        public NSPResponse build() {
            return new NSPResponse(success, statusCode, responseBody, errorMessage,
                    headers, timestamp, asyncRequestId, processingTimeMs);
        }
    }
}