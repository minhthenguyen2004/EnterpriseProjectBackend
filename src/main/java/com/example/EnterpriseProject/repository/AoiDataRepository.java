package com.example.EnterpriseProject.repository;

import com.example.EnterpriseProject.entity.AoiData;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface AoiDataRepository extends JpaRepository<AoiData, Long> {

    List<AoiData> findByIdSnDetail(Long idSnDetail);

    List<AoiData> findBySerialNumber(String serialNumber);

    List<AoiData> findByCarrierCode(String carrierCode);

    @Query("SELECT a FROM AoiData a WHERE a.idSnDetail IN " +
            "(SELECT s.id FROM SnDetail s WHERE s.ipAddress = :ipAddress " +
            "AND (:startTime IS NULL OR s.inStationTime >= :startTime) " +
            "AND (:endTime IS NULL OR s.inStationTime <= :endTime)) " +
            "ORDER BY a.createdTime DESC, a.id DESC")
    List<AoiData> findByMachineIpInWindow(
            @Param("ipAddress") String ipAddress,
            @Param("startTime") Instant startTime,
            @Param("endTime") Instant endTime);

    @Query("SELECT a FROM AoiData a WHERE a.idSnDetail IN " +
            "(SELECT s.id FROM SnDetail s WHERE (:ipAddress IS NULL OR s.ipAddress = :ipAddress) " +
            "AND (:step IS NULL OR s.step = :step) " +
            "AND (:serialNumber IS NULL OR s.serialNumber = :serialNumber) " +
            "AND (:carrierCode IS NULL OR s.carrierCode = :carrierCode) " +
            "AND (s.id = :snDetailId OR :serialNumber IS NOT NULL OR :carrierCode IS NOT NULL)) " +
            "AND (:serialNumber IS NULL OR a.serialNumber IS NULL OR a.serialNumber = :serialNumber) " +
            "AND (:carrierCode IS NULL OR a.carrierCode IS NULL OR a.carrierCode = :carrierCode) " +
            "ORDER BY a.createdTime DESC, a.id DESC")
    List<AoiData> findBySnDetailCriteria(
            @Param("snDetailId") Long snDetailId,
            @Param("ipAddress") String ipAddress,
            @Param("carrierCode") String carrierCode,
            @Param("serialNumber") String serialNumber,
            @Param("step") Integer step);
}

