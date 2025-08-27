package com.oss.ordermanagement.controller;

import com.oss.ordermanagement.dto.*;
import com.oss.ordermanagement.entity.Order;
import com.oss.ordermanagement.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Order Management", description = "APIs for managing OSS orders")
@SecurityRequirement(name = "bearerAuth")
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    @Operation(summary = "Create a new order")
    @PreAuthorize("hasRole('ADMIN') or hasRole('OPERATOR')")
    public ResponseEntity<ApiResponse<OrderDto>> createOrder(@Valid @RequestBody CreateOrderRequest request) {
        log.info("Creating new order for customer: {}", request.getCustomerId());

        OrderDto orderDto = orderService.createOrder(request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.<OrderDto>builder()
                        .success(true)
                        .message("Order created successfully")
                        .data(orderDto)
                        .build());
    }

    @GetMapping("/{orderId}")
    @Operation(summary = "Get order by ID")
    @PreAuthorize("hasRole('ADMIN') or hasRole('OPERATOR') or hasRole('API_USER')")
    public ResponseEntity<ApiResponse<OrderDto>> getOrder(@PathVariable String orderId) {
        log.info("Fetching order: {}", orderId);

        OrderDto orderDto = orderService.getOrderById(orderId);

        return ResponseEntity.ok(ApiResponse.<OrderDto>builder()
                .success(true)
                .message("Order retrieved successfully")
                .data(orderDto)
                .build());
    }

    @GetMapping
    @Operation(summary = "Search and filter orders")
    @PreAuthorize("hasRole('ADMIN') or hasRole('OPERATOR') or hasRole('API_USER')")
    public ResponseEntity<ApiResponse<Page<OrderDto>>> searchOrders(
            @RequestParam(required = false) String customerId,
            @RequestParam(required = false) String customerName,
            @RequestParam(required = false) Order.OrderStatus status,
            @RequestParam(required = false) String dateFrom,
            @RequestParam(required = false) String dateTo,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdOn") String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDir) {

        log.info("Searching orders with filters - customerId: {}, status: {}", customerId, status);

        Sort sort = Sort.by(Sort.Direction.fromString(sortDir), sortBy);
        Pageable pageable = PageRequest.of(page, size, sort);

        OrderSearchRequest searchRequest = OrderSearchRequest.builder()
                .customerId(customerId)
                .customerName(customerName)
                .status(status)
                .dateFrom(dateFrom)
                .dateTo(dateTo)
                .build();

        Page<OrderDto> orders = orderService.searchOrders(searchRequest, pageable);

        return ResponseEntity.ok(ApiResponse.<Page<OrderDto>>builder()
                .success(true)
                .message("Orders retrieved successfully")
                .data(orders)
                .build());
    }

    @PutMapping("/{orderId}/retry")
    @Operation(summary = "Retry failed order")
    @PreAuthorize("hasRole('ADMIN') or hasRole('OPERATOR')")
    public ResponseEntity<ApiResponse<OrderDto>> retryOrder(@PathVariable String orderId) {
        log.info("Retrying order: {}", orderId);

        OrderDto orderDto = orderService.retryOrder(orderId);

        return ResponseEntity.ok(ApiResponse.<OrderDto>builder()
                .success(true)
                .message("Order retry initiated successfully")
                .data(orderDto)
                .build());
    }

    @PutMapping("/bulk-retry")
    @Operation(summary = "Bulk retry multiple failed orders")
    @PreAuthorize("hasRole('ADMIN') or hasRole('OPERATOR')")
    public ResponseEntity<ApiResponse<BulkRetryResponse>> bulkRetryOrders(@Valid @RequestBody BulkRetryRequest request) {
        log.info("Bulk retry for {} orders", request.getOrderIds().size());

        BulkRetryResponse response = orderService.bulkRetryOrders(request.getOrderIds());

        return ResponseEntity.ok(ApiResponse.<BulkRetryResponse>builder()
                .success(true)
                .message("Bulk retry initiated successfully")
                .data(response)
                .build());
    }

    @GetMapping("/{orderId}/status")
    @Operation(summary = "Get order status")
    @PreAuthorize("hasRole('ADMIN') or hasRole('OPERATOR') or hasRole('API_USER')")
    public ResponseEntity<ApiResponse<OrderStatusResponse>> getOrderStatus(@PathVariable String orderId) {
        log.info("Fetching status for order: {}", orderId);

        OrderStatusResponse statusResponse = orderService.getOrderStatus(orderId);

        return ResponseEntity.ok(ApiResponse.<OrderStatusResponse>builder()
                .success(true)
                .message("Order status retrieved successfully")
                .data(statusResponse)
                .build());
    }

    @GetMapping("/{orderId}/history")
    @Operation(summary = "Get order history including retry logs")
    @PreAuthorize("hasRole('ADMIN') or hasRole('OPERATOR')")
    public ResponseEntity<ApiResponse<OrderHistoryResponse>> getOrderHistory(@PathVariable String orderId) {
        log.info("Fetching history for order: {}", orderId);

        OrderHistoryResponse historyResponse = orderService.getOrderHistory(orderId);

        return ResponseEntity.ok(ApiResponse.<OrderHistoryResponse>builder()
                .success(true)
                .message("Order history retrieved successfully")
                .data(historyResponse)
                .build());
    }

    @GetMapping("/export")
    @Operation(summary = "Export orders to CSV/Excel")
    @PreAuthorize("hasRole('ADMIN') or hasRole('OPERATOR')")
    public ResponseEntity<byte[]> exportOrders(
            @RequestParam(required = false) String customerId,
            @RequestParam(required = false) String customerName,
            @RequestParam(required = false) Order.OrderStatus status,
            @RequestParam(required = false) String dateFrom,
            @RequestParam(required = false) String dateTo,
            @RequestParam(defaultValue = "csv") String format) {

        log.info("Exporting orders in {} format", format);

        OrderSearchRequest searchRequest = OrderSearchRequest.builder()
                .customerId(customerId)
                .customerName(customerName)
                .status(status)
                .dateFrom(dateFrom)
                .dateTo(dateTo)
                .build();

        byte[] exportData = orderService.exportOrders(searchRequest, format);

        String filename = "orders_export." + format;
        String contentType = "csv".equals(format) ? "text/csv" : "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

        return ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=" + filename)
                .header("Content-Type", contentType)
                .body(exportData);
    }
}