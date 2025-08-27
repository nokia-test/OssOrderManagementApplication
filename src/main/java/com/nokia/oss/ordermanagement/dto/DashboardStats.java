package com.nokia.oss.ordermanagement.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DashboardStats {

    private Long totalOrders;
    private Long completedOrders;
    private Long pendingOrders;
    private Long inProgressOrders;
    private Long failedOrders;
    private Double successRate;
    private List<ServiceTypeStats> serviceTypeStats;
    private List<OrderResponse> recentOrders;
}
