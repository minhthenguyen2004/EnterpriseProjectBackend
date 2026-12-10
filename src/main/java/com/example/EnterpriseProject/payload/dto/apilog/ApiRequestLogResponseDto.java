package com.example.EnterpriseProject.payload.dto.apilog;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApiRequestLogResponseDto {
    private List<ApiRequestLogItemDto> logs;
    private long totalCount;
    private long successCount;
    private long errorCount;
    private long avgProcessingTimeMs;
}

