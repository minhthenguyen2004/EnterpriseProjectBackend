package com.example.EnterpriseProject.payload.dto.carrier;

import com.example.EnterpriseProject.entity.CarrierInspectionLog;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CarrierUnlockResultDto {
    private int unlockedCount;
    private List<String> failedCodes;
    private List<CarrierRealtimeResponseDto.CarrierItemDto> unlockedCarriers;
    private List<CarrierInspectionLog> logs;
}

