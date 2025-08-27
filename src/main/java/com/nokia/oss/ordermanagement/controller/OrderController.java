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

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/v1/orders")
@Tag(name = "Order Management", description = "APIs for managing orders and provisioning")
@CrossOrigin(origins = "*", maxAge = 3600)
public class OrderController {

    private static final Logger logger = LoggerFactory.getLogger(OrderController.class);

    @Autowired
    private OrderService orderService;

    @Autowired
    private AuditService auditService;

    @PostMapping
    @Operation(summary = "Create new order", description = "Creates a new provisioning order")
    @PreAuthorize("hasRole('ADMIN') or hasRole('OPERATOR') or hasRole('API_USER')")
    public ResponseEntity<ApiResponseReceived<OrderResponse>> createOrder(
            @Valid @RequestBody CreateOrderRequest request,
            HttpServletRequest httpRequest) {

        try {
            logger.info("Creating new order for customer: {}", request.getCustomerId());

            OrderResponse orderResponse = orderService.createOrder(request);

            // Audit log
            auditService.logApiCall(
                    request.getCreatedBy(),
                    "CREATE_ORDER",
                    request.toString(),
                    orderResponse.getId(),
                    httpRequest
            );

            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(ApiResponseReceived.success("Order created successfully", orderResponse));

        } catch (Exception e) {
            logger.error("Failed to create order", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponseReceived.error("Failed to create order: " + e.getMessage()));
        }
    }

    @GetMapping("/{orderId}")
    @Operation(summary = "Get order details", description = "Retrieves detailed information about a specific order")
    @PreAuthorize("hasRole('ADMIN') or hasRole('OPERATOR') or hasRole('API_USER')")
    public ResponseEntity<ApiResponseReceived<OrderResponse>> getOrder(
            @PathVariable String orderId) {

        try {
            OrderResponse orderResponse = orderService.getOrder(orderId);
            return ResponseEntity.ok(ApiResponseReceived.success(orderResponse));

        } catch (Exception e) {
            logger.error("Failed to get order: {}", orderId, e);
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ApiResponseReceived.error("Order not found: " + orderId));
        }
    }

    @GetMapping
    @Operation(summary = "Search orders", description = "Search and filter orders with pagination")
    @PreAuthorize("hasRole('ADMIN') or hasRole('OPERATOR') or hasRole('API_USER')")
    public ResponseEntity<ApiResponseReceived<PagedResponse<OrderResponse>>> searchOrders(
            @RequestParam(required = false) String orderId,
            @RequestParam(required = false) String customerId,
            @RequestParam(required = false) String customerName,
            @RequestParam(required = false) String serviceType,
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime toDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdOn") String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDirection) {

        try {
            OrderSearchRequest request = new OrderSearchRequest();
            request.setOrderId(orderId);
            request.setCustomerId(customerId);
            request.setCustomerName(customerName);
            request.setServiceType(serviceType);
            request.setStatus(status);
            request.setFromDate(fromDate);
            request.setToDate(toDate);
            request.setPage(page);
            request.setSize(size);
            request.setSortBy(sortBy);
            request.setSortDirection(sortDirection);

            PagedResponse<OrderResponse> response = orderService.searchOrders(request);
            return ResponseEntity.ok(ApiResponseReceived.success(response));

        } catch (Exception e) {
            logger.error("Failed to search orders", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponseReceived.error("Failed to search orders: " + e.getMessage()));
        }
    }

    @PutMapping("/{orderId}/retry")
    @Operation(summary = "Retry failed order", description = "Retries a failed order")
    @PreAuthorize("hasRole('ADMIN') or hasRole('OPERATOR')")
    public ResponseEntity<ApiResponseReceived<OrderResponse>> retryOrder(
            @PathVariable String orderId,
            @RequestParam(required = false) String retryReason,
            @RequestParam String initiatedBy,
            HttpServletRequest httpRequest) {

        try {
            OrderResponse orderResponse = orderService.retryOrder(orderId, retryReason, initiatedBy);

            // Audit log
            auditService.logApiCall(
                    initiatedBy,
                    "RETRY_ORDER",
                    "OrderId: " + orderId + ", Reason: " + retryReason,
                    orderResponse.getId(),
                    httpRequest
            );

            return ResponseEntity.ok(ApiResponseReceived.success("Order retry initiated", orderResponse));

        } catch (Exception e) {
            logger.error("Failed to retry order: {}", orderId, e);
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(ApiResponseReceived.error("Failed to retry order: " + e.getMessage()));
        }
    }

    @PutMapping("/bulk-retry")
    @Operation(summary = "Bulk retry failed orders", description = "Retries multiple failed orders")
    @PreAuthorize("hasRole('ADMIN') or hasRole('OPERATOR')")
    public ResponseEntity<ApiResponseReceived<List<OrderResponse>>> bulkRetry(
            @Valid @RequestBody BulkRetryRequest request,
            HttpServletRequest httpRequest) {

        try {
            List<OrderResponse> results = orderService.bulkRetry(request);

            // Audit log
            auditService.logApiCall(
                    request.getInitiatedBy(),
                    "BULK_RETRY_ORDERS",
                    "OrderCount: " + request.getOrderIds().size(),
                    "Successful: " + results.size(),
                    httpRequest
            );

            return ResponseEntity.ok(ApiResponseReceived.success(
                    "Bulk retry completed. Successful: " + results.size(), results));

        } catch (Exception e) {
            logger.error("Failed to bulk retry orders", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponseReceived.error("Failed to bulk retry: " + e.getMessage()));
        }
    }

    @GetMapping("/{orderId}/status")
    @Operation(summary = "Get order status", description = "Gets the current status of an order")
    @PreAuthorize("hasRole('ADMIN') or hasRole('OPERATOR') or hasRole('API_USER')")
    public ResponseEntity<ApiResponseReceived<String>> getOrderStatus(@PathVariable String orderId) {

        try {
            OrderResponse order = orderService.getOrder(orderId);
            return ResponseEntity.ok(ApiResponseReceived.success(order.getStatus().toString()));

        } catch (Exception e) {
            logger.error("Failed to get order status: {}", orderId, e);
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ApiResponseReceived.error("Order not found: " + orderId));
        }
    }
}








