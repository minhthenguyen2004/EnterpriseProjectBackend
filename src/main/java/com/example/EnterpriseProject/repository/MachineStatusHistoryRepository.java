package com.example.EnterpriseProject.repository;

import com.example.EnterpriseProject.entity.MachineStatus;
import com.example.EnterpriseProject.entity.MachineStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface MachineStatusHistoryRepository extends JpaRepository<MachineStatusHistory, Long> {

    List<MachineStatusHistory> findByMachineStatus_IdOrderByUpdateDateDesc(Long machineStatusId);

    List<MachineStatusHistory> findByMachineStatusOrderByUpdateDateDesc(MachineStatus machineStatus);

    @Query("SELECT h FROM MachineStatusHistory h WHERE h.machineStatus.id = :idMachineStatus ORDER BY h.updateDate DESC")
    List<MachineStatusHistory> findByIdMachineStatusOrderByUpdateDateDesc(@Param("idMachineStatus") Long idMachineStatus);

    @Query("SELECT h FROM MachineStatusHistory h JOIN FETCH h.machineStatus ms " +
            "WHERE ms.ipAddress IN :ips " +
            "AND (:startTime IS NULL OR h.updateDate >= :startTime) " +
            "AND (:endTime IS NULL OR h.updateDate <= :endTime) " +
            "ORDER BY h.updateDate ASC, h.id ASC")
    List<MachineStatusHistory> findByIpAddressesInWindow(
            @Param("ips") List<String> ips,
            @Param("startTime") Instant startTime,
            @Param("endTime") Instant endTime);
}
