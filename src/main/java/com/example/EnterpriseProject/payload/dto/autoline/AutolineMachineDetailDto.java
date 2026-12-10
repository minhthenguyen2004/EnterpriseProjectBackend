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
public class AutolineMachineDetailDto {
    private InfoDto info;
    private RuntimeDto runtime;
    private List<SerialNumberItemDto> serialNumbers;
    private List<HourlyYieldDto> hourlyYieldData;
    private List<HourlyErrorCodeDto> hourlyErrorCodeData;
    private List<SnTelemetryDto.KeyPartItemDto> keyParts;
    private List<SnTelemetryDto.AoiDataItemDto> aoiData;
    private List<SnTelemetryDto.ScrewDataItemDto> screwData;
    private List<SnTelemetryDto.PressFitDataItemDto> pressFitData;
    private List<SnTelemetryDto.VibrationDataItemDto> vibrationData;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class InfoDto {
        private String serialNumber;
        private String productName;
        private String productType;
        private String lineName;
        private String groupName;
        private String machineName;
        private String ipAddress;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RuntimeDto {
        private String totalTime;
        private String runTime;
        private double runPercent;
        private String idleTime;
        private double idlePercent;
        private String stopTime;
        private double stopPercent;
        private String errorTime;
        private double errorPercent;
        private double availability;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SerialNumberItemDto {
        private Long id;
        private String serialNumber;
        private String sequence;
        private String dateTime;
        private String result;
        private String errorCode;
        private List<SequenceEntryDto> sequences;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SequenceEntryDto {
        private Long id;
        private String sequence;
        private String dateTime;
        private String result;
        private String errorCode;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class HourlyYieldDto {
        private String hour;
        private long passQty;
        private long failQty;
        private double yieldRate;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class HourlyErrorCodeDto {
        private String hour;
        private long totalErrors;
        private List<ErrorItemDto> errors;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ErrorItemDto {
        private String code;
        private String name;
        private long count;
    }
}

