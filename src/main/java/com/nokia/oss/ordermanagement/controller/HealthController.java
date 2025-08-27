package com.company.oss.ordermanagement.controller;

import com.nokia.oss.ordermanagement.dto.ApiResponseReceived;
import com.nokia.oss.ordermanagement.integration.NspApiClient;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/health")
@Tag(name = "Health Check", description = "System health and status endpoints")
public class HealthController {

    @PersistenceContext
    private EntityManager entityManager;

    @Autowired
    private NspApiClient nspApiClient;

    @GetMapping
    @Operation(summary = "System health check", description = "Returns system health status")
    public ResponseEntity<ApiResponseReceived<Map<String, Object>>> healthCheck() {
        Map<String, Object> healthStatus = new HashMap<>();

        try {
            // Check database connectivity
            entityManager.createNativeQuery("SELECT 1").getSingleResult();
            healthStatus.put("database", "UP");
        } catch (Exception e) {
            healthStatus.put("database", "DOWN - " + e.getMessage());
        }

        // Check NSP API connectivity
        try {
            boolean nspStatus = nspApiClient.testConnection();
            healthStatus.put("nsp_api", nspStatus ? "UP" : "DOWN");
        } catch (Exception e) {
            healthStatus.put("nsp_api", "DOWN - " + e.getMessage());
        }

        healthStatus.put("service", "UP");
        healthStatus.put("timestamp", LocalDateTime.now());
        healthStatus.put("version", "1.0.0");

        return ResponseEntity.ok(ApiResponseReceived.success("System health check completed", healthStatus));
    }
}
