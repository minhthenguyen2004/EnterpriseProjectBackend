package com.example.EnterpriseProject.payload.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MachineUphConfigDto {
    private Long id;
    private Integer targetUph;
    private BigDecimal targetCycleTime;
    private BigDecimal warningTolerance;
    private Boolean enableUphMonitoring;
    private Instant updateDate;
}

