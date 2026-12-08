package com.example.EnterpriseProject.payload.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MachineRoutingResponseDto {
    private StepRoutingDto stepRouting;
    private List<TwinStepDto> routingConfigs;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StepRoutingDto {
        private String mainKey;
        private Integer mode;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TwinStepDto {
        private Long id;
        private String product;
        private String line;
        private String step;
        private Integer twinStep;
        private Integer mode;
        private Boolean allowCarrierSwap;
        private Boolean isPicker;
        private Integer sfcTriggerStep;
    }
}

