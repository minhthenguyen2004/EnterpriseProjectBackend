package com.example.EnterpriseProject.payload.dto.carrier;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CarrierInspectRequest {
    private String inspector;
    private Double coplanarity;
    private String result;
    private Boolean resetCycles;
    private String notes;
}

