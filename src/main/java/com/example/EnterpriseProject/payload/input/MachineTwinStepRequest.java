package com.example.EnterpriseProject.payload.input;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class MachineTwinStepRequest {
    @NotNull(message = "Twin Step is required")
    @Min(value = 0, message = "Twin Step must be >= 0")
    private Integer twinStep;

    private Integer mode;
    private Boolean allowCarrierSwap = false;
    private Boolean isPicker = false;
    private Integer sfcTriggerStep;
}

