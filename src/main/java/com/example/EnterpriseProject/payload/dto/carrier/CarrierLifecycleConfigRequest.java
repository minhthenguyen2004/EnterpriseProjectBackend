package com.example.EnterpriseProject.payload.dto.carrier;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CarrierLifecycleConfigRequest {
    private String lineName;
    private String productName;
    private String productType;
    private String carrierType;
    private String assignedCarrierCode;
    private String endStep;
    private Integer maxCycles;
    private Integer warningCycles;
    private Integer maxInspectionHours;
    private Integer fixedInspectionHours;
    private Boolean isActive;
    private String note;
}

