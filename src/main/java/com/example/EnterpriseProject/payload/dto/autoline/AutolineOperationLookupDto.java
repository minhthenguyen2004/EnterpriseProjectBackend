package com.example.EnterpriseProject.payload.dto.autoline;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AutolineOperationLookupDto {

    private String codeType;
    private String serialNumber;
    private String carrierCode;
    private String productName;
    private String productCategory;
    private String lineName;
    private int totalSteps;
    private int completedSteps;
    private Integer selectedStepNumber;
    private List<RoutingStepDto> routingSteps;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RoutingStepDto {
        private Integer stepNumber;
        private String stepCode;
        private String stationName;
        private String groupName;
        private String stationDescription;
        private String passTimestamp;
        private String status;
        private String inspectorId;
        private Double cycleTimeSeconds;
        private String errorCode;
        private String errorDescription;
    }
}

