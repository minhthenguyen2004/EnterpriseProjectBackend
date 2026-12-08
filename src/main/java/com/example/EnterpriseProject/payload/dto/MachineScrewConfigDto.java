package com.example.EnterpriseProject.payload.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MachineScrewConfigDto {
    private Long id;
    private String position;
    private Boolean isRequired;
    private Boolean isActive;
    private SpecMetricDto torque;
    private SpecMetricDto angle;
    private SpecMetricDto volume;
    private SpecMetricDto height;
}

