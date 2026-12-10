package com.example.EnterpriseProject.repository;

import com.example.EnterpriseProject.entity.PressFitData;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface PressFitDataRepository extends JpaRepository<PressFitData, Long> {

    List<PressFitData> findByIdSnDetail(Long idSnDetail);

    List<PressFitData> findBySerialNumber(String serialNumber);

    List<PressFitData> findByCarrierCode(String carrierCode);

    @Query("""
            SELECT p FROM PressFitData p
            JOIN SnDetail s ON s.id = p.idSnDetail
            WHERE s.ipAddress = :ipAddress
              AND (:startTime IS NULL OR s.inStationTime >= :startTime)
              AND (:endTime IS NULL OR s.inStationTime <= :endTime)
            ORDER BY p.id DESC
            """)
    List<PressFitData> findByMachineIpInWindow(
            @Param("ipAddress") String ipAddress,
            @Param("startTime") Instant startTime,
            @Param("endTime") Instant endTime
    );

    @Query("""
            SELECT p FROM PressFitData p
            JOIN SnDetail s ON s.id = p.idSnDetail
            WHERE (:snDetailId IS NULL OR p.idSnDetail = :snDetailId)
              AND (:ipAddress IS NULL OR s.ipAddress = :ipAddress)
              AND (:carrierCode IS NULL OR p.carrierCode = :carrierCode)
              AND (:serialNumber IS NULL OR p.serialNumber = :serialNumber)
              AND (:step IS NULL OR s.step = :step)
            ORDER BY p.id DESC
            """)
    List<PressFitData> findBySnDetailCriteria(
            @Param("snDetailId") Long snDetailId,
            @Param("ipAddress") String ipAddress,
            @Param("carrierCode") String carrierCode,
            @Param("serialNumber") String serialNumber,
            @Param("step") Integer step
    );
}

