package com.example.EnterpriseProject.repository;

import com.example.EnterpriseProject.entity.VibrationData;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface VibrationDataRepository extends JpaRepository<VibrationData, Long> {

    List<VibrationData> findByIdSnDetail(Long idSnDetail);

    @Query("""
            SELECT v FROM VibrationData v
            JOIN SnDetail s ON s.id = v.idSnDetail
            WHERE s.ipAddress = :ipAddress
              AND (:startTime IS NULL OR s.inStationTime >= :startTime)
              AND (:endTime IS NULL OR s.inStationTime <= :endTime)
            ORDER BY v.id DESC
            """)
    List<VibrationData> findByMachineIpInWindow(
            @Param("ipAddress") String ipAddress,
            @Param("startTime") Instant startTime,
            @Param("endTime") Instant endTime
    );

    @Query("""
            SELECT v FROM VibrationData v
            JOIN SnDetail s ON s.id = v.idSnDetail
            WHERE (:snDetailId IS NULL OR v.idSnDetail = :snDetailId)
              AND (:ipAddress IS NULL OR s.ipAddress = :ipAddress)
              AND (:carrierCode IS NULL OR s.carrierCode = :carrierCode)
              AND (:serialNumber IS NULL OR s.serialNumber = :serialNumber)
              AND (:step IS NULL OR s.step = :step)
            ORDER BY v.id DESC
            """)
    List<VibrationData> findBySnDetailCriteria(
            @Param("snDetailId") Long snDetailId,
            @Param("ipAddress") String ipAddress,
            @Param("carrierCode") String carrierCode,
            @Param("serialNumber") String serialNumber,
            @Param("step") Integer step
    );
}

