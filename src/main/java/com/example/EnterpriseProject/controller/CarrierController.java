package com.example.EnterpriseProject.controller;

import com.example.EnterpriseProject.entity.CarrierInspectionLog;
import com.example.EnterpriseProject.payload.dto.carrier.*;
import com.example.EnterpriseProject.payload.output.DataResponse;
import com.example.EnterpriseProject.service.CarrierService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Carrier Config & Monitoring", description = "Endpoints for real-time carrier monitoring, inspection, lock/unlock, and lifecycle config CRUD")
@RestController
@RequestMapping("/api/carriers")
@RequiredArgsConstructor
public class CarrierController {

    private final CarrierService carrierService;

    @Operation(summary = "Get real-time carriers and KPIs")
    @GetMapping("/realtime")
    public ResponseEntity<DataResponse<CarrierRealtimeResponseDto>> getRealtimeCarriers(
            @RequestParam(required = false) String carrierCode,
            @RequestParam(required = false) String lineName,
            @RequestParam(required = false) String productName,
            @RequestParam(required = false, defaultValue = "ALL") String status
    ) {
        return ResponseEntity.ok(DataResponse.ok(
                carrierService.getRealtimeCarriers(carrierCode, lineName, productName, status)
        ));
    }

    @Operation(summary = "Get carrier inspection history")
    @GetMapping("/{carrierCode}/inspections")
    public ResponseEntity<DataResponse<List<CarrierInspectionLog>>> getInspectionHistory(
            @PathVariable String carrierCode
    ) {
        return ResponseEntity.ok(DataResponse.ok(carrierService.getInspectionHistory(carrierCode)));
    }

    @Operation(summary = "Submit carrier inspection & optional cycle reset")
    @PostMapping("/{carrierCode}/inspect")
    public ResponseEntity<DataResponse<CarrierRealtimeResponseDto.CarrierItemDto>> inspectCarrier(
            @PathVariable String carrierCode,
            @RequestBody(required = false) CarrierInspectRequest request
    ) {
        return ResponseEntity.ok(DataResponse.ok(carrierService.inspectCarrier(carrierCode, request)));
    }

    @Operation(summary = "Lock carrier")
    @PostMapping("/{carrierCode}/lock")
    public ResponseEntity<DataResponse<CarrierRealtimeResponseDto.CarrierItemDto>> lockCarrier(
            @PathVariable String carrierCode,
            @RequestBody(required = false) CarrierLockRequest request
    ) {
        return ResponseEntity.ok(DataResponse.ok(carrierService.lockCarrier(carrierCode, request)));
    }

    @Operation(summary = "Unlock carrier")
    @PostMapping("/{carrierCode}/unlock")
    public ResponseEntity<DataResponse<CarrierRealtimeResponseDto.CarrierItemDto>> unlockCarrier(
            @PathVariable String carrierCode,
            @RequestBody(required = false) CarrierLockRequest request
    ) {
        return ResponseEntity.ok(DataResponse.ok(carrierService.unlockCarrier(carrierCode, request)));
    }

    @Operation(summary = "Get recent unlock and inspection history")
    @GetMapping("/unlock/history")
    public ResponseEntity<DataResponse<List<CarrierInspectionLog>>> getRecentUnlockHistory() {
        return ResponseEntity.ok(DataResponse.ok(carrierService.getRecentUnlockHistory()));
    }

    @Operation(summary = "Unlock all locked carriers by line")
    @PostMapping("/unlock/line")
    public ResponseEntity<DataResponse<CarrierUnlockResultDto>> unlockCarriersByLine(
            @RequestBody CarrierUnlockRequest request
    ) {
        return ResponseEntity.ok(DataResponse.ok(carrierService.unlockCarriersByLine(request)));
    }

    @Operation(summary = "Unlock multiple carriers in batch")
    @PostMapping("/unlock/batch")
    public ResponseEntity<DataResponse<CarrierUnlockResultDto>> unlockCarriersBatch(
            @RequestBody CarrierUnlockRequest request
    ) {
        return ResponseEntity.ok(DataResponse.ok(carrierService.unlockCarriersBatch(request)));
    }

    @Operation(summary = "List carrier lifecycle configs")
    @GetMapping("/configs")
    public ResponseEntity<DataResponse<List<CarrierLifecycleConfigDto>>> getLifecycleConfigs(
            @RequestParam(required = false) String lineName,
            @RequestParam(required = false) String productName,
            @RequestParam(required = false) String carrierType,
            @RequestParam(required = false) Boolean isActive
    ) {
        return ResponseEntity.ok(DataResponse.ok(
                carrierService.getLifecycleConfigs(lineName, productName, carrierType, isActive)
        ));
    }

    @Operation(summary = "Create carrier lifecycle config")
    @PostMapping("/configs")
    public ResponseEntity<DataResponse<CarrierLifecycleConfigDto>> createLifecycleConfig(
            @RequestBody CarrierLifecycleConfigRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(DataResponse.ok(carrierService.createLifecycleConfig(request)));
    }

    @Operation(summary = "Update carrier lifecycle config")
    @PutMapping("/configs/{id}")
    public ResponseEntity<DataResponse<CarrierLifecycleConfigDto>> updateLifecycleConfig(
            @PathVariable Long id,
            @RequestBody CarrierLifecycleConfigRequest request
    ) {
        return ResponseEntity.ok(DataResponse.ok(carrierService.updateLifecycleConfig(id, request)));
    }

    @Operation(summary = "Toggle carrier lifecycle config active flag")
    @PatchMapping("/configs/{id}/toggle-active")
    public ResponseEntity<DataResponse<CarrierLifecycleConfigDto>> toggleLifecycleConfigActive(
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(DataResponse.ok(carrierService.toggleLifecycleConfigActive(id)));
    }

    @Operation(summary = "Delete carrier lifecycle config")
    @DeleteMapping("/configs/{id}")
    public ResponseEntity<DataResponse<Void>> deleteLifecycleConfig(@PathVariable Long id) {
        carrierService.deleteLifecycleConfig(id);
        return ResponseEntity.ok(DataResponse.ok("Deleted", null));
    }
}

