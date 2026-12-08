package com.example.EnterpriseProject.service;

import com.example.EnterpriseProject.payload.dto.*;
import com.example.EnterpriseProject.payload.input.*;

import java.util.List;

public interface MachineSubConfigService {

    // Validation Keys (product_configs)
    List<MachineValidationKeyDto> getValidationKeys(Long machineId);
    MachineValidationKeyDto createValidationKey(Long machineId, MachineValidationKeyRequest request);
    MachineValidationKeyDto updateValidationKey(Long machineId, Long keyId, MachineValidationKeyRequest request);
    MachineValidationKeyDto toggleValidationKeyActive(Long machineId, Long keyId);
    void deleteValidationKey(Long machineId, Long keyId);

    // Routing Configs (step_configs)
    MachineRoutingResponseDto getRoutingConfigs(Long machineId);
    MachineRoutingResponseDto saveStepSettings(Long machineId, MachineStepSettingsRequest request);
    MachineRoutingResponseDto.TwinStepDto createTwinStep(Long machineId, MachineTwinStepRequest request);
    MachineRoutingResponseDto.TwinStepDto updateTwinStep(Long machineId, Long stepId, MachineTwinStepRequest request);
    void deleteTwinStep(Long machineId, Long stepId);

    // UPH Config (uph_configs)
    MachineUphConfigDto getUphConfig(Long machineId);
    MachineUphConfigDto saveUphConfig(Long machineId, MachineUphConfigRequest request);

    // Screw Config (screw_configs)
    List<MachineScrewConfigDto> getScrewConfigs(Long machineId);
    MachineScrewConfigDto createScrewConfig(Long machineId, MachineScrewConfigRequest request);
    MachineScrewConfigDto updateScrewConfig(Long machineId, Long screwId, MachineScrewConfigRequest request);
    MachineScrewConfigDto toggleScrewConfigActive(Long machineId, Long screwId);
    void deleteScrewConfig(Long machineId, Long screwId);

    // Pressfit Config (press_fit_configs)
    List<MachinePressfitConfigDto> getPressfitConfigs(Long machineId);
    MachinePressfitConfigDto createPressfitConfig(Long machineId, MachinePressfitConfigRequest request);
    MachinePressfitConfigDto updatePressfitConfig(Long machineId, Long pressfitId, MachinePressfitConfigRequest request);
    MachinePressfitConfigDto togglePressfitConfigActive(Long machineId, Long pressfitId);
    void deletePressfitConfig(Long machineId, Long pressfitId);

    // History & Restore (action_logs)
    List<MachineAuditLogDto> getHistory(Long machineId);
    List<MachineAuditLogDto> rollbackHistory(Long machineId, Long logId);
}

