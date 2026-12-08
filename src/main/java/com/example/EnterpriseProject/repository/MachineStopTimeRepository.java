package com.example.EnterpriseProject.repository;

import com.example.EnterpriseProject.entity.MachineStopTime;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MachineStopTimeRepository extends JpaRepository<MachineStopTime, Integer> {

    List<MachineStopTime> findByMachineName(String machineName);

    Optional<MachineStopTime> findByMachineNameAndDateNow(String machineName, String dateNow);

    List<MachineStopTime> findByDateNow(String dateNow);
}

