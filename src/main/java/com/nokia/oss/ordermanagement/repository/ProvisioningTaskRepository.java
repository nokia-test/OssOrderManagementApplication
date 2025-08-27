package com.nokia.oss.ordermanagement.repository;

import com.nokia.oss.ordermanagement.entity.ProvisioningTask;
import com.nokia.oss.ordermanagement.entity.ProvisioningTask.TaskStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface ProvisioningTaskRepository extends JpaRepository<ProvisioningTask, Long> {

    List<ProvisioningTask> findByOrderId(String orderId);

    List<ProvisioningTask> findByStatus(TaskStatus status);

    Optional<ProvisioningTask> findByTaskId(String taskId);

    Optional<ProvisioningTask> findByNspRequestId(String nspRequestId);

    @Query("SELECT pt FROM ProvisioningTask pt WHERE pt.status = :status AND pt.createdOn < :before")
    List<ProvisioningTask> findStuckTasks(@Param("status") TaskStatus status, @Param("before") LocalDateTime before);

    @Query("SELECT pt FROM ProvisioningTask pt JOIN pt.order o WHERE o.id = :orderId AND pt.status = 'FAILED'")
    List<ProvisioningTask> findFailedTasksByOrderId(@Param("orderId") String orderId);
}
