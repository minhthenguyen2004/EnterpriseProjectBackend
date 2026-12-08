package com.example.EnterpriseProject.repository;

import com.example.EnterpriseProject.entity.ErrorLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface ErrorLogRepository extends JpaRepository<ErrorLog, Long> {

    List<ErrorLog> findBySerialNumberOrderByCreatedTimeDesc(String serialNumber);

    List<ErrorLog> findByErrorCodeOrderByCreatedTimeDesc(String errorCode);

    List<ErrorLog> findByLineNameAndStep(String lineName, Integer step);

    @Query("SELECT e FROM ErrorLog e WHERE (:lineName IS NULL OR e.lineName = :lineName) " +
            "AND (:productType IS NULL OR e.productType = :productType) " +
            "AND (:productName IS NULL OR LOWER(e.productName) LIKE LOWER(CONCAT('%', :productName, '%'))) " +
            "AND (:startTime IS NULL OR e.createdTime >= :startTime) " +
            "AND (:endTime IS NULL OR e.createdTime <= :endTime) " +
            "ORDER BY e.createdTime DESC, e.id DESC")
    List<ErrorLog> findForAutolineOverview(
            @Param("lineName") String lineName,
            @Param("productType") String productType,
            @Param("productName") String productName,
            @Param("startTime") Instant startTime,
            @Param("endTime") Instant endTime);

    @Query("SELECT e FROM ErrorLog e WHERE e.ipAddress = :ipAddress " +
            "AND (:lineName IS NULL OR e.lineName = :lineName) " +
            "AND (:productType IS NULL OR e.productType = :productType) " +
            "AND (:productName IS NULL OR LOWER(e.productName) LIKE LOWER(CONCAT('%', :productName, '%'))) " +
            "AND (:startTime IS NULL OR e.createdTime >= :startTime) " +
            "AND (:endTime IS NULL OR e.createdTime <= :endTime) " +
            "ORDER BY e.createdTime DESC, e.id DESC")
    List<ErrorLog> findForAutolineMachine(
            @Param("ipAddress") String ipAddress,
            @Param("lineName") String lineName,
            @Param("productType") String productType,
            @Param("productName") String productName,
            @Param("startTime") Instant startTime,
            @Param("endTime") Instant endTime);
}

