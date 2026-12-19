package com.example.EnterpriseProject.payload.dto.control;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AlabelProcessLookupDto {
    private String identifier;
    private String type;
    private String detectedModel;
    private String modelCode;
    private String carrierId;
    private String carrierStatus;
    private String lineName;
    private String currentStation;
    private String currentStationName;
    private String routerStep;
    private String stepName;
    private String wipStatus;
    private KeypartsCountDto keypartsCount;
    private String lastUpdated;
    private List<RouteHistoryItemDto> routeHistory;
    private List<java.util.Map<String, String>> steps;
    private List<java.util.Map<String, String>> keyparts;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class KeypartsCountDto {
        private int bound;
        private int total;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RouteHistoryItemDto {
        private String step;
        private String station;
        private String status;
        private String time;
    }
}

