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
}

