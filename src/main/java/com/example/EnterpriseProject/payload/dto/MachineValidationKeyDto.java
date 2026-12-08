package com.example.EnterpriseProject.payload.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MachineValidationKeyDto {
    private Long id;
    private String step;
    private String keyName;
    private String displayName;
    private String valueType;
    private Boolean isRequired;
    private Boolean isBypass;
    private Boolean isVerify;
    private Boolean isSfcKeyPart;
    private Boolean isActive;
}

