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
public class AutolineControlOptionsDto {
    private List<ModelOptionDto> models;
    private List<StationOptionDto> stations;
    private List<String> lines;
    private List<String> customers;
    private List<String> productTypes;
    private List<String> errorSources;
    private List<String> phases;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ModelOptionDto {
        private String id;
        private String name;
        private String productType;
        private String customer;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StationOptionDto {
        private String id;
        private String name;
        private String lineName;
        private Integer step;
        private String hostName;
        private String stationIp;
        private String customer;
        private String productName;
    }
}

