// Dashboard Service
package com.oss.ordermanagement.service;

import com.oss.ordermanagement.dto.*;
import com.oss.ordermanagement.entity.Order;
import com.oss.ordermanagement.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class DashboardService {

    private final OrderRepository orderRepository;

    @Cacheable(value = "dashboardStats", key = "#days")
    public DashboardStatsResponse getDashboardStats(int days) {
        log.info("Generating dashboard stats for last {} days", days);

        LocalDateTime fromDate = LocalDateTime.now().minusDays(days);
        LocalDateTime toDate = LocalDateTime.now();

        // Get basic counts
        long totalOrders = orderRepository.count();
        long pendingOrders = orderRepository.countByStatus(Order.OrderStatus.PENDING);
        long inProgressOrders = orderRepository.countByStatus(Order.OrderStatus.IN_PROGRESS);
        long completedOrders = orderRepository.countByStatus(Order.OrderStatus.COMPLETED);
        long failedOrders = orderRepository.countByStatus(Order.OrderStatus.FAILED);

        // Calculate success rate
        double successRate = totalOrders > 0 ? ((double) completedOrders / totalOrders) * 100 : 0.0;

        // Get orders by date
        List<OrdersByDateDto> ordersByDate = getOrdersByDate(fromDate, toDate);

        // Get orders by status
        List<OrdersByStatusDto> ordersByStatus = getOrdersByStatus();

        return DashboardStatsResponse.builder()
                .totalOrders(totalOrders)
                .pendingOrders(pendingOrders)
                .inProgressOrders(inProgressOrders)
                .completedOrders(completedOrders)
                .failedOrders(failedOrders)
                .successRate(Math.round(successRate * 100.0) / 100.0)
                .ordersByDate(ordersByDate)
                .ordersByStatus(ordersByStatus)
                .build();
    }

    private List<OrdersByDateDto> getOrdersByDate(LocalDateTime fromDate, LocalDateTime toDate) {
        List<Object[]> results = orderRepository.getOrdersStatsByDateRange(fromDate, toDate);
        List<OrdersByDateDto> ordersByDate = new ArrayList<>();

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");

        for (Object[] result : results) {
            java.sql.Date sqlDate = (java.sql.Date) result[0];
            Long count = (Long) result[1];

            ordersByDate.add(OrdersByDateDto.builder()
                    .date(sqlDate.toLocalDate().format(formatter))
                    .count(count)
                    .build());
        }

        return ordersByDate;
    }

    private List<OrdersByStatusDto> getOrdersByStatus() {
        List<Object[]> results = orderRepository.getOrdersStatsByStatus();
        List<OrdersByStatusDto> ordersByStatus = new ArrayList<>();

        long totalOrders = orderRepository.count();

        for (Object[] result : results) {
            Order.OrderStatus status = (Order.OrderStatus) result[0];
            Long count = (Long) result[1];
            double percentage = totalOrders > 0 ? ((double) count / totalOrders) * 100 : 0.0;

            ordersByStatus.add(OrdersByStatusDto.builder()
                    .status(status)
                    .count(count)
                    .percentage(Math.round(percentage * 100.0) / 100.0)
                    .build());
        }

        return ordersByStatus;
    }
}
