package com.nokia.oss.ordermanagement.dto;

import com.nokia.oss.ordermanagement.entity.Order;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderSearchRequest {

    private String orderId;
    private String customerId;
    private String customerName;
    private String serviceType;
    private Order.OrderStatus status;
    private Order.Priority priority;
    private LocalDateTime fromDate;
    private LocalDateTime toDate;
    private String createdBy;
    private int page = 0;
    private int size = 20;
    private String sortBy = "createdOn";
    private String sortDirection = "DESC";

    public String getDateFrom() {
        return null;
    }

    public String getDateTo() {
        return null;
    }
}
