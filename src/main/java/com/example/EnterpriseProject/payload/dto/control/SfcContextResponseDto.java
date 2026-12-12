package com.example.EnterpriseProject.payload.dto.control;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SfcContextResponseDto {
    private String serialNumber;
    private String customer;
    private String productFamily;
    private String stationGroup;
    private String host;
    private String stationIp;
    private String lineName;
    private Integer step;
    private List<AutolineControlOptionsDto.StationOptionDto> availableStations;
    private List<SfcKeypartItemDto> keyparts;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SfcKeypartItemDto {
        private String id;
        private boolean selected;
        private String keyName;
        private String keyValue;
        private String step;
        private String sfcFlag;
        private String sfcPrecheck;
        @JsonProperty("isRequired")
        private boolean isRequired;
        private String type;
    }
}

