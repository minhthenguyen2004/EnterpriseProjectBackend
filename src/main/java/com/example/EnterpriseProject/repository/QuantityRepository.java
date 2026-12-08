package com.example.EnterpriseProject.repository;

import com.example.EnterpriseProject.entity.Quantity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface QuantityRepository extends JpaRepository<Quantity, Long> {

    List<Quantity> findByMachineConfig_Id(Long machineConfigId);

    List<Quantity> findByMoNumber(String moNumber);

    List<Quantity> findByWorkDateAndWorkSection(String workDate, Integer workSection);

    Optional<Quantity> findByMachineConfig_IdAndWorkDateAndWorkSection(
            Long machineConfigId, String workDate, Integer workSection);
}

