package com.example.EnterpriseProject.repository;

import com.example.EnterpriseProject.entity.SnDetail;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface SnDetailRepository extends JpaRepository<SnDetail, Long> {

    List<SnDetail> findBySerialNumber(String serialNumber);

    List<SnDetail> findByCarrierCode(String carrierCode);

    List<SnDetail> findBySerialNumberAndStep(String serialNumber, Integer step);

    List<SnDetail> findByCarrierCodeAndStep(String carrierCode, Integer step);

    List<SnDetail> findByProductNameAndLineName(String productName, String lineName);

    Optional<SnDetail> findFirstBySerialNumberOrderByInStationTimeDesc(String serialNumber);

    Optional<SnDetail> findFirstByCarrierCodeOrderByInStationTimeDesc(String carrierCode);

    @Query("SELECT s FROM SnDetail s WHERE (:lineName IS NULL OR LOWER(TRIM(s.lineName)) = LOWER(TRIM(:lineName))) " +
            "AND (:productType IS NULL OR s.productType IS NULL OR TRIM(s.productType) = '' OR LOWER(TRIM(s.productType)) = LOWER(TRIM(:productType))) " +
            "AND (:productName IS NULL OR LOWER(s.productName) LIKE LOWER(CONCAT('%', :productName, '%'))) " +
            "AND (:startTime IS NULL OR s.inStationTime >= :startTime) " +
            "AND (:endTime IS NULL OR s.inStationTime <= :endTime) " +
            "ORDER BY s.inStationTime DESC, s.id DESC")
    List<SnDetail> findForAutolineOverview(
            @Param("lineName") String lineName,
            @Param("productType") String productType,
            @Param("productName") String productName,
            @Param("startTime") Instant startTime,
            @Param("endTime") Instant endTime);

    @Query("SELECT s FROM SnDetail s WHERE s.ipAddress = :ipAddress " +
            "AND (:lineName IS NULL OR s.lineName IS NULL OR TRIM(s.lineName) = '' OR LOWER(TRIM(s.lineName)) = LOWER(TRIM(:lineName))) " +
            "AND (:productType IS NULL OR s.productType IS NULL OR TRIM(s.productType) = '' OR LOWER(TRIM(s.productType)) = LOWER(TRIM(:productType))) " +
            "AND (:productName IS NULL OR LOWER(s.productName) LIKE LOWER(CONCAT('%', :productName, '%'))) " +
            "AND (:startTime IS NULL OR s.inStationTime >= :startTime) " +
            "AND (:endTime IS NULL OR s.inStationTime <= :endTime) " +
            "ORDER BY s.inStationTime DESC, s.id DESC")
    List<SnDetail> findForAutolineMachine(
            @Param("ipAddress") String ipAddress,
            @Param("lineName") String lineName,
            @Param("productType") String productType,
            @Param("productName") String productName,
            @Param("startTime") Instant startTime,
            @Param("endTime") Instant endTime);
}
