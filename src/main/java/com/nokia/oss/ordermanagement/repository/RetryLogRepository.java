package com.nokia.oss.ordermanagement.repository;

import com.nokia.oss.ordermanagement.entity.RetryLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface RetryLogRepository extends JpaRepository<RetryLog, Long> {

    List<RetryLog> findByOrderIdOrderByTimestampDesc(String orderId);

    List<RetryLog> findByOrderIdAndAttemptCount(String orderId, Integer attemptCount);

    @Query("SELECT rl FROM RetryLog rl WHERE rl.timestamp >= :fromDate ORDER BY rl.timestamp DESC")
    List<RetryLog> findRecentRetries(@Param("fromDate") LocalDateTime fromDate);

    @Query("SELECT COUNT(rl) FROM RetryLog rl WHERE rl.order.id = :orderId")
    Long countRetriesByOrderId(@Param("orderId") String orderId);

    int countByOrder_OrderId(String orderId);
}