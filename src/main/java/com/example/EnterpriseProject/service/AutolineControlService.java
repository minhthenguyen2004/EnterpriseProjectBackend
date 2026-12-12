package com.example.EnterpriseProject.service;

import com.example.EnterpriseProject.payload.dto.control.*;

import java.util.List;

public interface AutolineControlService {

    AutolineControlOptionsDto getOptions(String mode, String customer);

    SfcContextResponseDto getSfcContext(
            String mode,
            String customer,
            String searchTerm,
            String productFamily,
            String stationGroup
    );

    AlabelProcessLookupDto lookupAlabelProcess(String searchType, String query, String model);

    List<AlabelSnDetailRowDto> searchSnDetails(String targetType, String targetCode, String model, Integer topLimit);

    List<AlabelErrorLogRowDto> searchErrorLogs(
            String targetType,
            String targetCode,
            String model,
            String productType,
            String line,
            String errorSource,
            String stage,
            String station,
            Integer topLimit
    );

    ActionLogPageResponseDto searchActionLogs(
            String fromDate,
            String toDate,
            String actionType,
            String subsystem,
            String keyword,
            Integer page,
            Integer size
    );
}

