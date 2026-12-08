package com.example.EnterpriseProject.payload.input;

import com.example.EnterpriseProject.payload.dto.SpecMetricDto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class MachineScrewConfigRequest {
    @NotBlank(message = "Position is required")
    @Size(max = 50)
    private String position;

    private Boolean isRequired = true;
    private Boolean isActive = true;
    private SpecMetricDto torque;
    private SpecMetricDto angle;
    private SpecMetricDto volume;
    private SpecMetricDto height;
}

