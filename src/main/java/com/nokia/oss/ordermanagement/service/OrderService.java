package com.nokia.oss.ordermanagement.service;

import com.nokia.oss.ordermanagement.dto.*;
import com.nokia.oss.ordermanagement.entity.ProvisioningTask;
import com.nokia.oss.ordermanagement.entity.RetryLog;
import com.nokia.oss.ordermanagement.entity.Order;
import com.nokia.oss.ordermanagement.exception.OrderNotFoundException;
import com.nokia.oss.ordermanagement.repository.OrderRepository;
import com.nokia.oss.ordermanagement.repository.RetryLogRepository;
import com.nokia.oss.ordermanagement.service.ExportService;
import com.nokia.oss.ordermanagement.service.NSPIntegrationService;
import com.nokia.oss.ordermanagement.service.NotificationService;
import com.nokia.oss.ordermanagement.service.OrderMapper;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class OrderService {

    private final OrderRepository orderRepository;
    private final RetryLogRepository retryLogRepository;
    private final NSPIntegrationService nspIntegrationService;
    private final NotificationService notificationService;
    private final ExportService exportService;
    private final OrderMapper orderMapper;

    public OrderResponse createOrder(CreateOrderRequest request) {
        log.info("Creating order for customer: {}", request.getCustomerId());

        // Validate order inputs
        validateOrderRequest(request);

        Order order = new Order();
        order.setCustomerId(request.getCustomerId());
        order.setCustomerName(request.getCustomerName());
        order.setDescription(request.getDescription());
        order.setCreatedBy(getCurrentUser());
        order.setScheduledTime(request.getScheduledTime());

        if (request.getScheduledTime() != null && request.getScheduledTime().isAfter(LocalDateTime.now())) {
            order.setStatus(Order.OrderStatus.SCHEDULED);
        } else {
            order.setStatus(Order.OrderStatus.PENDING);
        }

        // Create provisioning tasks
        List<ProvisioningTask> tasks = new ArrayList<>();
        if (request.getProvisioningTasks() != null) {

            for (CreateProvisioningTaskRequest taskRequest : request.getProvisioningTasks()) {
                ProvisioningTask task = new ProvisioningTask();
                task.setOrder(order);
//                task.setTaskName(taskRequest.getTaskName());
//                task.setRequestPayload(taskRequest.getRequestPayload());
//                task.setNspApiEndpoint(taskRequest.getNspApiEndpoint());
//                task.setIsSynchronous(taskRequest.isSynchronous());
                tasks.add(task);
            }
        }
        order.setProvisioningTasks(tasks);

        order = orderRepository.save(order);

        // Submit order for processing if not scheduled
        if (order.getStatus() == Order.OrderStatus.PENDING) {
            processOrderAsync(order.getOrderId());
        }

        log.info("Order created successfully with ID: {}", order.getOrderId());
        return orderMapper.toDto(order);
    }

    @Async
    public CompletableFuture<Void> processOrderAsync(String orderId) {
        try {
            processOrder(orderId);
        } catch (Exception e) {
            log.error("Error processing order {}: {}", orderId, e.getMessage(), e);
            handleOrderFailure(orderId, e.getMessage());
        }
        return CompletableFuture.completedFuture(null);
    }

    private void processOrder(String orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Order not found: " + orderId));

        log.info("Processing order: {}", orderId);
        order.setStatus(Order.OrderStatus.IN_PROGRESS);
        orderRepository.save(order);

        boolean allTasksSuccessful = true;

        for (ProvisioningTask task : order.getProvisioningTasks()) {
            try {
                log.info("Processing provisioning task: {}", task.getTaskId());
                task.setStatus(ProvisioningTask.TaskStatus.IN_PROGRESS);

                // Submit request to NSP
                NSPResponse nspResponse = nspIntegrationService.submitProvisioningRequest(
                        task.getNspApiEndpoint(),
                        task.getRequestPayload(),
                        task.isSynchronous()
                );

                task.setResponsePayload(nspResponse.getResponseBody());

                if (nspResponse.isSuccess()) {
                    task.setStatus(ProvisioningTask.TaskStatus.COMPLETED);
                    task.setCompletedOn(LocalDateTime.now());
                } else {
                    task.setStatus(ProvisioningTask.TaskStatus.FAILED);
                    task.setErrorMessage(nspResponse.getErrorMessage());
                    allTasksSuccessful = false;
                }

            } catch (Exception e) {
                log.error("Error processing task {}: {}", task.getTaskId(), e.getMessage(), e);
                task.setStatus(ProvisioningTask.TaskStatus.FAILED);
                task.setErrorMessage(e.getMessage());
                allTasksSuccessful = false;
            }
        }

        // Update order status based on task results
        if (allTasksSuccessful) {
            order.setStatus(Order.OrderStatus.COMPLETED);
            log.info("Order {} completed successfully", orderId);
            notificationService.sendOrderCompletionNotification(order);
        } else {
            order.setStatus(Order.OrderStatus.FAILED);
            log.warn("Order {} failed - some tasks unsuccessful", orderId);
            notificationService.sendOrderFailureNotification(order);
        }

        orderRepository.save(order);
    }

    public OrderResponse getOrderById(String orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Order not found: " + orderId));
        return orderMapper.toDto(order);
    }

    public Page<OrderResponse> searchOrders(OrderSearchRequest searchRequest, Pageable pageable) {
        Specification<Order> specification = buildOrderSpecification(searchRequest);
        Page<Order> orders = orderRepository.findAll(specification, pageable);
        return orders.map(orderMapper::toDto);
    }

    public OrderResponse retryOrder(String orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Order not found: " + orderId));

        if (order.getStatus() != Order.OrderStatus.FAILED) {
            throw new IllegalStateException("Order is not in failed state and cannot be retried");
        }

        // Log retry attempt
        RetryLog retryLog = new RetryLog();
        retryLog.setOrder(order);
        retryLog.setAttemptCount(getNextRetryCount(orderId));
        retryLog.setRetryReason("Manual retry initiated");
        retryLog.setRetryBy(getCurrentUser());
        retryLog.setRetryResult(RetryLog.RetryResult.IN_PROGRESS);
        retryLogRepository.save(retryLog);

        // Reset order and task statuses
        order.setStatus(Order.OrderStatus.PENDING);
        for (ProvisioningTask task : order.getProvisioningTasks()) {
            if (task.getStatus() == ProvisioningTask.TaskStatus.FAILED) {
                task.setStatus(ProvisioningTask.TaskStatus.PENDING);
                task.setErrorMessage(null);
                task.setResponsePayload(null);
            }
        }

        orderRepository.save(order);

        // Process order asynchronously
        processOrderAsync(orderId);

        log.info("Retry initiated for order: {}", orderId);
        return orderMapper.toDto(order);
    }

    public BulkRetryResponse bulkRetryOrders(List<String> orderIds) {
        List<String> successfulRetries = new ArrayList<>();
        List<String> failedRetries = new ArrayList<>();

        for (String orderId : orderIds) {
            try {
                retryOrder(orderId);
                successfulRetries.add(orderId);
            } catch (Exception e) {
                log.error("Failed to retry order {}: {}", orderId, e.getMessage());
                failedRetries.add(orderId);
            }
        }

        return BulkRetryResponse.builder()
                .totalOrders(orderIds.size())
                .successfulRetries(successfulRetries.size())
                .failedRetries(failedRetries.size())
                .successfulOrderIds(successfulRetries)
                .failedOrderIds(failedRetries)
                .build();
    }

    public OrderResponse getOrderStatus(String orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Order not found: " + orderId));

        return OrderResponse.builder()
                .orderId(orderId)
                .status(order.getStatus())
                .createdOn(order.getCreatedOn())
                .updatedOn(order.getUpdatedOn())
                .totalTasks(order.getProvisioningTasks().size())
                .completedTasks(countTasksByStatus(order, ProvisioningTask.TaskStatus.COMPLETED))
                .failedTasks(countTasksByStatus(order, ProvisioningTask.TaskStatus.FAILED))
                .build();
    }

    public OrderHistoryResponse getOrderHistory(String orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Order not found: " + orderId));

        List<RetryLog> retryLogs = retryLogRepository.findByOrderOrderByRetryTimestampDesc(order);

        return OrderHistoryResponse.builder()
                .order(orderMapper.toDto(order))
                .retryLogs(retryLogs.stream().map(this::mapRetryLogToDto).toList())
                .build();
    }

    public byte[] exportOrders(OrderSearchRequest searchRequest, String format) {
        Specification<Order> specification = buildOrderSpecification(searchRequest);
        List<Order> orders = orderRepository.findAll(specification);
        List<OrderResponse> OrderResponses = orders.stream().map(orderMapper::toDto).toList();

        return exportService.exportOrders(OrderResponses, format);
    }

    private void validateOrderRequest(CreateOrderRequest request) {
        if (request.getCustomerId() == null || request.getCustomerId().trim().isEmpty()) {
            throw new IllegalArgumentException("Customer ID is required");
        }

        if (request.getProvisioningTasks() == null || request.getProvisioningTasks().isEmpty()) {
            throw new IllegalArgumentException("At least one provisioning task is required");
        }

        for (CreateProvisioningTaskRequest task : request.getProvisioningTasks()) {
            if (task.getTaskName() == null || task.getTaskName().trim().isEmpty()) {
                throw new IllegalArgumentException("Task name is required for all provisioning tasks");
            }
            if (task.getNspApiEndpoint() == null || task.getNspApiEndpoint().trim().isEmpty()) {
                throw new IllegalArgumentException("NSP API endpoint is required for all provisioning tasks");
            }
        }
    }

    private void handleOrderFailure(String orderId, String errorMessage) {
        try {
            Order order = orderRepository.findById(orderId).orElse(null);
            if (order != null) {
                order.setStatus(Order.OrderStatus.FAILED);
                orderRepository.save(order);
                notificationService.sendOrderFailureNotification(order);
            }
        } catch (Exception e) {
            log.error("Error handling order failure for {}: {}", orderId, e.getMessage());
        }
    }

    private Specification<Order> buildOrderSpecification(OrderSearchRequest searchRequest) {
        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (searchRequest.getCustomerId() != null && !searchRequest.getCustomerId().trim().isEmpty()) {
                predicates.add(criteriaBuilder.like(
                        criteriaBuilder.lower(root.get("customerId")),
                        "%" + searchRequest.getCustomerId().toLowerCase() + "%"
                ));
            }

            if (searchRequest.getCustomerName() != null && !searchRequest.getCustomerName().trim().isEmpty()) {
                predicates.add(criteriaBuilder.like(
                        criteriaBuilder.lower(root.get("customerName")),
                        "%" + searchRequest.getCustomerName().toLowerCase() + "%"
                ));
            }

            if (searchRequest.getStatus() != null) {
                predicates.add(criteriaBuilder.equal(root.get("status"), searchRequest.getStatus()));
            }

            if (searchRequest.getDateFrom() != null && !searchRequest.getDateFrom().trim().isEmpty()) {
                LocalDateTime fromDate = LocalDateTime.parse(searchRequest.getDateFrom() + "T00:00:00");
                predicates.add(criteriaBuilder.greaterThanOrEqualTo(root.get("createdOn"), fromDate));
            }

            if (searchRequest.getDateTo() != null && !searchRequest.getDateTo().trim().isEmpty()) {
                LocalDateTime toDate = LocalDateTime.parse(searchRequest.getDateTo() + "T23:59:59");
                predicates.add(criteriaBuilder.lessThanOrEqualTo(root.get("createdOn"), toDate));
            }

            return criteriaBuilder.and(predicates.toArray(new jakarta.persistence.criteria.Predicate[0]));
        };
    }

    private int getNextRetryCount(String orderId) {
        return retryLogRepository.countByOrder_OrderId(orderId) + 1;
    }

    private String getCurrentUser() {
        // Implementation would get current user from security context
        return "system"; // Placeholder
    }

    private int countTasksByStatus(Order order, ProvisioningTask.TaskStatus status) {
        return (int) order.getProvisioningTasks().stream()
                .filter(task -> task.getStatus() == status)
                .count();
    }

    private com.nokia.oss.ordermanagement.dto.RetryLogResponse mapRetryLogToDto(RetryLog retryLog) {
        return com.nokia.oss.ordermanagement.dto.RetryLogResponse.builder()
                .id(retryLog.getId())
                .attemptCount(retryLog.getAttemptCount())
                .timestamp(retryLog.getRetryTimestamp() != null ? retryLog.getRetryTimestamp() : retryLog.getTimestamp())
                .retryReason(retryLog.getRetryReason())
                .initiatedBy(retryLog.getRetryBy())
                .retryResult(retryLog.getRetryResult() != null ? retryLog.getRetryResult().name() : null)
                .build();
    }

    public DashboardStats getDashboardStats() {
        return null;
    }

    public OrderResponse getOrder(String orderId) {
        return null;
    }
}