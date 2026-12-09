package com.example.EnterpriseProject.payload.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MachineStatusDto {
    private Long id;
    private String ipAddress;
    private String machineName;
    private String hostName;
    private String productName;
    private String productType;
    private String lineName;
    private String groupName;
    private Integer step;
    private String status;
    private Instant updateDate;
}

