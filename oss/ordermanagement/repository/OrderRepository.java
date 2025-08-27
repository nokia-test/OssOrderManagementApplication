package com.oss.ordermanagement.repository;

import com.oss.ordermanagement.entity.Order;
import com.nokia.oss.ordermanagement.entity.ProvisioningTask;
import com.nokia.oss.ordermanagement.entity.RetryLog;
import com.nokia.oss.ordermanagement.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, String>, JpaSpecificationExecutor<Order> {

    // Find orders by status
    List<Order> findByStatus(Order.OrderStatus status);

    // Find orders by customer ID
    List<Order> findByCustomerId(String customerId);

    // Find orders by customer name (case-insensitive)
    List<Order> findByCustomerNameContainingIgnoreCase(String customerName);

    // Find orders created between dates
    List<Order> findByCreatedOnBetween(LocalDateTime startDate, LocalDateTime endDate);

    // Find orders by status and date range
    List<Order> findByStatusAndCreatedOnBetween(Order.OrderStatus status, LocalDateTime startDate, LocalDateTime endDate);

    // Find scheduled orders that are ready to process
    @Query("SELECT o FROM Order o WHERE o.status = :status AND o.scheduledTime <= :currentTime")
    List<Order> findScheduledOrdersReadyForProcessing(@Param("status") Order.OrderStatus status, @Param("currentTime") LocalDateTime currentTime);

    // Count orders by status
    long countByStatus(Order.OrderStatus status);

    // Count orders created today
    @Query("SELECT COUNT(o) FROM Order o WHERE DATE(o.createdOn) = CURRENT_DATE")
    long countOrdersCreatedToday();

    // Get orders with failed tasks
    @Query("SELECT DISTINCT o FROM Order o JOIN o.provisioningTasks t WHERE t.status = :taskStatus")
    List<Order> findOrdersWithFailedTasks(@Param("taskStatus") ProvisioningTask.TaskStatus taskStatus);

    // Get orders statistics by date range
    @Query("SELECT DATE(o.createdOn) as orderDate, COUNT(o) as orderCount FROM Order o " +
            "WHERE o.createdOn BETWEEN :startDate AND :endDate " +
            "GROUP BY DATE(o.createdOn) ORDER BY orderDate")
    List<Object[]> getOrdersStatsByDateRange(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    // Get orders statistics by status
    @Query("SELECT o.status as orderStatus, COUNT(o) as orderCount FROM Order o GROUP BY o.status")
    List<Object[]> getOrdersStatsByStatus();

    // Find orders created by user
    List<Order> findByCreatedBy(String createdBy);

    // Find orders that haven't been updated for specified minutes (for cleanup/monitoring)
    @Query("SELECT o FROM Order o WHERE o.status IN :statuses AND o.updatedOn <= :cutoffTime")
    List<Order> findStaleOrders(@Param("statuses") List<Order.OrderStatus> statuses, @Param("cutoffTime") LocalDateTime cutoffTime);
}

@Repository
public interface ProvisioningTaskRepository extends JpaRepository<ProvisioningTask, String> {

    // Find tasks by order
    List<ProvisioningTask> findByOrder(Order order);

    // Find tasks by order ID
    List<ProvisioningTask> findByOrder_OrderId(String orderId);

    // Find tasks by status
    List<ProvisioningTask> findByStatus(ProvisioningTask.TaskStatus status);

    // Find failed tasks
    List<ProvisioningTask> findByStatusAndOrder_Status(ProvisioningTask.TaskStatus taskStatus, Order.OrderStatus orderStatus);

    // Count tasks by status for an order
    long countByOrder_OrderIdAndStatus(String orderId, ProvisioningTask.TaskStatus status);

    // Find tasks by NSP API endpoint
    List<ProvisioningTask> findByNspApiEndpoint(String nspApiEndpoint);

    // Find synchronous vs asynchronous tasks
    List<ProvisioningTask> findByIsSynchronous(boolean isSynchronous);

    // Find tasks completed within time range
    List<ProvisioningTask> findByCompletedOnBetween(LocalDateTime startDate, LocalDateTime endDate);

    // Get task statistics
    @Query("SELECT t.status as taskStatus, COUNT(t) as taskCount FROM ProvisioningTask t GROUP BY t.status")
    List<Object[]> getTasksStatsByStatus();

    // Find long running tasks
    @Query("SELECT t FROM ProvisioningTask t WHERE t.status = :status AND t.createdOn <= :cutoffTime")
    List<ProvisioningTask> findLongRunningTasks(@Param("status") ProvisioningTask.TaskStatus status, @Param("cutoffTime") LocalDateTime cutoffTime);
}

@Repository
public interface RetryLogRepository extends JpaRepository<RetryLog, Long> {

    // Find retry logs by order
    List<RetryLog> findByOrder(Order order);

    // Find retry logs by order ID, ordered by timestamp descending
    List<RetryLog> findByOrder_OrderIdOrderByRetryTimestampDesc(String orderId);

    // Find retry logs by order, ordered by timestamp descending
    List<RetryLog> findByOrderOrderByRetryTimestampDesc(Order order);

    // Count retry attempts for an order
    int countByOrder_OrderId(String orderId);

    // Find retry logs by result
    List<RetryLog> findByRetryResult(RetryLog.RetryResult retryResult);

    // Find retry logs by user
    List<RetryLog> findByRetryBy(String retryBy);

    // Find retry logs within date range
    List<RetryLog> findByRetryTimestampBetween(LocalDateTime startDate, LocalDateTime endDate);

    // Get retry statistics
    @Query("SELECT r.retryResult as result, COUNT(r) as count FROM RetryLog r GROUP BY r.retryResult")
    List<Object[]> getRetryStatsByResult();

    // Find orders with multiple retry attempts
    @Query("SELECT r.order FROM RetryLog r GROUP BY r.order HAVING COUNT(r) >= :minAttempts")
    List<Order> findOrdersWithMultipleRetries(@Param("minAttempts") int minAttempts);

    // Get average retry attempts per order
    @Query("SELECT AVG(retryCount) FROM (SELECT COUNT(r) as retryCount FROM RetryLog r GROUP BY r.order) subquery")
    Double getAverageRetryAttemptsPerOrder();
}

@Repository
public interface UserRepository extends JpaRepository<User, String> {

    // Find user by username
    Optional<User> findByUsername(String username);

    // Find user by email
    Optional<User> findByEmail(String email);

    // Find users by role
    List<User> findByRole(User.UserRole role);

    // Find active users
    List<User> findByIsActive(boolean isActive);

    // Find users by role and active status
    List<User> findByRoleAndIsActive(User.UserRole role, boolean isActive);

    // Check if username exists
    boolean existsByUsername(String username);

    // Check if email exists
    boolean existsByEmail(String email);

    // Find users created within date range
    List<User> findByCreatedOnBetween(LocalDateTime startDate, LocalDateTime endDate);

    // Find users who haven't logged in recently
    @Query("SELECT u FROM User u WHERE u.lastLogin <= :cutoffDate OR u.lastLogin IS NULL")
    List<User> findInactiveUsers(@Param("cutoffDate") LocalDateTime cutoffDate);

    // Count users by role
    long countByRole(User.UserRole role);

    // Count active users
    long countByIsActive(boolean isActive);
}