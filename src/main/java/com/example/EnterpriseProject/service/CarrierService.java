package com.example.EnterpriseProject.service;

import com.example.EnterpriseProject.entity.CarrierInspectionLog;
import com.example.EnterpriseProject.payload.dto.carrier.*;

import java.util.List;

public interface CarrierService {

    CarrierRealtimeResponseDto getRealtimeCarriers(
            String carrierCode,
            String lineName,
            String productName,
            String status
    );

    List<CarrierInspectionLog> getInspectionHistory(String carrierCode);

    CarrierRealtimeResponseDto.CarrierItemDto inspectCarrier(String carrierCode, CarrierInspectRequest request);

    CarrierRealtimeResponseDto.CarrierItemDto lockCarrier(String carrierCode, CarrierLockRequest request);

    CarrierRealtimeResponseDto.CarrierItemDto unlockCarrier(String carrierCode, CarrierLockRequest request);

    List<CarrierInspectionLog> getRecentUnlockHistory();

    CarrierUnlockResultDto unlockCarriersByLine(CarrierUnlockRequest request);

    CarrierUnlockResultDto unlockCarriersBatch(CarrierUnlockRequest request);

    List<CarrierLifecycleConfigDto> getLifecycleConfigs(
            String lineName,
            String productName,
            String carrierType,
            Boolean isActive
    );

    CarrierLifecycleConfigDto createLifecycleConfig(CarrierLifecycleConfigRequest request);

    CarrierLifecycleConfigDto updateLifecycleConfig(Long id, CarrierLifecycleConfigRequest request);

    CarrierLifecycleConfigDto toggleLifecycleConfigActive(Long id);

    void deleteLifecycleConfig(Long id);
}

