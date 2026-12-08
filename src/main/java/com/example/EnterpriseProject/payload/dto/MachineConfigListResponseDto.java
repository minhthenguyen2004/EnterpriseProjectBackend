package com.example.EnterpriseProject.payload.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MachineConfigListResponseDto {

    private long allCount;
    private long activeCount;
    private long standbyCount;
    private List<MachineConfigSummaryDto> machines;
}

