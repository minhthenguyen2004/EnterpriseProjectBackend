package com.example.EnterpriseProject.repository;

import com.example.EnterpriseProject.entity.ErrorLog;
import org.springframework.data.domain.Pageable;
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

    @Query("""
            SELECT e FROM ErrorLog e
            WHERE (:serialNumber IS NULL OR LOWER(TRIM(e.serialNumber)) LIKE LOWER(CONCAT('%', TRIM(:serialNumber), '%')))
              AND (:carrierCode IS NULL OR LOWER(TRIM(e.carrierCode)) LIKE LOWER(CONCAT('%', TRIM(:carrierCode), '%')))
              AND (:productName IS NULL OR LOWER(TRIM(e.productName)) LIKE LOWER(CONCAT('%', TRIM(:productName), '%')))
              AND (:productType IS NULL OR LOWER(TRIM(e.productType)) = LOWER(TRIM(:productType)))
              AND (:lineName IS NULL OR LOWER(TRIM(e.lineName)) = LOWER(TRIM(:lineName)))
              AND (:errorSource IS NULL OR LOWER(TRIM(e.errorSource)) = LOWER(TRIM(:errorSource)))
              AND (:phase IS NULL OR LOWER(TRIM(e.phase)) = LOWER(TRIM(:phase)))
              AND (:groupName IS NULL OR LOWER(TRIM(e.groupName)) = LOWER(TRIM(:groupName)))
            ORDER BY e.createdTime DESC, e.id DESC
            """)
    List<ErrorLog> searchErrorLogsForControl(
            @Param("serialNumber") String serialNumber,
            @Param("carrierCode") String carrierCode,
            @Param("productName") String productName,
            @Param("productType") String productType,
            @Param("lineName") String lineName,
            @Param("errorSource") String errorSource,
            @Param("phase") String phase,
            @Param("groupName") String groupName,
            Pageable pageable);

    @Query("SELECT DISTINCT e.errorSource FROM ErrorLog e WHERE e.errorSource IS NOT NULL AND TRIM(e.errorSource) <> '' ORDER BY e.errorSource")
    List<String> findDistinctErrorSources();

    @Query("SELECT DISTINCT e.phase FROM ErrorLog e WHERE e.phase IS NOT NULL AND TRIM(e.phase) <> '' ORDER BY e.phase")
    List<String> findDistinctPhases();
}

