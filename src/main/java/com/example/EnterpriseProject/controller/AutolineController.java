package com.example.EnterpriseProject.controller;

import com.example.EnterpriseProject.payload.dto.autoline.AutolineFilterOptionsDto;
import com.example.EnterpriseProject.payload.dto.autoline.AutolineMachineDetailDto;
import com.example.EnterpriseProject.payload.dto.autoline.AutolineOverviewDto;
import com.example.EnterpriseProject.payload.dto.autoline.SnTelemetryDto;
import com.example.EnterpriseProject.payload.output.DataResponse;
import com.example.EnterpriseProject.service.AutolineService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Automation Line", description = "Endpoints for Automation Line Management overview, machine detail, and SN telemetry")
@RestController
@RequestMapping("/api/autoline")
@RequiredArgsConstructor
public class AutolineController {

    private final AutolineService autolineService;

    @Operation(summary = "Get autoline filter options", description = "Returns dynamic lines, product types, and product name suggestions.")
    @GetMapping("/filters")
    public ResponseEntity<DataResponse<AutolineFilterOptionsDto>> getFilters() {
        return ResponseEntity.ok(DataResponse.ok(autolineService.getFilters()));
    }

    @Operation(summary = "Get autoline overview", description = "Returns line KPIs, machine flow cards, top error codes, hourly trend, and runtime overview.")
    @GetMapping("/overview")
    public ResponseEntity<DataResponse<AutolineOverviewDto>> getOverview(
            @RequestParam(required = false) String lineName,
            @RequestParam(required = false, defaultValue = "all") String productType,
            @RequestParam(required = false) String productName,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate
    ) {
        return ResponseEntity.ok(DataResponse.ok(
                autolineService.getOverview(lineName, productType, productName, startDate, endDate)
        ));
    }

    @Operation(summary = "Get autoline machine detail", description = "Returns machine info, runtime breakdown, recent serial numbers, hourly yield/error charts, and initial SN telemetry.")
    @GetMapping("/machines/{ipAddress}/detail")
    public ResponseEntity<DataResponse<AutolineMachineDetailDto>> getMachineDetail(
            @PathVariable String ipAddress,
            @RequestParam(required = false) String lineName,
            @RequestParam(required = false) Integer step,
            @RequestParam(required = false, defaultValue = "all") String productType,
            @RequestParam(required = false) String productName,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate
    ) {
        return ResponseEntity.ok(DataResponse.ok(
                autolineService.getMachineDetail(ipAddress, lineName, step, productType, productName, startDate, endDate)
        ));
    }

    @Operation(summary = "Get machine telemetry by IP", description = "Returns Key Parts, AOI Data, and Screw Data scoped to a machine IP address.")
    @GetMapping("/machines/{ipAddress}/telemetry")
    public ResponseEntity<DataResponse<SnTelemetryDto>> getMachineTelemetry(
            @PathVariable String ipAddress,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate
    ) {
        return ResponseEntity.ok(DataResponse.ok(
                autolineService.getMachineTelemetry(ipAddress, startDate, endDate)
        ));
    }

    @Operation(summary = "Get SN telemetry", description = "Returns Key Parts, AOI Data, and Screw Data for a specific SnDetail ID (scoped to machine IP).")
    @GetMapping("/sn-details/{snDetailId}/telemetry")
    public ResponseEntity<DataResponse<SnTelemetryDto>> getSnTelemetry(
            @PathVariable Long snDetailId,
            @RequestParam(required = false) String ipAddress
    ) {
        return ResponseEntity.ok(DataResponse.ok(autolineService.getSnTelemetry(snDetailId, ipAddress)));
    }
}

