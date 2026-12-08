package com.example.EnterpriseProject.service;

import com.example.EnterpriseProject.payload.dto.autoline.AutolineFilterOptionsDto;
import com.example.EnterpriseProject.payload.dto.autoline.AutolineMachineDetailDto;
import com.example.EnterpriseProject.payload.dto.autoline.AutolineOverviewDto;
import com.example.EnterpriseProject.payload.dto.autoline.SnTelemetryDto;

public interface AutolineService {

    AutolineFilterOptionsDto getFilters();

    AutolineOverviewDto getOverview(
            String lineName,
            String productType,
            String productName,
            String startDate,
            String endDate
    );

    AutolineMachineDetailDto getMachineDetail(
            String ipAddress,
            String lineName,
            Integer step,
            String productType,
            String productName,
            String startDate,
            String endDate
    );

    SnTelemetryDto getMachineTelemetry(String ipAddress, String startDate, String endDate);

    SnTelemetryDto getSnTelemetry(Long snDetailId, String ipAddress);
}

