package com.example.EnterpriseProject.repository;

import com.example.EnterpriseProject.entity.MachineConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MachineConfigRepository extends JpaRepository<MachineConfig, Long> {

    List<MachineConfig> findAllByOrderByIdAsc();

    List<MachineConfig> findByLineNameOrderByStepAscIdAsc(String lineName);

    Optional<MachineConfig> findFirstByStationIp(String stationIp);

    boolean existsByStationIp(String stationIp);

    boolean existsByStationIpAndIdNot(String stationIp, Long id);
}
