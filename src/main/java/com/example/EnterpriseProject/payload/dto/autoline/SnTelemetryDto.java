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
public class SnTelemetryDto {
    private List<KeyPartItemDto> keyParts;
    private List<AoiDataItemDto> aoiData;
    private List<ScrewDataItemDto> screwData;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class KeyPartItemDto {
        private Long id;
        private String step;
        private String keyName;
        private String value;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AoiDataItemDto {
        private Long id;
        private String type;
        private String step;
        private String camera;
        private String pov;
        private String result;
        private String defectDetail;
        private String confidence;
        private String imagePath;
        private String cropImagePath;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ScrewDataItemDto {
        private Long id;
        private String step;
        private String position;
        private String action;
        private String torque;
        private String angle;
        private double timeS;
        private String result;
        private String errorCode;
        private String time;
    }
}

