package com.nokia.oss.ordermanagement.repository;

import com.nokia.oss.ordermanagement.entity.Order;
import com.nokia.oss.ordermanagement.entity.Order.OrderStatus;
import com.nokia.oss.ordermanagement.entity.Order.Priority;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface OrderRepository extends JpaRepository<Order, String>, JpaSpecificationExecutor<Order> {

    // Basic queries
    List<Order> findByStatus(OrderStatus status);

    List<Order> findByCustomerId(String customerId);

    List<Order> findByCustomerNameContainingIgnoreCase(String customerName);

    List<Order> findByServiceType(String serviceType);

    List<Order> findByPriority(Priority priority);

    List<Order> findByCreatedBy(String createdBy);

    // Date range queries
    List<Order> findByCreatedOnBetween(LocalDateTime startDate, LocalDateTime endDate);

    List<Order> findByScheduledDateBetween(LocalDateTime startDate, LocalDateTime endDate);

    // Complex queries
    @Query("SELECT o FROM Order o WHERE " +
            "(:customerId IS NULL OR o.customerId = :customerId) AND " +
            "(:customerName IS NULL OR LOWER(o.customerName) LIKE LOWER(CONCAT('%', :customerName, '%'))) AND " +
            "(:serviceType IS NULL OR o.serviceType = :serviceType) AND " +
            "(:status IS NULL OR o.status = :status) AND " +
            "(:priority IS NULL OR o.priority = :priority) AND " +
            "(:fromDate IS NULL OR o.createdOn >= :fromDate) AND " +
            "(:toDate IS NULL OR o.createdOn <= :toDate)")
    Page<Order> findOrdersWithFilters(
            @Param("customerId") String customerId,
            @Param("customerName") String customerName,
            @Param("serviceType") String serviceType,
            @Param("status") OrderStatus status,
            @Param("priority") Priority priority,
            @Param("fromDate") LocalDateTime fromDate,
            @Param("toDate") LocalDateTime toDate,
            Pageable pageable
    );

    // Failed orders for retry
    @Query("SELECT o FROM Order o WHERE o.status = 'FAILED' AND o.retryCount < :maxRetries")
    List<Order> findFailedOrdersForRetry(@Param("maxRetries") Integer maxRetries);

    // Statistics queries
    @Query("SELECT COUNT(o) FROM Order o WHERE o.status = :status")
    Long countByStatus(@Param("status") OrderStatus status);

    @Query("SELECT COUNT(o) FROM Order o WHERE o.createdOn >= :fromDate")
    Long countOrdersCreatedSince(@Param("fromDate") LocalDateTime fromDate);

    @Query("SELECT o.status, COUNT(o) FROM Order o GROUP BY o.status")
    List<Object[]> getOrderStatusStatistics();

    @Query("SELECT o.serviceType, COUNT(o) FROM Order o GROUP BY o.serviceType")
    List<Object[]> getServiceTypeStatistics();

    // Recent orders
    @Query("SELECT o FROM Order o ORDER BY o.createdOn DESC")
    Page<Order> findRecentOrders(Pageable pageable);

    // Orders by date range with status
    @Query("SELECT o FROM Order o WHERE o.createdOn >= :fromDate AND o.status = :status ORDER BY o.createdOn DESC")
    List<Order> findOrdersByDateAndStatus(@Param("fromDate") LocalDateTime fromDate, @Param("status") OrderStatus status);
}
