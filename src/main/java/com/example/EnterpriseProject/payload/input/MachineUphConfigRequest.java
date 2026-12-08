package com.example.EnterpriseProject.payload.input;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class MachineUphConfigRequest {
    @NotNull(message = "Target UPH is required")
    @Min(value = 1, message = "Target UPH must be > 0")
    private Integer targetUph;

    @NotNull(message = "Target Cycle Time is required")
    @DecimalMin(value = "0.01", message = "Target Cycle Time must be > 0")
    private BigDecimal targetCycleTime;

    @NotNull(message = "Warning Tolerance is required")
    @DecimalMin(value = "0.0", message = "Warning Tolerance must be >= 0")
    @DecimalMax(value = "100.0", message = "Warning Tolerance must be <= 100")
    private BigDecimal warningTolerance;

    private Boolean enableUphMonitoring = true;
}

