package com.nokia.oss.ordermanagement.dto;

import com.nokia.oss.ordermanagement.entity.Order.Priority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Date;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateOrderRequest {

    @NotBlank(message = "Customer ID is required")
    private String customerId;

    @NotBlank(message = "Customer name is required")
    private String customerName;

    @NotBlank(message = "Service type is required")
    private String serviceType;

    @NotNull(message = "Priority is required")
    private Priority priority = Priority.MEDIUM;

    private LocalDateTime scheduledDate;

    private String description;

    @NotBlank(message = "Provisioning payload is required")
    private String provisioningPayload;

    private String createdBy;

    public Date getScheduledTime() {
       return new Date();
    }

    public ArrayList getProvisioningTasks() {
        return new ArrayList();
    }
}

