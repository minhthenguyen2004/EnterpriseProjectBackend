package com.example.EnterpriseProject.repository;

import com.example.EnterpriseProject.entity.MachineStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MachineStatusRepository extends JpaRepository<MachineStatus, Long> {

    Optional<MachineStatus> findByIpAddress(String ipAddress);

    List<MachineStatus> findByStatus(String status);

    List<MachineStatus> findByLineName(String lineName);

    @Query("SELECT DISTINCT m.productType FROM MachineStatus m WHERE m.productType IS NOT NULL AND m.productType <> '' ORDER BY m.productType ASC")
    List<String> findDistinctProductTypes();

    @Query("SELECT m FROM MachineStatus m WHERE " +
           "(:productType IS NULL OR m.productType = :productType) AND " +
           "(:status IS NULL OR UPPER(m.status) = UPPER(:status)) " +
           "ORDER BY m.id ASC")
    List<MachineStatus> findByFilters(@Param("productType") String productType,
                                      @Param("status") String status);
}

