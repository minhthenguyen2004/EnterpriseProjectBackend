package com.example.EnterpriseProject.controller;

import com.example.EnterpriseProject.payload.dto.control.*;
import com.example.EnterpriseProject.payload.output.DataResponse;
import com.example.EnterpriseProject.service.AutolineControlService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Automation Line Control (Search & Lookup)", description = "Read-only search and lookup endpoints for Automation Line Control")
@RestController
@RequestMapping("/api/autoline-control")
@RequiredArgsConstructor
public class AutolineControlController {

    private final AutolineControlService autolineControlService;

    @Operation(summary = "Get dynamic filter options for Automation Line Control")
    @GetMapping("/options")
    public ResponseEntity<DataResponse<AutolineControlOptionsDto>> getOptions(
            @RequestParam(required = false) String mode,
            @RequestParam(required = false) String customer
    ) {
        return ResponseEntity.ok(DataResponse.ok(autolineControlService.getOptions(mode, customer)));
    }

    @Operation(summary = "Search SFC context and keyparts by SN/Carrier, model, station, and customer mode")
    @GetMapping("/sfc/context")
    public ResponseEntity<DataResponse<SfcContextResponseDto>> getSfcContext(
            @RequestParam(required = false) String mode,
            @RequestParam(required = false) String customer,
            @RequestParam(required = false) String searchTerm,
            @RequestParam(required = false) String productFamily,
            @RequestParam(required = false) String stationGroup
    ) {
        return ResponseEntity.ok(DataResponse.ok(
                autolineControlService.getSfcContext(mode, customer, searchTerm, productFamily, stationGroup)
        ));
    }

    @Operation(summary = "Lookup ALABEL process history by SN, Carrier, or Keypart")
    @GetMapping("/alabel/lookup")
    public ResponseEntity<DataResponse<AlabelProcessLookupDto>> lookupAlabelProcess(
            @RequestParam(required = false, defaultValue = "sn") String searchType,
            @RequestParam String query,
            @RequestParam(required = false) String model
    ) {
        return ResponseEntity.ok(DataResponse.ok(
                autolineControlService.lookupAlabelProcess(searchType, query, model)
        ));
    }

    @Operation(summary = "Search SNDetails / Keypart records")
    @GetMapping("/alabel/sn-details")
    public ResponseEntity<DataResponse<List<AlabelSnDetailRowDto>>> searchSnDetails(
            @RequestParam(required = false, defaultValue = "sn") String targetType,
            @RequestParam(required = false) String targetCode,
            @RequestParam(required = false) String model,
            @RequestParam(required = false, defaultValue = "100") Integer topLimit
    ) {
        return ResponseEntity.ok(DataResponse.ok(
                autolineControlService.searchSnDetails(targetType, targetCode, model, topLimit)
        ));
    }

    @Operation(summary = "Search Error Logs with multi-criteria filters")
    @GetMapping("/alabel/error-logs")
    public ResponseEntity<DataResponse<List<AlabelErrorLogRowDto>>> searchErrorLogs(
            @RequestParam(required = false, defaultValue = "sn") String targetType,
            @RequestParam(required = false) String targetCode,
            @RequestParam(required = false) String model,
            @RequestParam(required = false) String productType,
            @RequestParam(required = false) String line,
            @RequestParam(required = false) String errorSource,
            @RequestParam(required = false) String stage,
            @RequestParam(required = false) String station,
            @RequestParam(required = false, defaultValue = "100") Integer topLimit
    ) {
        return ResponseEntity.ok(DataResponse.ok(
                autolineControlService.searchErrorLogs(
                        targetType, targetCode, model, productType, line, errorSource, stage, station, topLimit
                )
        ));
    }

    @Operation(summary = "Search Action Logs with pagination")
    @GetMapping("/action-logs")
    public ResponseEntity<DataResponse<ActionLogPageResponseDto>> searchActionLogs(
            @RequestParam(required = false) String fromDate,
            @RequestParam(required = false) String toDate,
            @RequestParam(required = false) String actionType,
            @RequestParam(required = false) String subsystem,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false, defaultValue = "0") Integer page,
            @RequestParam(required = false, defaultValue = "25") Integer size
    ) {
        return ResponseEntity.ok(DataResponse.ok(
                autolineControlService.searchActionLogs(fromDate, toDate, actionType, subsystem, keyword, page, size)
        ));
    }
}

