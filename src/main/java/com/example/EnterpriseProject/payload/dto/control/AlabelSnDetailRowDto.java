package com.example.EnterpriseProject.payload.dto.control;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AlabelSnDetailRowDto {
    private Long id;
    private String key;
    private String value;
    private String station;
    private String updatedAt;
    private String status;
    private String productName;
    private String productType;
    private String lineName;
    private Integer step;
    private String serialNumber;
    private String carrierCode;
    private String yieldDisplay;
    private String empNo;
    private String ipAddress;
}

