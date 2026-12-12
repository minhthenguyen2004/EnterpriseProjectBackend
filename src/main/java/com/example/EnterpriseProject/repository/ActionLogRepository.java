package com.example.EnterpriseProject.repository;

import com.example.EnterpriseProject.entity.ActionLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface ActionLogRepository extends JpaRepository<ActionLog, Long> {

    List<ActionLog> findByEmployeeIdOrderByCreatedAtDesc(String employeeId);

    List<ActionLog> findByTableNameOrderByCreatedAtDesc(String tableName);

    @Query("SELECT a FROM ActionLog a WHERE a.machineName = :machineName " +
            "OR (a.productName = :productName AND COALESCE(a.lineName, '') = COALESCE(:lineName, '') " +
            "AND COALESCE(a.step, -1) = COALESCE(:step, -1)) " +
            "ORDER BY a.createdAt DESC, a.id DESC")
    List<ActionLog> findByMachineScope(
            @Param("machineName") String machineName,
            @Param("productName") String productName,
            @Param("lineName") String lineName,
            @Param("step") Integer step);

    @Query("""
            SELECT a FROM ActionLog a
            WHERE (:fromTime IS NULL OR a.createdAt >= :fromTime)
              AND (:toTime IS NULL OR a.createdAt <= :toTime)
              AND (:actionType IS NULL OR LOWER(TRIM(a.actionType)) = LOWER(TRIM(:actionType)))
              AND (:category IS NULL OR LOWER(TRIM(a.category)) = LOWER(TRIM(:category)))
              AND (:keyword IS NULL
                   OR LOWER(COALESCE(a.employeeId, '')) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(COALESCE(a.userName, '')) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(COALESCE(a.recordId, '')) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(COALESCE(a.tableName, '')) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(COALESCE(a.description, '')) LIKE LOWER(CONCAT('%', :keyword, '%')))
            ORDER BY a.createdAt DESC, a.id DESC
            """)
    Page<ActionLog> searchActionLogs(
            @Param("fromTime") Instant fromTime,
            @Param("toTime") Instant toTime,
            @Param("actionType") String actionType,
            @Param("category") String category,
            @Param("keyword") String keyword,
            Pageable pageable);
}

