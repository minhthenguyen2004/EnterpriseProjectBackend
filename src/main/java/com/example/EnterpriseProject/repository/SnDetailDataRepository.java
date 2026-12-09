package com.example.EnterpriseProject.repository;

import com.example.EnterpriseProject.entity.SnDetail;
import com.example.EnterpriseProject.entity.SnDetailData;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface SnDetailDataRepository extends JpaRepository<SnDetailData, Long> {

    List<SnDetailData> findBySnDetail_Id(Long snDetailId);

    List<SnDetailData> findBySnDetail(SnDetail snDetail);

    @Query("SELECT d FROM SnDetailData d WHERE d.snDetail.id = :idSnDetail")
    List<SnDetailData> findByIdSnDetail(@Param("idSnDetail") Long idSnDetail);

    List<SnDetailData> findByIdKey(Long idKey);

    @Query("SELECT d FROM SnDetailData d JOIN FETCH d.snDetail s " +
            "WHERE s.ipAddress = :ipAddress " +
            "AND (:startTime IS NULL OR s.inStationTime >= :startTime) " +
            "AND (:endTime IS NULL OR s.inStationTime <= :endTime) " +
            "ORDER BY s.inStationTime DESC, d.id DESC")
    List<SnDetailData> findByMachineIpInWindow(
            @Param("ipAddress") String ipAddress,
            @Param("startTime") Instant startTime,
            @Param("endTime") Instant endTime);

    @Query("SELECT d FROM SnDetailData d JOIN FETCH d.snDetail s " +
            "WHERE (:ipAddress IS NULL OR s.ipAddress = :ipAddress) " +
            "AND (:step IS NULL OR s.step = :step) " +
            "AND (:serialNumber IS NULL OR s.serialNumber = :serialNumber) " +
            "AND (:carrierCode IS NULL OR s.carrierCode = :carrierCode) " +
            "AND (s.id = :snDetailId OR :serialNumber IS NOT NULL OR :carrierCode IS NOT NULL) " +
            "ORDER BY s.inStationTime DESC, d.id DESC")
    List<SnDetailData> findBySnDetailCriteria(
            @Param("snDetailId") Long snDetailId,
            @Param("ipAddress") String ipAddress,
            @Param("carrierCode") String carrierCode,
            @Param("serialNumber") String serialNumber,
            @Param("step") Integer step);
    @Query("SELECT d FROM SnDetailData d JOIN FETCH d.snDetail s " +
            "WHERE LOWER(d.value) = LOWER(:value) " +
            "ORDER BY s.inStationTime DESC, d.id DESC")
    List<SnDetailData> findByKeypartValue(@Param("value") String value);
}
