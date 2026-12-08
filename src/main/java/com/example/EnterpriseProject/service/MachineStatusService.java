package com.example.EnterpriseProject.service;

import com.example.EnterpriseProject.payload.dto.MachineStatusDto;
import com.example.EnterpriseProject.payload.dto.MachineStatusHistoryDto;
import com.example.EnterpriseProject.payload.dto.MachineStatusListResponseDto;

import java.util.List;

public interface MachineStatusService {

    MachineStatusListResponseDto getMachineStatuses(String productType, String status, String sortBy);

    List<MachineStatusHistoryDto> getMachineStatusHistory(Long machineId);

    MachineStatusDto updateMachineStatus(Long machineId, String newStatus);
}

