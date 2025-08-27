package com.nokia.oss.ordermanagement.service;


import com.fasterxml.jackson.databind.ObjectMapper;
import com.nokia.oss.ordermanagement.entity.AuditLog;
import com.nokia.oss.ordermanagement.entity.AuditLog.LogLevel;
import com.nokia.oss.ordermanagement.entity.Order;
import com.nokia.oss.ordermanagement.entity.Order.OrderStatus;
import com.nokia.oss.ordermanagement.entity.ProvisioningTask;
import com.nokia.oss.ordermanagement.repository.AuditLogRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ExportService {

    private static final Logger logger = LoggerFactory.getLogger(ExportService.class);

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @Async("auditExecutor")
    public void logOrderCreation(Order order, String userId) {
        try {
            AuditLog log = new AuditLog();
            log.setUserId(userId);
            log.setOrderId(order.getId());
            log.setAction("ORDER_CREATED");
            log.setRequestData(objectMapper.writeValueAsString(order));
            log.setLevel(LogLevel.INFO);

            auditLogRepository.save(log);

        } catch (Exception e) {
            logger.error("Failed to log order creation", e);
        }
    }

    @Async("auditExecutor")
    public void logOrderStatusChange(Order order, OrderStatus previousStatus, OrderStatus newStatus) {
        try {
            AuditLog log = new AuditLog();
            log.setOrderId(order.getId());
            log.setAction("ORDER_STATUS_CHANGED");
            log.setRequestData("Previous: " + previousStatus + ", New: " + newStatus);
            log.setLevel(LogLevel.INFO);

            auditLogRepository.save(log);

        } catch (Exception e) {
            logger.error("Failed to log order status change", e);
        }
    }

    @Async("auditExecutor")
    public void logOrderRetry(Order order, String userId, String retryReason) {
        try {
            AuditLog log = new AuditLog();
            log.setUserId(userId);
            log.setOrderId(order.getId());
            log.setAction("ORDER_RETRY");
            log.setRequestData("Retry reason: " + retryReason + ", Attempt: " + order.getRetryCount());
            log.setLevel(LogLevel.WARN);

            auditLogRepository.save(log);

        } catch (Exception e) {
            logger.error("Failed to log order retry", e);
        }
    }

    @Async("auditExecutor")
    public void logTaskError(ProvisioningTask task, String errorMessage) {
        try {
            AuditLog log = new AuditLog();
            log.setOrderId(task.getOrder().getId());
            log.setAction("TASK_FAILED");
            log.setRequestData("Task ID: " + task.getTaskId() + ", Error: " + errorMessage);
            log.setLevel(LogLevel.ERROR);

            auditLogRepository.save(log);

        } catch (Exception e) {
            logger.error("Failed to log task error", e);
        }
    }

    @Async("auditExecutor")
    public void logApiCall(String userId, String action, String requestData, String responseData,
                           HttpServletRequest request) {
        try {
            AuditLog log = new AuditLog();
            log.setUserId(userId);
            log.setAction(action);
            log.setRequestData(requestData);
            log.setResponseData(responseData);
            log.setIpAddress(getClientIpAddress(request));
            log.setUserAgent(request.getHeader("User-Agent"));
            log.setLevel(LogLevel.INFO);

            auditLogRepository.save(log);

        } catch (Exception e) {
            logger.error("Failed to log API call", e);
        }
    }

    @Async("auditExecutor")
    public void logError(String action, String errorMessage) {
        try {
            AuditLog log = new AuditLog();
            log.setAction(action);
            log.setRequestData(errorMessage);
            log.setLevel(LogLevel.ERROR);

            auditLogRepository.save(log);

        } catch (Exception e) {
            logger.error("Failed to log error", e);
        }
    }

    private String getClientIpAddress(HttpServletRequest request) {
        String xForwardedForHeader = request.getHeader("X-Forwarded-For");
        if (xForwardedForHeader == null) {
            return request.getRemoteAddr();
        } else {
            return xForwardedForHeader.split(",")[0];
        }
    }
}