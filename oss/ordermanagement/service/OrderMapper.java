// Order Mapper Service
package com.oss.ordermanagement.service;

import com.oss.ordermanagement.dto.OrderDto;
import com.oss.ordermanagement.dto.ProvisioningTaskDto;
import com.oss.ordermanagement.entity.Order;
import com.nokia.oss.ordermanagement.entity.ProvisioningTask;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

@Component
public class OrderMapper {

    public OrderDto toDto(Order order) {
        if (order == null) {
            return null;
        }

        List<ProvisioningTaskDto> taskDtos = order.getProvisioningTasks() != null ?
                order.getProvisioningTasks().stream()
                        .map(this::toTaskDto)
                        .collect(Collectors.toList()) : null;

        int totalTasks = order.getProvisioningTasks() != null ? order.getProvisioningTasks().size() : 0;
        int completedTasks = countTasksByStatus(order, ProvisioningTask.TaskStatus.COMPLETED);
        int failedTasks = countTasksByStatus(order, ProvisioningTask.TaskStatus.FAILED);

        return OrderDto.builder()
                .orderId(order.getOrderId())
                .customerId(order.getCustomerId())
                .customerName(order.getCustomerName())
                .status(order.getStatus())
                .createdOn(order.getCreatedOn())
                .updatedOn(order.getUpdatedOn())
                .createdBy(order.getCreatedBy())
                .scheduledTime(order.getScheduledTime())
                .description(order.getDescription())
                .provisioningTasks(taskDtos)
                .totalTasks(totalTasks)
                .completedTasks(completedTasks)
                .failedTasks(failedTasks)
                .build();
    }

    public ProvisioningTaskDto toTaskDto(ProvisioningTask task) {
        if (task == null) {
            return null;
        }

        return ProvisioningTaskDto.builder()
                .taskId(task.getTaskId())
                .taskName(task.getTaskName())
                .requestPayload(task.getRequestPayload())
                .responsePayload(task.getResponsePayload())
                .nspApiEndpoint(task.getNspApiEndpoint())
                .status(task.getStatus())
                .createdOn(task.getCreatedOn())
                .completedOn(task.getCompletedOn())
                .errorMessage(task.getErrorMessage())
                .isSynchronous(task.isSynchronous())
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
