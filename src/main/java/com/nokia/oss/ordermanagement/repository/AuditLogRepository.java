package com.nokia.oss.ordermanagement.repository;

import com.nokia.oss.ordermanagement.entity.AuditLog;
import com.nokia.oss.ordermanagement.entity.AuditLog.LogLevel;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    List<AuditLog> findByUserIdOrderByTimestampDesc(String userId);

    List<AuditLog> findByOrderIdOrderByTimestampDesc(String orderId);

    List<AuditLog> findByActionOrderByTimestampDesc(String action);

    List<AuditLog> findByLevelOrderByTimestampDesc(LogLevel level);

    @Query("SELECT al FROM AuditLog al WHERE al.timestamp >= :fromDate ORDER BY al.timestamp DESC")
    Page<AuditLog> findRecentLogs(@Param("fromDate") LocalDateTime fromDate, Pageable pageable);

    @Query("SELECT al FROM AuditLog al WHERE " +
            "(:userId IS NULL OR al.userId = :userId) AND " +
            "(:orderId IS NULL OR al.orderId = :orderId) AND " +
            "(:action IS NULL OR al.action = :action) AND " +
            "(:fromDate IS NULL OR al.timestamp >= :fromDate) AND " +
            "(:toDate IS NULL OR al.timestamp <= :toDate)")
    Page<AuditLog> findLogsWithFilters(
            @Param("userId") String userId,
            @Param("orderId") String orderId,
            @Param("action") String action,
            @Param("fromDate") LocalDateTime fromDate,
            @Param("toDate") LocalDateTime toDate,
            Pageable pageable
    );

    // Cleanup old logs (for data retention policy)
    @Query("DELETE FROM AuditLog al WHERE al.timestamp < :cutoffDate")
    void deleteLogsOlderThan(@Param("cutoffDate") LocalDateTime cutoffDate);
}