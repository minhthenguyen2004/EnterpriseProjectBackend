package com.example.EnterpriseProject.payload.input;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UpdateMachineStatusRequest {

    @NotBlank(message = "Status is required")
    @Pattern(regexp = "RUN|IDLE|STOP|ERROR", flags = Pattern.Flag.CASE_INSENSITIVE,
            message = "Status must be one of: RUN, IDLE, STOP, ERROR")
    private String status;
}

