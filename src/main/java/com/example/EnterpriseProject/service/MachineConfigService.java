package com.example.EnterpriseProject.service;

import com.example.EnterpriseProject.payload.dto.MachineConfigDetailDto;
import com.example.EnterpriseProject.payload.dto.MachineConfigListResponseDto;
import com.example.EnterpriseProject.payload.dto.MachineConfigSummaryDto;
import com.example.EnterpriseProject.payload.input.MachineConfigUpsertRequest;

public interface MachineConfigService {

    MachineConfigListResponseDto getMachineConfigList();

    MachineConfigDetailDto getMachineConfigById(Long id);

    MachineConfigSummaryDto createMachineConfig(MachineConfigUpsertRequest request);

    MachineConfigSummaryDto updateMachineConfig(Long id, MachineConfigUpsertRequest request);

    void deleteMachineConfig(Long id);
}
