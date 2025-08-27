// Scheduled Service for cleanup and monitoring
package com.oss.ordermanagement.service;

import com.oss.ordermanagement.entity.Order;
import com.oss.ordermanagement.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class ScheduledService {

    private final OrderRepository orderRepository;
    private final OrderService orderService;

    @Value("${app.order.cleanup.retention-days:180}")
    private int retentionDays;

    @Value("${app.order.cleanup.enabled:true}")
    private boolean cleanupEnabled;

    // Process scheduled orders every minute
    @Scheduled(fixedRate = 60000) // 1 minute
    public void processScheduledOrders() {
        try {
            List<Order> scheduledOrders = orderRepository.findScheduledOrdersReadyForProcessing(
                    Order.OrderStatus.SCHEDULED,
                    LocalDateTime.now()
            );

            if (!scheduledOrders.isEmpty()) {
                log.info("Found {} scheduled orders ready for processing", scheduledOrders.size());

                for (Order order : scheduledOrders) {
                    try {
                        orderService.processOrderAsync(order.getOrderId());
                        log.info("Initiated processing for scheduled order: {}", order.getOrderId());
                    } catch (Exception e) {
                        log.error("Error processing scheduled order {}: {}", order.getOrderId(), e.getMessage());
                    }
                }
            }
        } catch (Exception e) {
            log.error("Error in scheduled order processing: {}", e.getMessage(), e);
        }
    }

    // Cleanup old orders - runs daily at 2 AM
    @Scheduled(cron = "0 0 2 * * ?")
    @Transactional
    public void cleanupOldOrders() {
        if (!cleanupEnabled) {
            return;
        }

        try {
            LocalDateTime cutoffDate = LocalDateTime.now().minusDays(retentionDays);

            // Find orders older than retention period
            List<Order> oldOrders = orderRepository.findByCreatedOnBefore(cutoffDate);

            if (!oldOrders.isEmpty()) {
                log.info("Found {} orders older than {} days for cleanup", oldOrders.size(), retentionDays);

                // Only delete completed or failed orders
                List<Order> ordersToDelete = oldOrders.stream()
                        .filter(order -> order.getStatus() == Order.OrderStatus.COMPLETED ||
                                order.getStatus() == Order.OrderStatus.FAILED)
                        .toList();

                if (!ordersToDelete.isEmpty()) {
                    orderRepository.deleteAll(ordersToDelete);
                    log.info("Cleaned up {} old orders", ordersToDelete.size());
                }
            }

        } catch (Exception e) {
            log.error("Error during order cleanup: {}", e.getMessage(), e);
        }
    }

    // Monitor stale orders - runs every 15 minutes
    @Scheduled(fixedRate = 900000) // 15 minutes
    public void monitorStaleOrders() {
        try {
            LocalDateTime cutoffTime = LocalDateTime.now().minusHours(1);
            List<Order.OrderStatus> staleStatuses = Arrays.asList(
                    Order.OrderStatus.PENDING,
                    Order.OrderStatus.IN_PROGRESS
            );

            List<Order> staleOrders = orderRepository.findStaleOrders(staleStatuses, cutoffTime);

            if (!staleOrders.isEmpty()) {
                log.warn("Found {} stale orders that haven't been updated in over 1 hour", staleOrders.size());

                for (Order order : staleOrders) {
                    log.warn("Stale order detected - ID: {}, Status: {}, Last Updated: {}",
                            order.getOrderId(), order.getStatus(), order.getUpdatedOn());

                    // Could implement logic to retry or mark as failed
                    // For now, just log the warning
                }
            }

        } catch (Exception e) {
            log.error("Error monitoring stale orders: {}", e.getMessage(), e);
        }
    }
}
