package com.example.EnterpriseProject.repository;

import com.example.EnterpriseProject.entity.MachineWorkTime;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MachineWorkTimeRepository extends JpaRepository<MachineWorkTime, Long> {

    List<MachineWorkTime> findByWorkDateAndWorkSection(String workDate, Integer workSection);

    List<MachineWorkTime> findByLineNameAndWorkDate(String lineName, String workDate);

    List<MachineWorkTime> findByStationNameAndWorkDate(String stationName, String workDate);
}

