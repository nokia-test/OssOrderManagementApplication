package com.nokia.oss.ordermanagement.scheduler;

import com.nokia.oss.ordermanagement.entity.Order;
import com.nokia.oss.ordermanagement.entity.Order.OrderStatus;
import com.nokia.oss.ordermanagement.repository.OrderRepository;
import com.nokia.oss.ordermanagement.service.ProvisioningService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class OrderScheduler {

    private static final Logger logger = LoggerFactory.getLogger(OrderScheduler.class);

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private ProvisioningService provisioningService;

    // Process scheduled orders every minute
    @Scheduled(fixedRate = 60000) // 1 minute
    public void processScheduledOrders() {
        try {
            LocalDateTime now = LocalDateTime.now();

            // Find orders scheduled for now or past that are still pending
            List<Order> scheduledOrders = orderRepository.findOrdersByDateAndStatus(
                    now.minusMinutes(1), OrderStatus.PENDING
            );

            for (Order order : scheduledOrders) {
                if (order.getScheduledDate() != null && order.getScheduledDate().isBefore(now)) {
                    logger.info("Processing scheduled order: {}", order.getId());
                    provisioningService.submitOrderAsync(order.getId());
                }
            }

        } catch (Exception e) {
            logger.error("Error processing scheduled orders", e);
        }
    }
}
