package com.nokia.oss.ordermanagement.scheduler;

import com.nokia.oss.ordermanagement.service.ProvisioningService;
import com.nokia.oss.ordermanagement.repository.AuditLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class MaintenanceScheduler {

    private static final Logger logger = LoggerFactory.getLogger(MaintenanceScheduler.class);

    @Autowired
    private ProvisioningService provisioningService;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Value("${oss.maintenance.audit-retention-days:180}")
    private Integer auditRetentionDays;

    // Check for stuck tasks every 15 minutes
    @Scheduled(fixedRate = 900000) // 15 minutes
    public void checkStuckTasks() {
        try {
            logger.info("Running stuck task cleanup");
            provisioningService.retryFailedTasks();
        } catch (Exception e) {
            logger.error("Error during stuck task cleanup", e);
        }
    }

    // Cleanup old audit logs daily at 2 AM
    @Scheduled(cron = "0 0 2 * * *")
    public void cleanupOldAuditLogs() {
        try {
            LocalDateTime cutoffDate = LocalDateTime.now().minusDays(auditRetentionDays);
            logger.info("Cleaning up audit logs older than {}", cutoffDate);
            auditLogRepository.deleteLogsOlderThan(cutoffDate);
            logger.info("Audit log cleanup completed");
        } catch (Exception e) {
            logger.error("Error during audit log cleanup", e);
        }
    }

    // Health check every 5 minutes
    @Scheduled(fixedRate = 300000) // 5 minutes
    public void healthCheck() {
        logger.debug("OSS Order Management system is running");
        // Could add more health checks here like database connectivity, NSP API status, etc.
    }
}