package com.example.EnterpriseProject.service;

import com.example.EnterpriseProject.payload.dto.apilog.ApiRequestLogFilterOptionsDto;
import com.example.EnterpriseProject.payload.dto.apilog.ApiRequestLogResponseDto;

public interface ApiRequestLogService {
    ApiRequestLogFilterOptionsDto getFilterOptions();

    ApiRequestLogResponseDto queryLogs(
            String dateTime,
            String area,
            String controller,
            String action,
            String clientIp,
            Integer topLimit
    );
}

