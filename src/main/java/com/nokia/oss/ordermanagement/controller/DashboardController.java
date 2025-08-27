package com.nokia.oss.ordermanagement.controller;

import com.nokia.oss.ordermanagement.dto.*;
import com.nokia.oss.ordermanagement.entity.Order.OrderStatus;
import com.nokia.oss.ordermanagement.service.OrderService;
import com.nokia.oss.ordermanagement.service.AuditService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/dashboard")
@Tag(name = "Dashboard", description = "Dashboard statistics and metrics")
@CrossOrigin(origins = "*", maxAge = 3600)
public class DashboardController {

    private static final Logger logger = LoggerFactory.getLogger(DashboardController.class);

    @Autowired
    private OrderService orderService;

    @GetMapping("/stats")
    @Operation(summary = "Get dashboard statistics", description = "Retrieves dashboard statistics and metrics")
    @PreAuthorize("hasRole('ADMIN') or hasRole('OPERATOR')")
    public ResponseEntity<ApiResponseReceived<DashboardStats>> getDashboardStats() {

        try {
            DashboardStats stats = orderService.getDashboardStats();
            return ResponseEntity.ok(ApiResponseReceived.success(stats));

        } catch (Exception e) {
            logger.error("Failed to get dashboard stats", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponseReceived.error("Failed to get dashboard stats: " + e.getMessage()));
        }
    }
}

