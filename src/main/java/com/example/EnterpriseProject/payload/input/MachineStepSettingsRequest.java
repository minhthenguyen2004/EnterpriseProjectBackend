package com.example.EnterpriseProject.payload.input;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class MachineStepSettingsRequest {
    @NotBlank(message = "Main Key is required")
    @Size(max = 100)
    private String mainKey;

    private Integer mode = 0;
}

