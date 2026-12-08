package com.example.EnterpriseProject.payload.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MachinePressfitConfigDto {
    private Long id;
    private String position;
    private Boolean isRequired;
    private Boolean isActive;
    private SpecMetricDto force;
    private SpecMetricDto time;
    private SpecMetricDto distance;
}

