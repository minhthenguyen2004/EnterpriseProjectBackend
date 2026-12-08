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
public class AutolineOverviewDto {
    private KpiDto kpi;
    private List<AutolineMachineCardDto> machines;
    private List<TopErrorDto> topErrors;
    private List<HourlyTrendDto> hourlyTrend;
    private RuntimeOverviewDto runtimeOverview;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class KpiDto {
        private KpiMetricDto input;
        private KpiMetricDto output;
        private KpiMetricDto yieldRate;
        private KpiMetricDto uph;
        private KpiMetricDto cycleTime;
        private KpiMetricDto performance;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class KpiMetricDto {
        private double value;
        private Double target;
        private Double standard;
        private String unit;
        private String diff;
        private Long ngCount;
        private String status;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AutolineMachineCardDto {
        private String id;
        private String stationNo;
        private String machineName;
        private String name;
        private String hostName;
        private String model;
        private String productType;
        private String lineName;
        private Integer step;
        private String status;
        private long input;
        private long output;
        private long ngCount;
        private double yieldRate;
        private double taktTime;
        private String ip;
        private double uptimePct;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TopErrorDto {
        private String code;
        private String title;
        private String station;
        private long count;
        private double percentage;
        private String severity;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class HourlyTrendDto {
        private String time;
        private long output;
        private double yieldRate;
        private double targetYield;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RuntimeOverviewDto {
        private double totalHours;
        private double runPct;
        private double idlePct;
        private double stopPct;
        private double errorPct;
        private String runHours;
        private String idleHours;
        private String stopHours;
        private String errorHours;
        private List<MachineRuntimeItemDto> machineDetails;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MachineRuntimeItemDto {
        private String name;
        private double run;
        private double idle;
        private double stop;
        private double error;
        private double availability;
    }
}

