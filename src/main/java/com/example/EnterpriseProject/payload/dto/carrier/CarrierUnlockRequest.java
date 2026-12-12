package com.example.EnterpriseProject.payload.dto.carrier;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CarrierUnlockRequest {
    private String employeeId;
    private String inspectionType;
    private Boolean resetCycleCount;
    private String result;
    private String note;
    private String lineName;
    private String productName;
    private List<String> carrierCodes;
}

