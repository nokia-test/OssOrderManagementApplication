package com.nokia.oss.ordermanagement.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nokia.oss.ordermanagement.dto.NSPResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.concurrent.CompletableFuture;

@Service
@RequiredArgsConstructor
@Slf4j
public class NSPIntegrationService {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Value("${nsp.base-url:http://localhost:8080}")
    private String nspBaseUrl;

    @Value("${nsp.api-key:}")
    private String nspApiKey;

    @Value("${nsp.timeout:30000}")
    private int nspTimeout;

    @Retryable(value = {Exception.class}, maxAttempts = 3, backoff = @Backoff(delay = 2000))
    public NSPResponse submitProvisioningRequest(String apiEndpoint, String requestPayload, boolean isSynchronous) {
        log.info("Submitting provisioning request to NSP endpoint: {}", apiEndpoint);

        try {
            String fullUrl = nspBaseUrl + apiEndpoint;

            HttpHeaders headers = createHeaders();
            HttpEntity<String> requestEntity = new HttpEntity<>(requestPayload, headers);

            if (isSynchronous) {
                return submitSynchronousRequest(fullUrl, requestEntity);
            } else {
                return submitAsynchronousRequest(fullUrl, requestEntity);
            }

        } catch (HttpClientErrorException e) {
            log.error("NSP Client Error - Status: {}, Response: {}", e.getStatusCode(), e.getResponseBodyAsString());
            return NSPResponse.builder()
                    .success(false)
                    .statusCode(e.getStatusCode().value())
                    .errorMessage("NSP Client Error: " + e.getMessage())
                    .responseBody(e.getResponseBodyAsString())
                    .timestamp(LocalDateTime.now())
                    .build();

        } catch (HttpServerErrorException e) {
            log.error("NSP Server Error - Status: {}, Response: {}", e.getStatusCode(), e.getResponseBodyAsString());
            return NSPResponse.builder()
                    .success(false)
                    .statusCode(e.getStatusCode().value())
                    .errorMessage("NSP Server Error: " + e.getMessage())
                    .responseBody(e.getResponseBodyAsString())
                    .timestamp(LocalDateTime.now())
                    .build();

        } catch (Exception e) {
            log.error("Unexpected error during NSP integration: {}", e.getMessage(), e);
            return NSPResponse.builder()
                    .success(false)
                    .statusCode(500)
                    .errorMessage("Unexpected error: " + e.getMessage())
                    .timestamp(LocalDateTime.now())
                    .build();
        }
    }

    private NSPResponse submitSynchronousRequest(String url, HttpEntity<String> requestEntity) {
        log.info("Submitting synchronous request to: {}", url);

        ResponseEntity<String> response = restTemplate.exchange(
                url,
                HttpMethod.POST,
                requestEntity,
                String.class
        );

        boolean isSuccess = response.getStatusCode().is2xxSuccessful();

        return NSPResponse.builder()
                .success(isSuccess)
                .statusCode(response.getStatusCode().value())
                .responseBody(response.getBody())
                .headers((HashMap<String, String>) response.getHeaders().toSingleValueMap())
                .timestamp(LocalDateTime.now())
                .build();
    }

    private NSPResponse submitAsynchronousRequest(String url, HttpEntity<String> requestEntity) {
        log.info("Submitting asynchronous request to: {}", url);

        // For asynchronous requests, we might get an immediate acknowledgment
        // and need to poll for results or receive callbacks
        ResponseEntity<String> response = restTemplate.exchange(
                url,
                HttpMethod.POST,
                requestEntity,
                String.class
        );

        boolean isSuccess = response.getStatusCode().is2xxSuccessful();

        // If this is truly asynchronous, we might need to:
        // 1. Store the request ID from response
        // 2. Set up polling mechanism
        // 3. Handle callbacks

        NSPResponse nspResponse = NSPResponse.builder()
                .success(isSuccess)
                .statusCode(response.getStatusCode().value())
                .responseBody(response.getBody())
                .headers((HashMap<String, String>) response.getHeaders().toSingleValueMap())
                .timestamp(LocalDateTime.now())
                .build();

        if (isSuccess && response.getBody() != null) {
            // Extract request ID for async tracking if available
            String requestId = extractRequestId(response.getBody());
            if (requestId != null) {
                nspResponse.setAsyncRequestId(requestId);
                // Schedule polling for async result
                scheduleAsyncResultPolling(requestId);
            }
        }

        return nspResponse;
    }

    public CompletableFuture<NSPResponse> checkAsyncRequestStatus(String requestId) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                String statusUrl = nspBaseUrl + "/api/status/" + requestId;
                HttpHeaders headers = createHeaders();
                HttpEntity<String> requestEntity = new HttpEntity<>(headers);

                ResponseEntity<String> response = restTemplate.exchange(
                        statusUrl,
                        HttpMethod.GET,
                        requestEntity,
                        String.class
                );

                boolean isSuccess = response.getStatusCode().is2xxSuccessful();

                return NSPResponse.builder()
                        .success(isSuccess)
                        .statusCode(response.getStatusCode().value())
                        .responseBody(response.getBody())
                        .headers((HashMap<String, String>) response.getHeaders().toSingleValueMap())
                        .timestamp(LocalDateTime.now())
                        .asyncRequestId(requestId)
                        .build();

            } catch (Exception e) {
                log.error("Error checking async request status for {}: {}", requestId, e.getMessage());
                return NSPResponse.builder()
                        .success(false)
                        .statusCode(500)
                        .errorMessage("Error checking status: " + e.getMessage())
                        .timestamp(LocalDateTime.now())
                        .asyncRequestId(requestId)
                        .build();
            }
        });
    }

    private HttpHeaders createHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.add("Accept", MediaType.APPLICATION_JSON_VALUE);
        headers.add("User-Agent", "OSS-Order-Management-Tool/1.0");

        if (nspApiKey != null && !nspApiKey.trim().isEmpty()) {
            headers.add("Authorization", "Bearer " + nspApiKey);
        }

        return headers;
    }

    private String extractRequestId(String responseBody) {
        try {
            // Attempt to parse response and extract request ID
            // This will depend on NSP API response format
            var responseMap = objectMapper.readValue(responseBody, java.util.Map.class);
            return (String) responseMap.get("requestId");
        } catch (Exception e) {
            log.warn("Could not extract request ID from response: {}", e.getMessage());
            return null;
        }
    }

    private void scheduleAsyncResultPolling(String requestId) {
        // This could be enhanced with Spring's @Scheduled annotation
        // or using a proper job scheduler like Quartz
        log.info("Scheduling async result polling for request: {}", requestId);

        CompletableFuture.runAsync(() -> {
            try {
                // Poll every 30 seconds for up to 10 minutes
                int maxAttempts = 20;
                int attempt = 0;

                while (attempt < maxAttempts) {
                    Thread.sleep(30000); // Wait 30 seconds

                    NSPResponse statusResponse = checkAsyncRequestStatus(requestId).get();

                    if (statusResponse.isSuccess()) {
                        String responseBody = statusResponse.getResponseBody();
                        if (isRequestCompleted(responseBody)) {
                            log.info("Async request {} completed", requestId);
                            // Notify order processing service about completion
                            handleAsyncRequestCompletion(requestId, statusResponse);
                            break;
                        }
                    }

                    attempt++;
                }

                if (attempt >= maxAttempts) {
                    log.warn("Async request {} timed out after {} attempts", requestId, maxAttempts);
                    handleAsyncRequestTimeout(requestId);
                }

            } catch (Exception e) {
                log.error("Error in async polling for request {}: {}", requestId, e.getMessage());
                handleAsyncRequestError(requestId, e.getMessage());
            }
        });
    }

    private boolean isRequestCompleted(String responseBody) {
        try {
            var responseMap = objectMapper.readValue(responseBody, java.util.Map.class);
            String status = (String) responseMap.get("status");
            return "COMPLETED".equalsIgnoreCase(status) || "FAILED".equalsIgnoreCase(status);
        } catch (Exception e) {
            return false;
        }
    }

    private void handleAsyncRequestCompletion(String requestId, NSPResponse response) {
        // Implementation would update the corresponding order/task status
        // This might involve calling back to OrderService
        log.info("Handling async request completion for: {}", requestId);
    }

    private void handleAsyncRequestTimeout(String requestId) {
        // Handle timeout scenario
        log.warn("Handling async request timeout for: {}", requestId);
    }

    private void handleAsyncRequestError(String requestId, String errorMessage) {
        // Handle error scenario
        log.error("Handling async request error for {}: {}", requestId, errorMessage);
    }

    // Health check method for NSP connectivity
    public boolean isNSPHealthy() {
        try {
            String healthUrl = nspBaseUrl + "/health";
            HttpHeaders headers = createHeaders();
            HttpEntity<String> requestEntity = new HttpEntity<>(headers);

            ResponseEntity<String> response = restTemplate.exchange(
                    healthUrl,
                    HttpMethod.GET,
                    requestEntity,
                    String.class
            );

            return response.getStatusCode().is2xxSuccessful();

        } catch (Exception e) {
            log.error("NSP health check failed: {}", e.getMessage());
            return false;
        }
    }
}