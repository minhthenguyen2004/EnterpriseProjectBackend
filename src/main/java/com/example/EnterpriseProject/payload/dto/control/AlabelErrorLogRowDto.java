package com.example.EnterpriseProject.payload.dto.control;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AlabelErrorLogRowDto {
    private String id;
    private String station;
    private String code;
    private String source;
    private String stage;
    private String message;
    private String time;
    private String sn;
    private String carrierCode;
}

