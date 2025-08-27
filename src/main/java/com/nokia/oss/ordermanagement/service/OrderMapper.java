package com.nokia.oss.ordermanagement.service;

import com.nokia.oss.ordermanagement.dto.OrderResponse;
import com.nokia.oss.ordermanagement.dto.ProvisioningTaskResponse;
import com.nokia.oss.ordermanagement.entity.Order;
import com.nokia.oss.ordermanagement.entity.ProvisioningTask;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

@Component
public class OrderMapper {

    public OrderResponse toDto(Order order) {
        if (order == null) {
            return null;
        }

        List<ProvisioningTaskResponse> taskDtos = order.getProvisioningTasks() != null ?
                order.getProvisioningTasks().stream()
                        .map(this::toTaskDto)
                        .collect(Collectors.toList()) : null;

        int totalTasks = order.getProvisioningTasks() != null ? order.getProvisioningTasks().size() : 0;
        int completedTasks = countTasksByStatus(order, ProvisioningTask.TaskStatus.COMPLETED);
        int failedTasks = countTasksByStatus(order, ProvisioningTask.TaskStatus.FAILED);

        return OrderResponse.builder()
                .id(order.getOrderId())
                .customerId(order.getCustomerId())
                .customerName(order.getCustomerName())
                .status(order.getStatus())
                .createdOn(order.getCreatedOn())
                .updatedOn(order.getUpdatedOn())
                .createdBy(order.getCreatedBy())
//                .scheduledTime(order.getScheduledTime())
                .description(order.getDescription())
                .provisioningTasks(taskDtos)
                .totalTasks(totalTasks)
                .completedTasks(completedTasks)
                .failedTasks(failedTasks)
                .build();
    }

    public ProvisioningTaskResponse toTaskDto(ProvisioningTask task) {
        if (task == null) {
            return null;
        }

        return ProvisioningTaskResponse.builder()
                .taskId(task.getTaskId())
                .requestPayload(task.getRequestPayload())
                .responsePayload(task.getResponsePayload())
                .status(task.getStatus() != null ? task.getStatus().name() : null)
                .createdOn(task.getCreatedOn())
                .updatedOn(task.getUpdatedOn())
                .nspRequestId(task.getNspRequestId())
                .executionTimeMs(task.getExecutionTimeMs())
                .build();
    }

    private int countTasksByStatus(Order order, ProvisioningTask.TaskStatus status) {
        if (order.getProvisioningTasks() == null) {
            return 0;
        }

        return (int) order.getProvisioningTasks().stream()
                .filter(task -> task.getStatus() == status)
                .count();
    }
}
