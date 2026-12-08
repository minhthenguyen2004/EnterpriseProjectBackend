package com.example.EnterpriseProject.payload.input;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class MachineValidationKeyRequest {
    @NotBlank(message = "Key Name is required")
    @Size(max = 100)
    private String keyName;

    @Size(max = 100)
    private String displayName;

    @Size(max = 50)
    private String valueType = "string";

    private Boolean isRequired = true;
    private Boolean isBypass = false;
    private Boolean isVerify = true;
    private Boolean isSfcKeyPart = true;
    private Boolean isActive = true;
}

