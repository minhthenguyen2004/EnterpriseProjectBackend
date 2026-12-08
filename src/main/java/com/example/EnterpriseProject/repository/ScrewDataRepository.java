package com.example.EnterpriseProject.repository;

import com.example.EnterpriseProject.entity.ScrewData;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface ScrewDataRepository extends JpaRepository<ScrewData, Long> {

    List<ScrewData> findByIdSnDetail(Long idSnDetail);

    List<ScrewData> findBySerialNumber(String serialNumber);

    List<ScrewData> findByCarrierCode(String carrierCode);

    @Query("SELECT sc FROM ScrewData sc WHERE sc.idSnDetail IN " +
            "(SELECT s.id FROM SnDetail s WHERE s.ipAddress = :ipAddress " +
            "AND (:startTime IS NULL OR s.inStationTime >= :startTime) " +
            "AND (:endTime IS NULL OR s.inStationTime <= :endTime)) " +
            "ORDER BY sc.createdTime DESC, sc.id DESC")
    List<ScrewData> findByMachineIpInWindow(
            @Param("ipAddress") String ipAddress,
            @Param("startTime") Instant startTime,
            @Param("endTime") Instant endTime);

    @Query("SELECT sc FROM ScrewData sc WHERE sc.idSnDetail IN " +
            "(SELECT s.id FROM SnDetail s WHERE (:ipAddress IS NULL OR s.ipAddress = :ipAddress) " +
            "AND (:step IS NULL OR s.step = :step) " +
            "AND (:serialNumber IS NULL OR s.serialNumber = :serialNumber) " +
            "AND (:carrierCode IS NULL OR s.carrierCode = :carrierCode) " +
            "AND (s.id = :snDetailId OR :serialNumber IS NOT NULL OR :carrierCode IS NOT NULL)) " +
            "AND (:serialNumber IS NULL OR sc.serialNumber IS NULL OR sc.serialNumber = :serialNumber) " +
            "AND (:carrierCode IS NULL OR sc.carrierCode IS NULL OR sc.carrierCode = :carrierCode) " +
            "ORDER BY sc.createdTime DESC, sc.id DESC")
    List<ScrewData> findBySnDetailCriteria(
            @Param("snDetailId") Long snDetailId,
            @Param("ipAddress") String ipAddress,
            @Param("carrierCode") String carrierCode,
            @Param("serialNumber") String serialNumber,
            @Param("step") Integer step);
}

