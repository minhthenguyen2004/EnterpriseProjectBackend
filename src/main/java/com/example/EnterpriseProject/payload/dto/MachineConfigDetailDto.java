package com.example.EnterpriseProject.payload.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MachineConfigDetailDto {

    private Long id;
    private String customer;
    private String factory;
    private String floor;
    private String productName;
    private String productType;
    private String lineName;
    private String groupName;
    private Integer step;
    private String keys;
    private String machineName;
    private String stationIp;
    private String hostName;
    private String description;
    private Boolean isActive;
    private Boolean isAutoLine;
    private Boolean isSfcPreCheck;
    private Boolean isSfcStation;
    private Boolean sendSfcOnPassOnly;
    private Boolean allowFailPassThrough;
    private Instant createDate;
    private Instant updateDate;
}

