package com.nokia.oss.ordermanagement.service;

import com.nokia.oss.ordermanagement.entity.Order;
import com.nokia.oss.ordermanagement.entity.Order.OrderStatus;
import com.nokia.oss.ordermanagement.entity.ProvisioningTask;
import com.nokia.oss.ordermanagement.entity.ProvisioningTask.TaskStatus;
import com.nokia.oss.ordermanagement.exception.ProvisioningException;
import com.nokia.oss.ordermanagement.integration.NspApiClient;
import com.nokia.oss.ordermanagement.repository.OrderRepository;
import com.nokia.oss.ordermanagement.repository.ProvisioningTaskRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@Service
@Transactional
public class ProvisioningService {

    private static final Logger logger = LoggerFactory.getLogger(ProvisioningService.class);

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private ProvisioningTaskRepository provisioningTaskRepository;

    @Autowired
    private NspApiClient nspApiClient;

    @Autowired
    private OrderService orderService;

    @Autowired
    private AuditService auditService;

    @Async("taskExecutor")
    public CompletableFuture<Void> submitOrderAsync(String orderId) {
        try {
            processOrder(orderId);
            return CompletableFuture.completedFuture(null);
        } catch (Exception e) {
            logger.error("Async order processing failed for orderId: " + orderId, e);
            return CompletableFuture.failedFuture(e);
        }
    }

    public void processOrder(String orderId) {
        logger.info("Starting provisioning for order: {}", orderId);

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ProvisioningException("Order not found: " + orderId));

        // Update order status to in-progress
        order.setStatus(OrderStatus.IN_PROGRESS);
        order.setUpdatedOn(LocalDateTime.now());
        orderRepository.save(order);

        // Get provisioning tasks for this order
        List<ProvisioningTask> tasks = provisioningTaskRepository.findByOrderId(orderId);

        boolean allTasksSuccessful = true;
        String lastErrorMessage = null;

        for (ProvisioningTask task : tasks) {
            try {
                processProvisioningTask(task);
                if (task.getStatus() == TaskStatus.FAILED) {
                    allTasksSuccessful = false;
                    lastErrorMessage = task.getResponsePayload();
                }
            } catch (Exception e) {
                logger.error("Task processing failed for taskId: " + task.getTaskId(), e);
                allTasksSuccessful = false;
                lastErrorMessage = e.getMessage();

                // Update task status
                task.setStatus(TaskStatus.FAILED);
                task.setResponsePayload(e.getMessage());
                task.setUpdatedOn(LocalDateTime.now());
                provisioningTaskRepository.save(task);
            }
        }

        // Update final order status
        OrderStatus finalStatus = allTasksSuccessful ? OrderStatus.COMPLETED : OrderStatus.FAILED;
        orderService.updateOrderStatus(orderId, finalStatus, lastErrorMessage);

        logger.info("Completed provisioning for order: {} with status: {}", orderId, finalStatus);
    }

    private void processProvisioningTask(ProvisioningTask task) {
        logger.info("Processing provisioning task: {}", task.getTaskId());

        long startTime = System.currentTimeMillis();

        try {
            // Update task status to in-progress
            task.setStatus(TaskStatus.IN_PROGRESS);
            task.setUpdatedOn(LocalDateTime.now());
            provisioningTaskRepository.save(task);

            // Make NSP API call
            String nspResponse = nspApiClient.submitProvisioningRequest(
                    task.getRequestPayload(),
                    task.getTaskId()
            );

            // Calculate execution time
            long executionTime = System.currentTimeMillis() - startTime;

            // Update task with response
            task.setStatus(TaskStatus.COMPLETED);
            task.setResponsePayload(nspResponse);
            task.setExecutionTimeMs(executionTime);
            task.setUpdatedOn(LocalDateTime.now());

            // Extract NSP request ID from response if available
            String nspRequestId = extractNspRequestId(nspResponse);
            if (nspRequestId != null) {
                task.setNspRequestId(nspRequestId);
            }

            provisioningTaskRepository.save(task);

            logger.info("Successfully processed task: {} in {}ms", task.getTaskId(), executionTime);

        } catch (Exception e) {
            long executionTime = System.currentTimeMillis() - startTime;

            task.setStatus(TaskStatus.FAILED);
            task.setResponsePayload("Error: " + e.getMessage());
            task.setExecutionTimeMs(executionTime);
            task.setUpdatedOn(LocalDateTime.now());
            provisioningTaskRepository.save(task);

            logger.error("Failed to process task: {} in {}ms", task.getTaskId(), executionTime, e);

            // Audit error
            auditService.logTaskError(task, e.getMessage());

            throw e;
        }
    }

    private String extractNspRequestId(String nspResponse) {
        // This would parse the NSP response to extract request ID
        // Implementation depends on NSP API response format
        try {
            // Assuming JSON response with requestId field
            if (nspResponse.contains("\"requestId\"")) {
                int start = nspResponse.indexOf("\"requestId\"") + 13;
                int end = nspResponse.indexOf("\"", start);
                return nspResponse.substring(start, end);
            }
        } catch (Exception e) {
            logger.warn("Failed to extract NSP request ID from response", e);
        }
        return null;
    }

    public void retryFailedTasks() {
        logger.info("Starting retry process for failed tasks");

        // Find tasks that have been stuck in IN_PROGRESS for more than 30 minutes
        LocalDateTime cutoffTime = LocalDateTime.now().minusMinutes(30);
        List<ProvisioningTask> stuckTasks = provisioningTaskRepository
                .findStuckTasks(TaskStatus.IN_PROGRESS, cutoffTime);

        for (ProvisioningTask task : stuckTasks) {
            logger.warn("Found stuck task: {}, marking as failed", task.getTaskId());
            task.setStatus(TaskStatus.FAILED);
            task.setResponsePayload("Task timeout - exceeded 30 minutes");
            task.setUpdatedOn(LocalDateTime.now());
            provisioningTaskRepository.save(task);

            // Update order status
            orderService.updateOrderStatus(task.getOrder().getId(), OrderStatus.FAILED, "Task timeout");
        }
    }
}
