package com.example.EnterpriseProject.payload.dto.carrier;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CarrierRealtimeResponseDto {

    private KpiDto kpi;
    private List<CarrierItemDto> items;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class KpiDto {
        private long total;
        private long normal;
        private long warning;
        private long inspection;
        private long locked;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CarrierItemDto {
        private String id;
        private String carrierCode;
        private String rfidTag;
        private String lineName;
        private String stationName;
        private String productName;
        private String productType;
        private String carrierType;
        private int currentCycles;
        private int totalCycles;
        private int maxCycles;
        private int warningCycles;
        private double usagePercentage;
        private long hoursSinceLastInspection;
        private String lastInspectionDate;
        private String lastInspector;
        private String lastInspectionResult;
        private String status;
        private String severity;
        private String lockReason;
    }
}

