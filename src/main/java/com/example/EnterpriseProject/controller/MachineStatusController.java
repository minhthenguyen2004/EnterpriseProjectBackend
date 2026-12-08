package com.example.EnterpriseProject.controller;

import com.example.EnterpriseProject.payload.dto.MachineStatusDto;
import com.example.EnterpriseProject.payload.dto.MachineStatusHistoryDto;
import com.example.EnterpriseProject.payload.dto.MachineStatusListResponseDto;
import com.example.EnterpriseProject.payload.input.UpdateMachineStatusRequest;
import com.example.EnterpriseProject.payload.output.DataResponse;
import com.example.EnterpriseProject.service.MachineStatusService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Machine Status", description = "Endpoints for real-time machine status monitoring and status history")
@RestController
@RequestMapping("/api/machine-status")
public class MachineStatusController {

    @Autowired
    private MachineStatusService machineStatusService;

    @Operation(summary = "Get machine status list", description = "Returns machine statuses filtered by productType/status along with KPI summary and available product types.")
    @GetMapping
    public ResponseEntity<DataResponse<MachineStatusListResponseDto>> getMachineStatuses(
            @RequestParam(required = false) String productType,
            @RequestParam(required = false) String status,
            @RequestParam(required = false, defaultValue = "default") String sortBy
    ) {
        MachineStatusListResponseDto result = machineStatusService.getMachineStatuses(productType, status, sortBy);
        return ResponseEntity.ok(DataResponse.ok(result));
    }

    @Operation(summary = "Get machine status history", description = "Returns status transition history for a specific machine ordered by latest update.")
    @GetMapping("/{id}/history")
    public ResponseEntity<DataResponse<List<MachineStatusHistoryDto>>> getMachineStatusHistory(
            @PathVariable Long id
    ) {
        List<MachineStatusHistoryDto> history = machineStatusService.getMachineStatusHistory(id);
        return ResponseEntity.ok(DataResponse.ok(history));
    }

    @Operation(summary = "Update machine status", description = "Updates a machine's status and records a history entry when the status changes.")
    @PutMapping("/{id}/status")
    public ResponseEntity<DataResponse<MachineStatusDto>> updateMachineStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateMachineStatusRequest request
    ) {
        MachineStatusDto updated = machineStatusService.updateMachineStatus(id, request.getStatus());
        return ResponseEntity.ok(DataResponse.ok("Machine status updated successfully", updated));
    }
}

