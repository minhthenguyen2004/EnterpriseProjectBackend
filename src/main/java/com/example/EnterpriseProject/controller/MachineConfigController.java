package com.example.EnterpriseProject.controller;

import com.example.EnterpriseProject.payload.dto.*;
import com.example.EnterpriseProject.payload.input.*;
import com.example.EnterpriseProject.payload.output.DataResponse;
import com.example.EnterpriseProject.service.MachineConfigService;
import com.example.EnterpriseProject.service.MachineSubConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Machine Config", description = "Endpoints for machine configuration CRUD and advanced sub-configs")
@RestController
@RequestMapping("/api/machine-configs")
@RequiredArgsConstructor
public class MachineConfigController {

    private final MachineConfigService machineConfigService;
    private final MachineSubConfigService machineSubConfigService;

    @Operation(summary = "Get machine config list", description = "Returns all configured machines with KPI summary counts and SFC/total key ratios.")
    @GetMapping
    public ResponseEntity<DataResponse<MachineConfigListResponseDto>> getMachineConfigList() {
        return ResponseEntity.ok(DataResponse.ok(machineConfigService.getMachineConfigList()));
    }

    @Operation(summary = "Get machine config detail", description = "Returns machine configuration details and operational flags by ID.")
    @GetMapping("/{id}")
    public ResponseEntity<DataResponse<MachineConfigDetailDto>> getMachineConfigById(@PathVariable Long id) {
        return ResponseEntity.ok(DataResponse.ok(machineConfigService.getMachineConfigById(id)));
    }

    @Operation(summary = "Create machine config", description = "Creates a new machine configuration record.")
    @PostMapping
    public ResponseEntity<DataResponse<MachineConfigSummaryDto>> createMachineConfig(
            @Valid @RequestBody MachineConfigUpsertRequest request
    ) {
        MachineConfigSummaryDto created = machineConfigService.createMachineConfig(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(DataResponse.ok("Machine created successfully", created));
    }

    @Operation(summary = "Update machine config", description = "Updates an existing machine configuration record by ID.")
    @PutMapping("/{id}")
    public ResponseEntity<DataResponse<MachineConfigSummaryDto>> updateMachineConfig(
            @PathVariable Long id,
            @Valid @RequestBody MachineConfigUpsertRequest request
    ) {
        MachineConfigSummaryDto updated = machineConfigService.updateMachineConfig(id, request);
        return ResponseEntity.ok(DataResponse.ok("Machine updated successfully", updated));
    }

    @Operation(summary = "Delete machine config", description = "Deletes an existing machine configuration record by ID.")
    @DeleteMapping("/{id}")
    public ResponseEntity<DataResponse<Void>> deleteMachineConfig(@PathVariable Long id) {
        machineConfigService.deleteMachineConfig(id);
        return ResponseEntity.ok(DataResponse.ok("Machine deleted successfully", null));
    }

    // -------------------------------------------------------------------------
    // Tab 2: Validation Keys (product_configs)
    // -------------------------------------------------------------------------

    @Operation(summary = "List validation keys for a machine")
    @GetMapping("/{id}/validation-keys")
    public ResponseEntity<DataResponse<List<MachineValidationKeyDto>>> getValidationKeys(@PathVariable Long id) {
        return ResponseEntity.ok(DataResponse.ok(machineSubConfigService.getValidationKeys(id)));
    }

    @Operation(summary = "Create validation key for a machine")
    @PostMapping("/{id}/validation-keys")
    public ResponseEntity<DataResponse<MachineValidationKeyDto>> createValidationKey(
            @PathVariable Long id,
            @Valid @RequestBody MachineValidationKeyRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(DataResponse.ok("Validation key created", machineSubConfigService.createValidationKey(id, request)));
    }

    @Operation(summary = "Update validation key")
    @PutMapping("/{id}/validation-keys/{keyId}")
    public ResponseEntity<DataResponse<MachineValidationKeyDto>> updateValidationKey(
            @PathVariable Long id,
            @PathVariable Long keyId,
            @Valid @RequestBody MachineValidationKeyRequest request
    ) {
        return ResponseEntity.ok(DataResponse.ok("Validation key updated",
                machineSubConfigService.updateValidationKey(id, keyId, request)));
    }

    @Operation(summary = "Toggle validation key active status")
    @PatchMapping("/{id}/validation-keys/{keyId}/toggle-active")
    public ResponseEntity<DataResponse<MachineValidationKeyDto>> toggleValidationKeyActive(
            @PathVariable Long id,
            @PathVariable Long keyId
    ) {
        return ResponseEntity.ok(DataResponse.ok("Validation key toggled",
                machineSubConfigService.toggleValidationKeyActive(id, keyId)));
    }

    @Operation(summary = "Delete validation key")
    @DeleteMapping("/{id}/validation-keys/{keyId}")
    public ResponseEntity<DataResponse<Void>> deleteValidationKey(
            @PathVariable Long id,
            @PathVariable Long keyId
    ) {
        machineSubConfigService.deleteValidationKey(id, keyId);
        return ResponseEntity.ok(DataResponse.ok("Validation key deleted", null));
    }

    // -------------------------------------------------------------------------
    // Tab 3: Routing Configs (step_configs)
    // -------------------------------------------------------------------------

    @Operation(summary = "Get routing configs for a machine")
    @GetMapping("/{id}/routing-configs")
    public ResponseEntity<DataResponse<MachineRoutingResponseDto>> getRoutingConfigs(@PathVariable Long id) {
        return ResponseEntity.ok(DataResponse.ok(machineSubConfigService.getRoutingConfigs(id)));
    }

    @Operation(summary = "Save step routing settings (mainKey & mode)")
    @PutMapping("/{id}/routing-configs/step-settings")
    public ResponseEntity<DataResponse<MachineRoutingResponseDto>> saveStepSettings(
            @PathVariable Long id,
            @Valid @RequestBody MachineStepSettingsRequest request
    ) {
        return ResponseEntity.ok(DataResponse.ok("Step settings saved",
                machineSubConfigService.saveStepSettings(id, request)));
    }

    @Operation(summary = "Create twin step routing config")
    @PostMapping("/{id}/routing-configs/twin-steps")
    public ResponseEntity<DataResponse<MachineRoutingResponseDto.TwinStepDto>> createTwinStep(
            @PathVariable Long id,
            @Valid @RequestBody MachineTwinStepRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(DataResponse.ok("Twin step created", machineSubConfigService.createTwinStep(id, request)));
    }

    @Operation(summary = "Update twin step routing config")
    @PutMapping("/{id}/routing-configs/twin-steps/{stepId}")
    public ResponseEntity<DataResponse<MachineRoutingResponseDto.TwinStepDto>> updateTwinStep(
            @PathVariable Long id,
            @PathVariable Long stepId,
            @Valid @RequestBody MachineTwinStepRequest request
    ) {
        return ResponseEntity.ok(DataResponse.ok("Twin step updated",
                machineSubConfigService.updateTwinStep(id, stepId, request)));
    }

    @Operation(summary = "Delete twin step routing config")
    @DeleteMapping("/{id}/routing-configs/twin-steps/{stepId}")
    public ResponseEntity<DataResponse<Void>> deleteTwinStep(
            @PathVariable Long id,
            @PathVariable Long stepId
    ) {
        machineSubConfigService.deleteTwinStep(id, stepId);
        return ResponseEntity.ok(DataResponse.ok("Twin step deleted", null));
    }

    // -------------------------------------------------------------------------
    // Tab 4: UPH Config (uph_configs)
    // -------------------------------------------------------------------------

    @Operation(summary = "Get UPH & Takt Time config for a machine")
    @GetMapping("/{id}/uph-config")
    public ResponseEntity<DataResponse<MachineUphConfigDto>> getUphConfig(@PathVariable Long id) {
        return ResponseEntity.ok(DataResponse.ok(machineSubConfigService.getUphConfig(id)));
    }

    @Operation(summary = "Upsert UPH & Takt Time config for a machine")
    @PutMapping("/{id}/uph-config")
    public ResponseEntity<DataResponse<MachineUphConfigDto>> saveUphConfig(
            @PathVariable Long id,
            @Valid @RequestBody MachineUphConfigRequest request
    ) {
        return ResponseEntity.ok(DataResponse.ok("UPH config saved",
                machineSubConfigService.saveUphConfig(id, request)));
    }

    // -------------------------------------------------------------------------
    // Tab 5: Screw Config (screw_configs)
    // -------------------------------------------------------------------------

    @Operation(summary = "List screw position configs for a machine")
    @GetMapping("/{id}/screw-configs")
    public ResponseEntity<DataResponse<List<MachineScrewConfigDto>>> getScrewConfigs(@PathVariable Long id) {
        return ResponseEntity.ok(DataResponse.ok(machineSubConfigService.getScrewConfigs(id)));
    }

    @Operation(summary = "Create screw position config")
    @PostMapping("/{id}/screw-configs")
    public ResponseEntity<DataResponse<MachineScrewConfigDto>> createScrewConfig(
            @PathVariable Long id,
            @Valid @RequestBody MachineScrewConfigRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(DataResponse.ok("Screw config created", machineSubConfigService.createScrewConfig(id, request)));
    }

    @Operation(summary = "Update screw position config")
    @PutMapping("/{id}/screw-configs/{screwId}")
    public ResponseEntity<DataResponse<MachineScrewConfigDto>> updateScrewConfig(
            @PathVariable Long id,
            @PathVariable Long screwId,
            @Valid @RequestBody MachineScrewConfigRequest request
    ) {
        return ResponseEntity.ok(DataResponse.ok("Screw config updated",
                machineSubConfigService.updateScrewConfig(id, screwId, request)));
    }

    @Operation(summary = "Toggle screw position active status")
    @PatchMapping("/{id}/screw-configs/{screwId}/toggle-active")
    public ResponseEntity<DataResponse<MachineScrewConfigDto>> toggleScrewConfigActive(
            @PathVariable Long id,
            @PathVariable Long screwId
    ) {
        return ResponseEntity.ok(DataResponse.ok("Screw config toggled",
                machineSubConfigService.toggleScrewConfigActive(id, screwId)));
    }

    @Operation(summary = "Delete screw position config")
    @DeleteMapping("/{id}/screw-configs/{screwId}")
    public ResponseEntity<DataResponse<Void>> deleteScrewConfig(
            @PathVariable Long id,
            @PathVariable Long screwId
    ) {
        machineSubConfigService.deleteScrewConfig(id, screwId);
        return ResponseEntity.ok(DataResponse.ok("Screw config deleted", null));
    }

    // -------------------------------------------------------------------------
    // Tab 6: Pressfit Config (press_fit_configs)
    // -------------------------------------------------------------------------

    @Operation(summary = "List pressfit position configs for a machine")
    @GetMapping("/{id}/pressfit-configs")
    public ResponseEntity<DataResponse<List<MachinePressfitConfigDto>>> getPressfitConfigs(@PathVariable Long id) {
        return ResponseEntity.ok(DataResponse.ok(machineSubConfigService.getPressfitConfigs(id)));
    }

    @Operation(summary = "Create pressfit position config")
    @PostMapping("/{id}/pressfit-configs")
    public ResponseEntity<DataResponse<MachinePressfitConfigDto>> createPressfitConfig(
            @PathVariable Long id,
            @Valid @RequestBody MachinePressfitConfigRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(DataResponse.ok("Pressfit config created", machineSubConfigService.createPressfitConfig(id, request)));
    }

    @Operation(summary = "Update pressfit position config")
    @PutMapping("/{id}/pressfit-configs/{pressfitId}")
    public ResponseEntity<DataResponse<MachinePressfitConfigDto>> updatePressfitConfig(
            @PathVariable Long id,
            @PathVariable Long pressfitId,
            @Valid @RequestBody MachinePressfitConfigRequest request
    ) {
        return ResponseEntity.ok(DataResponse.ok("Pressfit config updated",
                machineSubConfigService.updatePressfitConfig(id, pressfitId, request)));
    }

    @Operation(summary = "Toggle pressfit position active status")
    @PatchMapping("/{id}/pressfit-configs/{pressfitId}/toggle-active")
    public ResponseEntity<DataResponse<MachinePressfitConfigDto>> togglePressfitConfigActive(
            @PathVariable Long id,
            @PathVariable Long pressfitId
    ) {
        return ResponseEntity.ok(DataResponse.ok("Pressfit config toggled",
                machineSubConfigService.togglePressfitConfigActive(id, pressfitId)));
    }

    @Operation(summary = "Delete pressfit position config")
    @DeleteMapping("/{id}/pressfit-configs/{pressfitId}")
    public ResponseEntity<DataResponse<Void>> deletePressfitConfig(
            @PathVariable Long id,
            @PathVariable Long pressfitId
    ) {
        machineSubConfigService.deletePressfitConfig(id, pressfitId);
        return ResponseEntity.ok(DataResponse.ok("Pressfit config deleted", null));
    }

    // -------------------------------------------------------------------------
    // Tab 7: History & Restore (action_logs)
    // -------------------------------------------------------------------------

    @Operation(summary = "Get audit log history for a machine")
    @GetMapping("/{id}/history")
    public ResponseEntity<DataResponse<List<MachineAuditLogDto>>> getHistory(@PathVariable Long id) {
        return ResponseEntity.ok(DataResponse.ok(machineSubConfigService.getHistory(id)));
    }

    @Operation(summary = "Rollback a configuration change by audit log ID")
    @PostMapping("/{id}/history/{logId}/rollback")
    public ResponseEntity<DataResponse<List<MachineAuditLogDto>>> rollbackHistory(
            @PathVariable Long id,
            @PathVariable Long logId
    ) {
        return ResponseEntity.ok(DataResponse.ok("Rollback successful",
                machineSubConfigService.rollbackHistory(id, logId)));
    }
}
