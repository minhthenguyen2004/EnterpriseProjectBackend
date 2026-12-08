package com.example.EnterpriseProject.repository;

import com.example.EnterpriseProject.entity.ActionLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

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
}

