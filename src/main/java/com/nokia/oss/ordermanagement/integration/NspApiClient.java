package com.nokia.oss.ordermanagement.integration;

import com.nokia.oss.ordermanagement.exception.NspApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.client.ResourceAccessException;

import java.util.Arrays;
import java.util.concurrent.TimeUnit;

@Component
public class NspApiClient {

    private static final Logger logger = LoggerFactory.getLogger(NspApiClient.class);

    @Value("${nsp.api.base-url}")
    private String nspBaseUrl;

    @Value("${nsp.api.username}")
    private String nspUsername;

    @Value("${nsp.api.password}")
    private String nspPassword;

    @Value("${nsp.api.timeout-seconds:30}")
    private Integer timeoutSeconds;

    private final RestTemplate restTemplate;

    public NspApiClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public String submitProvisioningRequest(String payload, String taskId) {
        logger.info("Submitting provisioning request to NSP for task: {}", taskId);

        try {
            // Build headers
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setAccept(Arrays.asList(MediaType.APPLICATION_JSON));
            headers.setBasicAuth(nspUsername, nspPassword);
            headers.set("X-Task-ID", taskId);
            headers.set("X-Request-Timeout", timeoutSeconds.toString());

            // Create request entity
            HttpEntity<String> requestEntity = new HttpEntity<>(payload, headers);

            // Make API call
            String url = nspBaseUrl + "/api/v1/provisioning/service";
            ResponseEntity<String> response = restTemplate.exchange(
                    url,
                    HttpMethod.POST,
                    requestEntity,
                    String.class
            );

            if (response.getStatusCode().is2xxSuccessful()) {
                logger.info("Successfully submitted provisioning request for task: {}", taskId);
                return response.getBody();
            } else {
                throw new NspApiException("NSP API returned non-success status: " +
                        response.getStatusCode() + " - " + response.getBody());
            }

        } catch (HttpClientErrorException e) {
            logger.error("NSP API client error for task: {}", taskId, e);
            throw new NspApiException("NSP API client error: " + e.getStatusCode() + " - " + e.getResponseBodyAsString());

        } catch (ResourceAccessException e) {
            logger.error("NSP API timeout/connection error for task: {}", taskId, e);
            throw new NspApiException("NSP API connection error: " + e.getMessage());

        } catch (Exception e) {
            logger.error("Unexpected error calling NSP API for task: {}", taskId, e);
            throw new NspApiException("Unexpected NSP API error: " + e.getMessage());
        }
    }

    public String getProvisioningStatus(String nspRequestId) {
        logger.info("Getting provisioning status from NSP for request: {}", nspRequestId);

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setAccept(Arrays.asList(MediaType.APPLICATION_JSON));
            headers.setBasicAuth(nspUsername, nspPassword);

            HttpEntity<?> requestEntity = new HttpEntity<>(headers);

            String url = nspBaseUrl + "/api/v1/provisioning/status/" + nspRequestId;
            ResponseEntity<String> response = restTemplate.exchange(
                    url,
                    HttpMethod.GET,
                    requestEntity,
                    String.class
            );

            if (response.getStatusCode().is2xxSuccessful()) {
                return response.getBody();
            } else {
                throw new NspApiException("NSP API returned non-success status: " + response.getStatusCode());
            }

        } catch (Exception e) {
            logger.error("Error getting NSP status for request: {}", nspRequestId, e);
            throw new NspApiException("Failed to get NSP status: " + e.getMessage());
        }
    }

    public boolean testConnection() {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setAccept(Arrays.asList(MediaType.APPLICATION_JSON));
            headers.setBasicAuth(nspUsername, nspPassword);

            HttpEntity<?> requestEntity = new HttpEntity<>(headers);

            String url = nspBaseUrl + "/api/v1/health";
            ResponseEntity<String> response = restTemplate.exchange(
                    url,
                    HttpMethod.GET,
                    requestEntity,
                    String.class
            );

            return response.getStatusCode().is2xxSuccessful();

        } catch (Exception e) {
            logger.error("NSP connection test failed", e);
            return false;
        }
    }
}