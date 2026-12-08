package com.example.EnterpriseProject.service;

import com.example.EnterpriseProject.entity.*;
import com.example.EnterpriseProject.enums.BooleanFlag;
import com.example.EnterpriseProject.payload.dto.*;
import com.example.EnterpriseProject.payload.input.*;
import com.example.EnterpriseProject.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class MachineSubConfigServiceImpl implements MachineSubConfigService {

    private final MachineConfigRepository machineConfigRepository;
    private final ProductConfigRepository productConfigRepository;
    private final StepConfigRepository stepConfigRepository;
    private final UphConfigRepository uphConfigRepository;
    private final ScrewConfigRepository screwConfigRepository;
    private final PressFitConfigRepository pressFitConfigRepository;
    private final ActionLogRepository actionLogRepository;
    private final MachineAuditLogHelper auditLogHelper;

    // -------------------------------------------------------------------------
    // 1. Validation Keys (product_configs)
    // -------------------------------------------------------------------------

    @Override
    @Transactional(readOnly = true)
    public List<MachineValidationKeyDto> getValidationKeys(Long machineId) {
        MachineConfig machine = findMachineOrThrow(machineId);
        if (isBlank(machine.getProductName()) || isBlank(machine.getGroupName()) || machine.getStep() == null) {
            return List.of();
        }
        return productConfigRepository.findByMachineScope(
                        machine.getProductName(),
                        emptyToNull(machine.getProductType()),
                        machine.getStep(),
                        machine.getGroupName())
                .stream()
                .map(this::toValidationKeyDto)
                .toList();
    }

    @Override
    @Transactional
    public MachineValidationKeyDto createValidationKey(Long machineId, MachineValidationKeyRequest request) {
        MachineConfig machine = findMachineOrThrow(machineId);
        requireScope(machine, true);

        String normalizedKey = request.getKeyName().trim().toUpperCase();

        ProductConfig entity = ProductConfig.builder()
                .productName(machine.getProductName())
                .productType(emptyToNull(machine.getProductType()))
                .step(machine.getStep())
                .groupName(machine.getGroupName())
                .build();
        applyValidationKeyRequest(entity, request, normalizedKey);
        ProductConfig saved = productConfigRepository.save(entity);

        MachineValidationKeyDto dto = toValidationKeyDto(saved);
        auditLogHelper.recordAction(
                machine,
                "CREATE",
                "product_configs",
                saved.getId(),
                null,
                dto,
                "Added validation key " + normalizedKey + " (step " + machine.getStep() + ")"
        );
        return dto;
    }

    @Override
    @Transactional
    public MachineValidationKeyDto updateValidationKey(Long machineId, Long keyId, MachineValidationKeyRequest request) {
        MachineConfig machine = findMachineOrThrow(machineId);
        ProductConfig entity = productConfigRepository.findById(keyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Validation key not found: " + keyId));

        String normalizedKey = request.getKeyName().trim().toUpperCase();

        MachineValidationKeyDto before = toValidationKeyDto(entity);
        applyValidationKeyRequest(entity, request, normalizedKey);
        ProductConfig saved = productConfigRepository.save(entity);
        MachineValidationKeyDto after = toValidationKeyDto(saved);

        auditLogHelper.recordAction(
                machine,
                "UPDATE",
                "product_configs",
                saved.getId(),
                before,
                after,
                "Updated validation key " + normalizedKey
        );
        return after;
    }

    @Override
    @Transactional
    public MachineValidationKeyDto toggleValidationKeyActive(Long machineId, Long keyId) {
        MachineConfig machine = findMachineOrThrow(machineId);
        ProductConfig entity = productConfigRepository.findById(keyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Validation key not found: " + keyId));

        MachineValidationKeyDto before = toValidationKeyDto(entity);
        entity.setIsActive(toFlag(!fromFlag(entity.getIsActive())));
        ProductConfig saved = productConfigRepository.save(entity);
        MachineValidationKeyDto after = toValidationKeyDto(saved);

        auditLogHelper.recordAction(
                machine,
                "UPDATE",
                "product_configs",
                saved.getId(),
                before,
                after,
                "Toggled validation key " + saved.getKeyName() + " active=" + after.getIsActive()
        );
        return after;
    }

    @Override
    @Transactional
    public void deleteValidationKey(Long machineId, Long keyId) {
        MachineConfig machine = findMachineOrThrow(machineId);
        ProductConfig entity = productConfigRepository.findById(keyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Validation key not found: " + keyId));

        MachineValidationKeyDto before = toValidationKeyDto(entity);
        productConfigRepository.delete(entity);

        auditLogHelper.recordAction(
                machine,
                "DELETE",
                "product_configs",
                keyId,
                before,
                null,
                "Deleted validation key " + before.getKeyName()
        );
    }

    // -------------------------------------------------------------------------
    // 2. Routing Configs (step_configs)
    // -------------------------------------------------------------------------

    @Override
    @Transactional(readOnly = true)
    public MachineRoutingResponseDto getRoutingConfigs(Long machineId) {
        MachineConfig machine = findMachineOrThrow(machineId);
        if (isBlank(machine.getProductName()) || isBlank(machine.getLineName()) || machine.getStep() == null) {
            return MachineRoutingResponseDto.builder()
                    .stepRouting(new MachineRoutingResponseDto.StepRoutingDto("BARCODE_MAIN", 0))
                    .routingConfigs(List.of())
                    .build();
        }
        List<StepConfig> rows = stepConfigRepository.findByMachineScope(
                machine.getProductName(),
                emptyToNull(machine.getProductType()),
                machine.getLineName(),
                machine.getStep()
        );
        return buildRoutingResponse(rows);
    }

    @Override
    @Transactional
    public MachineRoutingResponseDto saveStepSettings(Long machineId, MachineStepSettingsRequest request) {
        MachineConfig machine = findMachineOrThrow(machineId);
        requireRoutingScope(machine);

        String normalizedMainKey = request.getMainKey().trim().toUpperCase();
        int mode = request.getMode() != null ? request.getMode() : 0;

        List<StepConfig> rows = stepConfigRepository.findByMachineScope(
                machine.getProductName(),
                emptyToNull(machine.getProductType()),
                machine.getLineName(),
                machine.getStep()
        );

        Map<String, Object> before = new LinkedHashMap<>();
        if (!rows.isEmpty()) {
            StepConfig first = rows.get(0);
            before.put("mainKey", first.getMainKey());
            before.put("mode", first.getUploadDataMode());
            for (StepConfig row : rows) {
                row.setMainKey(normalizedMainKey);
                row.setUploadDataMode(mode);
            }
            stepConfigRepository.saveAll(rows);
        } else {
            StepConfig baseRow = buildStepEntity(machine, 0, normalizedMainKey, mode, false, false, null);
            StepConfig saved = stepConfigRepository.save(baseRow);
            rows = List.of(saved);
            before = null;
        }

        Map<String, Object> after = Map.of("mainKey", normalizedMainKey, "mode", mode);
        auditLogHelper.recordAction(
                machine,
                before == null ? "CREATE" : "UPDATE",
                "step_configs",
                rows.get(0).getId(),
                before,
                after,
                "Saved step routing settings: mainKey=" + normalizedMainKey + ", mode=" + mode
        );

        return buildRoutingResponse(rows);
    }

    @Override
    @Transactional
    public MachineRoutingResponseDto.TwinStepDto createTwinStep(Long machineId, MachineTwinStepRequest request) {
        MachineConfig machine = findMachineOrThrow(machineId);
        requireRoutingScope(machine);

        List<StepConfig> rows = stepConfigRepository.findByMachineScope(
                machine.getProductName(),
                emptyToNull(machine.getProductType()),
                machine.getLineName(),
                machine.getStep()
        );

        boolean duplicate = rows.stream()
                .anyMatch(item -> request.getTwinStep().equals(item.getTwinStep()));
        if (duplicate) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Twin Step already exists: " + request.getTwinStep());
        }

        String defaultMainKey = rows.stream()
                .map(StepConfig::getMainKey)
                .filter(k -> k != null && !k.isBlank())
                .findFirst()
                .orElse("BARCODE_MAIN");
        int mode = request.getMode() != null
                ? request.getMode()
                : rows.stream().map(StepConfig::getUploadDataMode).filter(m -> m != null).findFirst().orElse(0);
        StepConfig template = rows.stream().findFirst().orElse(null);

        StepConfig entity = buildStepEntity(
                machine,
                request.getTwinStep(),
                defaultMainKey,
                mode,
                Boolean.TRUE.equals(request.getAllowCarrierSwap()),
                Boolean.TRUE.equals(request.getIsPicker()),
                request.getSfcTriggerStep()
        );
        if (template != null) {
            entity.setIsAutoLine(template.getIsAutoLine());
            entity.setIsSfcStation(template.getIsSfcStation());
            entity.setIsSfcPreCheck(template.getIsSfcPreCheck());
            entity.setSfcOnlyPass(template.getSfcOnlyPass());
            entity.setAllowFail(template.getAllowFail());
        }
        StepConfig saved = stepConfigRepository.save(entity);
        MachineRoutingResponseDto.TwinStepDto dto = toTwinStepDto(saved);

        auditLogHelper.recordAction(
                machine,
                "CREATE",
                "step_configs",
                saved.getId(),
                null,
                dto,
                "Added Twin Step #" + saved.getTwinStep() + " on " + machine.getLineName()
        );
        return dto;
    }

    @Override
    @Transactional
    public MachineRoutingResponseDto.TwinStepDto updateTwinStep(Long machineId, Long stepId, MachineTwinStepRequest request) {
        MachineConfig machine = findMachineOrThrow(machineId);
        StepConfig entity = stepConfigRepository.findById(stepId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Routing config not found: " + stepId));

        List<StepConfig> rows = stepConfigRepository.findByMachineScope(
                entity.getProductName(),
                entity.getProductType(),
                entity.getLineName(),
                entity.getStep()
        );
        boolean duplicate = rows.stream()
                .anyMatch(item -> !item.getId().equals(stepId) && request.getTwinStep().equals(item.getTwinStep()));
        if (duplicate) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Twin Step already exists: " + request.getTwinStep());
        }

        MachineRoutingResponseDto.TwinStepDto before = toTwinStepDto(entity);
        entity.setTwinStep(request.getTwinStep());
        if (request.getMode() != null) {
            entity.setUploadDataMode(request.getMode());
        }
        entity.setAllowCarrierSwap(toFlag(Boolean.TRUE.equals(request.getAllowCarrierSwap())));
        entity.setResolveCarrierFromSN(toFlag(Boolean.TRUE.equals(request.getIsPicker())));
        entity.setSfcTriggerStep(request.getSfcTriggerStep());
        StepConfig saved = stepConfigRepository.save(entity);
        MachineRoutingResponseDto.TwinStepDto after = toTwinStepDto(saved);

        auditLogHelper.recordAction(
                machine,
                "UPDATE",
                "step_configs",
                saved.getId(),
                before,
                after,
                "Updated Twin Step #" + saved.getTwinStep()
        );
        return after;
    }

    @Override
    @Transactional
    public void deleteTwinStep(Long machineId, Long stepId) {
        MachineConfig machine = findMachineOrThrow(machineId);
        StepConfig entity = stepConfigRepository.findById(stepId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Routing config not found: " + stepId));

        MachineRoutingResponseDto.TwinStepDto before = toTwinStepDto(entity);
        stepConfigRepository.delete(entity);

        auditLogHelper.recordAction(
                machine,
                "DELETE",
                "step_configs",
                stepId,
                before,
                null,
                "Deleted Twin Step #" + before.getTwinStep()
        );
    }

    // -------------------------------------------------------------------------
    // 3. UPH Config (uph_configs)
    // -------------------------------------------------------------------------

    @Override
    @Transactional(readOnly = true)
    public MachineUphConfigDto getUphConfig(Long machineId) {
        MachineConfig machine = findMachineOrThrow(machineId);
        if (isBlank(machine.getProductName()) || isBlank(machine.getLineName()) || machine.getStep() == null) {
            return defaultUphDto();
        }
        return uphConfigRepository.findByMachineScope(
                        machine.getProductName(),
                        emptyToNull(machine.getProductType()),
                        machine.getLineName(),
                        machine.getStep())
                .stream()
                .findFirst()
                .map(this::toUphDto)
                .orElseGet(this::defaultUphDto);
    }

    @Override
    @Transactional
    public MachineUphConfigDto saveUphConfig(Long machineId, MachineUphConfigRequest request) {
        MachineConfig machine = findMachineOrThrow(machineId);
        requireRoutingScope(machine);

        UphConfig entity = uphConfigRepository.findByMachineScope(
                        machine.getProductName(),
                        emptyToNull(machine.getProductType()),
                        machine.getLineName(),
                        machine.getStep())
                .stream()
                .findFirst()
                .orElse(null);

        boolean isNew = entity == null;
        MachineUphConfigDto before = isNew ? null : toUphDto(entity);

        if (isNew) {
            entity = UphConfig.builder()
                    .productName(machine.getProductName())
                    .productType(emptyToNull(machine.getProductType()))
                    .lineName(machine.getLineName())
                    .step(machine.getStep())
                    .groupName(emptyToNull(machine.getGroupName()))
                    .createDate(Instant.now())
                    .build();
        } else if (entity.getGroupName() == null) {
            entity.setGroupName(emptyToNull(machine.getGroupName()));
        }

        entity.setTargetUph(request.getTargetUph());
        entity.setTargetCycleTime(request.getTargetCycleTime());
        entity.setWarningThreshold(request.getWarningTolerance());
        entity.setIsActive(request.getEnableUphMonitoring() == null || Boolean.TRUE.equals(request.getEnableUphMonitoring()));
        entity.setUpdateDate(Instant.now());

        UphConfig saved = uphConfigRepository.save(entity);
        MachineUphConfigDto after = toUphDto(saved);

        auditLogHelper.recordAction(
                machine,
                isNew ? "CREATE" : "UPDATE",
                "uph_configs",
                saved.getId(),
                before,
                after,
                "Saved UPH config: targetUph=" + saved.getTargetUph() + ", cycle=" + saved.getTargetCycleTime() + "s"
        );
        return after;
    }

    // -------------------------------------------------------------------------
    // 4. Screw Config (screw_configs)
    // -------------------------------------------------------------------------

    @Override
    @Transactional(readOnly = true)
    public List<MachineScrewConfigDto> getScrewConfigs(Long machineId) {
        MachineConfig machine = findMachineOrThrow(machineId);
        if (machine.getStep() == null) {
            return List.of();
        }
        return screwConfigRepository.findByMachineScope(
                        emptyToNull(machine.getProductName()),
                        emptyToNull(machine.getProductType()),
                        emptyToNull(machine.getLineName()),
                        machine.getStep(),
                        machine.getMachineName())
                .stream()
                .map(this::toScrewDto)
                .toList();
    }

    @Override
    @Transactional
    public MachineScrewConfigDto createScrewConfig(Long machineId, MachineScrewConfigRequest request) {
        MachineConfig machine = findMachineOrThrow(machineId);
        if (machine.getStep() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Machine step is required before adding screw configs.");
        }

        String pos = request.getPosition().trim().toUpperCase();
        List<ScrewConfig> existing = screwConfigRepository.findByMachineScope(
                emptyToNull(machine.getProductName()),
                emptyToNull(machine.getProductType()),
                emptyToNull(machine.getLineName()),
                machine.getStep(),
                machine.getMachineName()
        );
        boolean duplicate = existing.stream().anyMatch(item -> pos.equalsIgnoreCase(item.getPosition()));
        if (duplicate) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Screw position already exists: " + pos);
        }

        ScrewConfig entity = ScrewConfig.builder()
                .productName(emptyToNull(machine.getProductName()))
                .productType(emptyToNull(machine.getProductType()))
                .lineName(emptyToNull(machine.getLineName()))
                .machineName(machine.getMachineName())
                .step(machine.getStep())
                .build();
        applyScrewRequest(entity, request, pos);
        ScrewConfig saved = screwConfigRepository.save(entity);
        MachineScrewConfigDto dto = toScrewDto(saved);

        auditLogHelper.recordAction(
                machine,
                "CREATE",
                "screw_configs",
                saved.getId(),
                null,
                dto,
                "Added screw position " + pos
        );
        return dto;
    }

    @Override
    @Transactional
    public MachineScrewConfigDto updateScrewConfig(Long machineId, Long screwId, MachineScrewConfigRequest request) {
        MachineConfig machine = findMachineOrThrow(machineId);
        ScrewConfig entity = screwConfigRepository.findById(screwId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Screw config not found: " + screwId));

        String pos = request.getPosition().trim().toUpperCase();
        List<ScrewConfig> existing = screwConfigRepository.findByMachineScope(
                emptyToNull(entity.getProductName()),
                emptyToNull(entity.getProductType()),
                emptyToNull(entity.getLineName()),
                entity.getStep(),
                machine.getMachineName()
        );
        boolean duplicate = existing.stream()
                .anyMatch(item -> !item.getId().equals(screwId) && pos.equalsIgnoreCase(item.getPosition()));
        if (duplicate) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Screw position already exists: " + pos);
        }

        MachineScrewConfigDto before = toScrewDto(entity);
        applyScrewRequest(entity, request, pos);
        ScrewConfig saved = screwConfigRepository.save(entity);
        MachineScrewConfigDto after = toScrewDto(saved);

        auditLogHelper.recordAction(
                machine,
                "UPDATE",
                "screw_configs",
                saved.getId(),
                before,
                after,
                "Updated screw position " + pos
        );
        return after;
    }

    @Override
    @Transactional
    public MachineScrewConfigDto toggleScrewConfigActive(Long machineId, Long screwId) {
        MachineConfig machine = findMachineOrThrow(machineId);
        ScrewConfig entity = screwConfigRepository.findById(screwId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Screw config not found: " + screwId));

        MachineScrewConfigDto before = toScrewDto(entity);
        entity.setIsActive(toFlag(!fromFlag(entity.getIsActive())));
        entity.setUpdatedTime(Instant.now());
        entity.setUpdatedBy(auditLogHelper.currentOperatorLabel());
        ScrewConfig saved = screwConfigRepository.save(entity);
        MachineScrewConfigDto after = toScrewDto(saved);

        auditLogHelper.recordAction(
                machine,
                "UPDATE",
                "screw_configs",
                saved.getId(),
                before,
                after,
                "Toggled screw position " + saved.getPosition() + " active=" + after.getIsActive()
        );
        return after;
    }

    @Override
    @Transactional
    public void deleteScrewConfig(Long machineId, Long screwId) {
        MachineConfig machine = findMachineOrThrow(machineId);
        ScrewConfig entity = screwConfigRepository.findById(screwId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Screw config not found: " + screwId));

        MachineScrewConfigDto before = toScrewDto(entity);
        screwConfigRepository.delete(entity);

        auditLogHelper.recordAction(
                machine,
                "DELETE",
                "screw_configs",
                screwId,
                before,
                null,
                "Deleted screw position " + before.getPosition()
        );
    }

    // -------------------------------------------------------------------------
    // 5. Pressfit Config (press_fit_configs)
    // -------------------------------------------------------------------------

    @Override
    @Transactional(readOnly = true)
    public List<MachinePressfitConfigDto> getPressfitConfigs(Long machineId) {
        MachineConfig machine = findMachineOrThrow(machineId);
        if (machine.getStep() == null) {
            return List.of();
        }
        return pressFitConfigRepository.findByMachineScope(
                        emptyToNull(machine.getProductName()),
                        emptyToNull(machine.getProductType()),
                        emptyToNull(machine.getLineName()),
                        machine.getStep(),
                        machine.getMachineName())
                .stream()
                .map(this::toPressfitDto)
                .toList();
    }

    @Override
    @Transactional
    public MachinePressfitConfigDto createPressfitConfig(Long machineId, MachinePressfitConfigRequest request) {
        MachineConfig machine = findMachineOrThrow(machineId);
        if (machine.getStep() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Machine step is required before adding pressfit configs.");
        }

        String pos = request.getPosition().trim().toUpperCase();
        List<PressFitConfig> existing = pressFitConfigRepository.findByMachineScope(
                emptyToNull(machine.getProductName()),
                emptyToNull(machine.getProductType()),
                emptyToNull(machine.getLineName()),
                machine.getStep(),
                machine.getMachineName()
        );
        boolean duplicate = existing.stream().anyMatch(item -> pos.equalsIgnoreCase(item.getPosition()));
        if (duplicate) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Pressfit position already exists: " + pos);
        }

        PressFitConfig entity = PressFitConfig.builder()
                .productName(emptyToNull(machine.getProductName()))
                .productType(emptyToNull(machine.getProductType()))
                .lineName(emptyToNull(machine.getLineName()))
                .machineName(machine.getMachineName())
                .step(machine.getStep())
                .build();
        applyPressfitRequest(entity, request, pos);
        PressFitConfig saved = pressFitConfigRepository.save(entity);
        MachinePressfitConfigDto dto = toPressfitDto(saved);

        auditLogHelper.recordAction(
                machine,
                "CREATE",
                "press_fit_configs",
                saved.getId(),
                null,
                dto,
                "Added pressfit position " + pos
        );
        return dto;
    }

    @Override
    @Transactional
    public MachinePressfitConfigDto updatePressfitConfig(Long machineId, Long pressfitId, MachinePressfitConfigRequest request) {
        MachineConfig machine = findMachineOrThrow(machineId);
        PressFitConfig entity = pressFitConfigRepository.findById(pressfitId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pressfit config not found: " + pressfitId));

        String pos = request.getPosition().trim().toUpperCase();
        List<PressFitConfig> existing = pressFitConfigRepository.findByMachineScope(
                emptyToNull(entity.getProductName()),
                emptyToNull(entity.getProductType()),
                emptyToNull(entity.getLineName()),
                entity.getStep(),
                machine.getMachineName()
        );
        boolean duplicate = existing.stream()
                .anyMatch(item -> !item.getId().equals(pressfitId) && pos.equalsIgnoreCase(item.getPosition()));
        if (duplicate) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Pressfit position already exists: " + pos);
        }

        MachinePressfitConfigDto before = toPressfitDto(entity);
        applyPressfitRequest(entity, request, pos);
        PressFitConfig saved = pressFitConfigRepository.save(entity);
        MachinePressfitConfigDto after = toPressfitDto(saved);

        auditLogHelper.recordAction(
                machine,
                "UPDATE",
                "press_fit_configs",
                saved.getId(),
                before,
                after,
                "Updated pressfit position " + pos
        );
        return after;
    }

    @Override
    @Transactional
    public MachinePressfitConfigDto togglePressfitConfigActive(Long machineId, Long pressfitId) {
        MachineConfig machine = findMachineOrThrow(machineId);
        PressFitConfig entity = pressFitConfigRepository.findById(pressfitId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pressfit config not found: " + pressfitId));

        MachinePressfitConfigDto before = toPressfitDto(entity);
        entity.setIsActive(toFlag(!fromFlag(entity.getIsActive())));
        entity.setUpdatedTime(Instant.now());
        entity.setUpdatedBy(auditLogHelper.currentOperatorLabel());
        PressFitConfig saved = pressFitConfigRepository.save(entity);
        MachinePressfitConfigDto after = toPressfitDto(saved);

        auditLogHelper.recordAction(
                machine,
                "UPDATE",
                "press_fit_configs",
                saved.getId(),
                before,
                after,
                "Toggled pressfit position " + saved.getPosition() + " active=" + after.getIsActive()
        );
        return after;
    }

    @Override
    @Transactional
    public void deletePressfitConfig(Long machineId, Long pressfitId) {
        MachineConfig machine = findMachineOrThrow(machineId);
        PressFitConfig entity = pressFitConfigRepository.findById(pressfitId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pressfit config not found: " + pressfitId));

        MachinePressfitConfigDto before = toPressfitDto(entity);
        pressFitConfigRepository.delete(entity);

        auditLogHelper.recordAction(
                machine,
                "DELETE",
                "press_fit_configs",
                pressfitId,
                before,
                null,
                "Deleted pressfit position " + before.getPosition()
        );
    }

    // -------------------------------------------------------------------------
    // 6. History & Restore (action_logs)
    // -------------------------------------------------------------------------

    @Override
    @Transactional(readOnly = true)
    public List<MachineAuditLogDto> getHistory(Long machineId) {
        MachineConfig machine = findMachineOrThrow(machineId);
        return actionLogRepository.findByMachineScope(
                        machine.getMachineName(),
                        machine.getProductName(),
                        emptyToNull(machine.getLineName()),
                        machine.getStep())
                .stream()
                .map(auditLogHelper::toDto)
                .toList();
    }

    @Override
    @Transactional
    public List<MachineAuditLogDto> rollbackHistory(Long machineId, Long logId) {
        MachineConfig machine = findMachineOrThrow(machineId);
        ActionLog targetLog = actionLogRepository.findById(logId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Audit log not found: " + logId));

        String table = targetLog.getTableName() != null ? targetLog.getTableName() : "";
        Long targetRecordId = parseLong(targetLog.getRecordId());
        Map<String, Object> beforeMap = auditLogHelper.parseJsonAsMap(targetLog.getOldValues());
        Object currentSnapshot = null;
        Object restoredSnapshot = null;

        if ("machine_configs".equalsIgnoreCase(table)) {
            if (beforeMap.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No previous machine snapshot available to restore.");
            }
            currentSnapshot = auditLogHelper.snapshotMachine(machine);
            restoreMachineFields(machine, beforeMap);
            machineConfigRepository.save(machine);
            restoredSnapshot = auditLogHelper.snapshotMachine(machine);
        } else if ("product_configs".equalsIgnoreCase(table)) {
            if ("CREATE".equalsIgnoreCase(targetLog.getActionType()) && targetRecordId != null) {
                currentSnapshot = productConfigRepository.findById(targetRecordId).map(this::toValidationKeyDto).orElse(null);
                productConfigRepository.deleteById(targetRecordId);
            } else if (!beforeMap.isEmpty()) {
                ProductConfig entity = targetRecordId != null
                        ? productConfigRepository.findById(targetRecordId).orElse(new ProductConfig())
                        : new ProductConfig();
                if (entity.getId() != null) {
                    currentSnapshot = toValidationKeyDto(entity);
                } else {
                    entity.setProductName(machine.getProductName());
                    entity.setProductType(emptyToNull(machine.getProductType()));
                    entity.setStep(machine.getStep());
                    entity.setGroupName(machine.getGroupName());
                }
                entity.setKeyName(asString(beforeMap.get("keyName"), entity.getKeyName()));
                entity.setDisplayName(asString(beforeMap.get("displayName"), entity.getDisplayName()));
                entity.setValueType(asString(beforeMap.get("valueType"), "string"));
                entity.setIsRequire(toFlag(asBoolean(beforeMap.get("isRequired"), true)));
                entity.setIsByPass(toFlag(asBoolean(beforeMap.get("isBypass"), false)));
                entity.setIsVerify(toFlag(asBoolean(beforeMap.get("isVerify"), true)));
                entity.setIsSfc(toFlag(asBoolean(beforeMap.get("isSfcKeyPart"), false)));
                entity.setIsActive(toFlag(asBoolean(beforeMap.get("isActive"), true)));
                restoredSnapshot = toValidationKeyDto(productConfigRepository.save(entity));
            }
        } else if ("step_configs".equalsIgnoreCase(table)) {
            if ("CREATE".equalsIgnoreCase(targetLog.getActionType()) && targetRecordId != null && beforeMap.isEmpty()) {
                currentSnapshot = stepConfigRepository.findById(targetRecordId).map(this::toTwinStepDto).orElse(null);
                stepConfigRepository.deleteById(targetRecordId);
            } else if (!beforeMap.isEmpty()) {
                if (beforeMap.containsKey("mainKey")) {
                    List<StepConfig> rows = stepConfigRepository.findByMachineScope(
                            machine.getProductName(),
                            emptyToNull(machine.getProductType()),
                            machine.getLineName(),
                            machine.getStep()
                    );
                    if (!rows.isEmpty()) {
                        currentSnapshot = Map.of("mainKey", rows.get(0).getMainKey(), "mode", rows.get(0).getUploadDataMode());
                        String oldMainKey = asString(beforeMap.get("mainKey"), rows.get(0).getMainKey());
                        Integer oldMode = asInt(beforeMap.get("mode"), rows.get(0).getUploadDataMode());
                        rows.forEach(r -> {
                            r.setMainKey(oldMainKey);
                            r.setUploadDataMode(oldMode);
                        });
                        stepConfigRepository.saveAll(rows);
                        restoredSnapshot = Map.of("mainKey", oldMainKey, "mode", oldMode);
                    }
                } else {
                    StepConfig entity = targetRecordId != null
                            ? stepConfigRepository.findById(targetRecordId).orElse(buildStepEntity(machine, 0, "BARCODE_MAIN", 0, false, false, null))
                            : buildStepEntity(machine, 0, "BARCODE_MAIN", 0, false, false, null);
                    if (entity.getId() != null) {
                        currentSnapshot = toTwinStepDto(entity);
                    }
                    entity.setTwinStep(asInt(beforeMap.get("twinStep"), entity.getTwinStep()));
                    entity.setUploadDataMode(asInt(beforeMap.get("mode"), 0));
                    entity.setAllowCarrierSwap(toFlag(asBoolean(beforeMap.get("allowCarrierSwap"), false)));
                    entity.setResolveCarrierFromSN(toFlag(asBoolean(beforeMap.get("isPicker"), false)));
                    entity.setSfcTriggerStep(asInt(beforeMap.get("sfcTriggerStep"), null));
                    restoredSnapshot = toTwinStepDto(stepConfigRepository.save(entity));
                }
            }
        } else if ("uph_configs".equalsIgnoreCase(table)) {
            if ("CREATE".equalsIgnoreCase(targetLog.getActionType()) && targetRecordId != null && beforeMap.isEmpty()) {
                currentSnapshot = uphConfigRepository.findById(targetRecordId).map(this::toUphDto).orElse(null);
                uphConfigRepository.deleteById(targetRecordId);
            } else if (!beforeMap.isEmpty()) {
                UphConfig entity = uphConfigRepository.findByMachineScope(
                                machine.getProductName(),
                                emptyToNull(machine.getProductType()),
                                machine.getLineName(),
                                machine.getStep())
                        .stream()
                        .findFirst()
                        .orElseGet(() -> UphConfig.builder()
                                .productName(machine.getProductName())
                                .productType(emptyToNull(machine.getProductType()))
                                .lineName(machine.getLineName())
                                .step(machine.getStep())
                                .groupName(emptyToNull(machine.getGroupName()))
                                .createDate(Instant.now())
                                .build());
                if (entity.getId() != null) currentSnapshot = toUphDto(entity);
                entity.setTargetUph(asInt(beforeMap.get("targetUph"), 120));
                entity.setTargetCycleTime(asDecimal(beforeMap.get("targetCycleTime"), new BigDecimal("30.00")));
                entity.setWarningThreshold(asDecimal(beforeMap.get("warningTolerance"), new BigDecimal("5.00")));
                entity.setIsActive(asBoolean(beforeMap.get("enableUphMonitoring"), true));
                entity.setUpdateDate(Instant.now());
                restoredSnapshot = toUphDto(uphConfigRepository.save(entity));
            }
        } else if ("screw_configs".equalsIgnoreCase(table)) {
            if ("CREATE".equalsIgnoreCase(targetLog.getActionType()) && targetRecordId != null && beforeMap.isEmpty()) {
                currentSnapshot = screwConfigRepository.findById(targetRecordId).map(this::toScrewDto).orElse(null);
                screwConfigRepository.deleteById(targetRecordId);
            } else if (!beforeMap.isEmpty()) {
                ScrewConfig entity = targetRecordId != null
                        ? screwConfigRepository.findById(targetRecordId).orElse(new ScrewConfig())
                        : new ScrewConfig();
                if (entity.getId() != null) {
                    currentSnapshot = toScrewDto(entity);
                } else {
                    entity.setProductName(emptyToNull(machine.getProductName()));
                    entity.setProductType(emptyToNull(machine.getProductType()));
                    entity.setLineName(emptyToNull(machine.getLineName()));
                    entity.setMachineName(machine.getMachineName());
                    entity.setStep(machine.getStep());
                }
                restoreScrewFields(entity, beforeMap);
                restoredSnapshot = toScrewDto(screwConfigRepository.save(entity));
            }
        } else if ("press_fit_configs".equalsIgnoreCase(table)) {
            if ("CREATE".equalsIgnoreCase(targetLog.getActionType()) && targetRecordId != null && beforeMap.isEmpty()) {
                currentSnapshot = pressFitConfigRepository.findById(targetRecordId).map(this::toPressfitDto).orElse(null);
                pressFitConfigRepository.deleteById(targetRecordId);
            } else if (!beforeMap.isEmpty()) {
                PressFitConfig entity = targetRecordId != null
                        ? pressFitConfigRepository.findById(targetRecordId).orElse(new PressFitConfig())
                        : new PressFitConfig();
                if (entity.getId() != null) {
                    currentSnapshot = toPressfitDto(entity);
                } else {
                    entity.setProductName(emptyToNull(machine.getProductName()));
                    entity.setProductType(emptyToNull(machine.getProductType()));
                    entity.setLineName(emptyToNull(machine.getLineName()));
                    entity.setMachineName(machine.getMachineName());
                    entity.setStep(machine.getStep());
                }
                restorePressfitFields(entity, beforeMap);
                restoredSnapshot = toPressfitDto(pressFitConfigRepository.save(entity));
            }
        } else {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Rollback is not supported for table: " + table);
        }

        auditLogHelper.recordAction(
                machine,
                "ROLLBACK",
                table,
                targetRecordId,
                currentSnapshot,
                restoredSnapshot,
                "Rolled back " + table + " to version before log #" + targetLog.getId()
        );

        return getHistory(machineId);
    }

    // -------------------------------------------------------------------------
    // Helpers & Mappers
    // -------------------------------------------------------------------------

    private MachineConfig findMachineOrThrow(Long machineId) {
        return machineConfigRepository.findById(machineId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Machine config not found: " + machineId));
    }

    private void requireScope(MachineConfig machine, boolean requireGroup) {
        if (isBlank(machine.getProductName()) || machine.getStep() == null || (requireGroup && isBlank(machine.getGroupName()))) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Product Name, Group Name, and numeric Step are required on this machine before configuring validation keys."
            );
        }
    }

    private void requireRoutingScope(MachineConfig machine) {
        if (isBlank(machine.getProductName()) || isBlank(machine.getLineName()) || machine.getStep() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Product Name, Line Name, and numeric Step are required on this machine before saving this configuration."
            );
        }
    }

    private void applyValidationKeyRequest(ProductConfig entity, MachineValidationKeyRequest request, String normalizedKey) {
        entity.setKeyName(normalizedKey);
        entity.setDisplayName(!isBlank(request.getDisplayName()) ? request.getDisplayName().trim() : normalizedKey);
        entity.setValueType(!isBlank(request.getValueType()) ? request.getValueType().trim().toLowerCase() : "string");
        entity.setIsRequire(toFlag(Boolean.TRUE.equals(request.getIsRequired())));
        entity.setIsByPass(toFlag(Boolean.TRUE.equals(request.getIsBypass())));
        entity.setIsVerify(toFlag(Boolean.TRUE.equals(request.getIsVerify())));
        entity.setIsSfc(toFlag(Boolean.TRUE.equals(request.getIsSfcKeyPart())));
        entity.setIsActive(toFlag(request.getIsActive() == null || Boolean.TRUE.equals(request.getIsActive())));
    }

    private MachineValidationKeyDto toValidationKeyDto(ProductConfig entity) {
        return MachineValidationKeyDto.builder()
                .id(entity.getId())
                .step(entity.getStep() != null ? String.valueOf(entity.getStep()) : "")
                .keyName(entity.getKeyName())
                .displayName(entity.getDisplayName())
                .valueType(entity.getValueType() != null ? entity.getValueType() : "string")
                .isRequired(fromFlag(entity.getIsRequire()))
                .isBypass(fromFlag(entity.getIsByPass()))
                .isVerify(fromFlag(entity.getIsVerify()))
                .isSfcKeyPart(fromFlag(entity.getIsSfc()))
                .isActive(fromFlag(entity.getIsActive()))
                .build();
    }

    private StepConfig buildStepEntity(
            MachineConfig machine,
            int twinStep,
            String mainKey,
            int uploadDataMode,
            boolean allowCarrierSwap,
            boolean isPicker,
            Integer sfcTriggerStep
    ) {
        return StepConfig.builder()
                .productName(machine.getProductName())
                .productType(emptyToNull(machine.getProductType()))
                .lineName(machine.getLineName())
                .step(machine.getStep())
                .twinStep(twinStep)
                .mainKey(mainKey)
                .uploadDataMode(uploadDataMode)
                .allowCarrierSwap(toFlag(allowCarrierSwap))
                .resolveCarrierFromSN(toFlag(isPicker))
                .sfcTriggerStep(sfcTriggerStep)
                .build();
    }

    private MachineRoutingResponseDto buildRoutingResponse(List<StepConfig> rows) {
        String mainKey = rows.stream()
                .map(StepConfig::getMainKey)
                .filter(k -> k != null && !k.isBlank())
                .findFirst()
                .orElse("BARCODE_MAIN");
        int mode = rows.stream()
                .map(StepConfig::getUploadDataMode)
                .filter(m -> m != null)
                .findFirst()
                .orElse(0);
        List<MachineRoutingResponseDto.TwinStepDto> twinSteps = rows.stream()
                .filter(row -> row.getTwinStep() != null)
                .sorted(Comparator.comparing(StepConfig::getTwinStep).thenComparing(StepConfig::getId))
                .map(this::toTwinStepDto)
                .toList();

        return MachineRoutingResponseDto.builder()
                .stepRouting(new MachineRoutingResponseDto.StepRoutingDto(mainKey, mode))
                .routingConfigs(twinSteps)
                .build();
    }

    private MachineRoutingResponseDto.TwinStepDto toTwinStepDto(StepConfig entity) {
        String pName = entity.getProductName() != null ? entity.getProductName() : "";
        String productDisplay = !isBlank(entity.getProductType())
                ? pName + "(" + entity.getProductType().trim() + ")"
                : pName;
        return MachineRoutingResponseDto.TwinStepDto.builder()
                .id(entity.getId())
                .product(productDisplay)
                .line(entity.getLineName())
                .step(entity.getStep() != null ? String.valueOf(entity.getStep()) : "")
                .twinStep(entity.getTwinStep())
                .mode(entity.getUploadDataMode() != null ? entity.getUploadDataMode() : 0)
                .allowCarrierSwap(fromFlag(entity.getAllowCarrierSwap()))
                .isPicker(fromFlag(entity.getResolveCarrierFromSN()))
                .sfcTriggerStep(entity.getSfcTriggerStep())
                .build();
    }

    private MachineUphConfigDto toUphDto(UphConfig entity) {
        return MachineUphConfigDto.builder()
                .id(entity.getId())
                .targetUph(entity.getTargetUph() != null ? entity.getTargetUph() : 120)
                .targetCycleTime(entity.getTargetCycleTime() != null ? entity.getTargetCycleTime() : new BigDecimal("30.00"))
                .warningTolerance(entity.getWarningThreshold() != null ? entity.getWarningThreshold() : new BigDecimal("5.00"))
                .enableUphMonitoring(entity.getIsActive() == null || Boolean.TRUE.equals(entity.getIsActive()))
                .updateDate(entity.getUpdateDate())
                .build();
    }

    private MachineUphConfigDto defaultUphDto() {
        return MachineUphConfigDto.builder()
                .id(null)
                .targetUph(120)
                .targetCycleTime(new BigDecimal("30.00"))
                .warningTolerance(new BigDecimal("5.00"))
                .enableUphMonitoring(true)
                .updateDate(null)
                .build();
    }

    private void applyScrewRequest(ScrewConfig entity, MachineScrewConfigRequest request, String position) {
        entity.setPosition(position);
        entity.setIsRequire(toFlag(request.getIsRequired() == null || Boolean.TRUE.equals(request.getIsRequired())));
        entity.setIsActive(toFlag(request.getIsActive() == null || Boolean.TRUE.equals(request.getIsActive())));

        SpecMetricDto torque = request.getTorque();
        entity.setStandardTorque(safeDecimal(torque != null ? torque.getStandard() : null));
        entity.setLimitTorque(safeDecimal(torque != null ? torque.getLimit() : null));
        entity.setUnitTorque(torque != null && !isBlank(torque.getUnit()) ? torque.getUnit() : "kgf.cm");

        SpecMetricDto angle = request.getAngle();
        entity.setStandardAngle(safeDecimal(angle != null ? angle.getStandard() : null));
        entity.setLimitAngle(safeDecimal(angle != null ? angle.getLimit() : null));
        entity.setUnitAngle(angle != null && !isBlank(angle.getUnit()) ? angle.getUnit() : "deg");

        SpecMetricDto volume = request.getVolume();
        entity.setStandardVolume(safeDecimal(volume != null ? volume.getStandard() : null));
        entity.setLimitVolume(safeDecimal(volume != null ? volume.getLimit() : null));
        entity.setUnitVolume(volume != null && !isBlank(volume.getUnit()) ? volume.getUnit() : "mm³");

        SpecMetricDto height = request.getHeight();
        entity.setStandardHeight(safeDecimal(height != null ? height.getStandard() : null));
        entity.setLimitHeight(safeDecimal(height != null ? height.getLimit() : null));
        entity.setUnitHeight(height != null && !isBlank(height.getUnit()) ? height.getUnit() : "mm");

        entity.setUpdatedTime(Instant.now());
        entity.setUpdatedBy(auditLogHelper.currentOperatorLabel());
    }

    private MachineScrewConfigDto toScrewDto(ScrewConfig entity) {
        return MachineScrewConfigDto.builder()
                .id(entity.getId())
                .position(entity.getPosition())
                .isRequired(fromFlag(entity.getIsRequire()))
                .isActive(fromFlag(entity.getIsActive()))
                .torque(new SpecMetricDto(safeDecimal(entity.getStandardTorque()), safeDecimal(entity.getLimitTorque()),
                        !isBlank(entity.getUnitTorque()) ? entity.getUnitTorque() : "kgf.cm"))
                .angle(new SpecMetricDto(safeDecimal(entity.getStandardAngle()), safeDecimal(entity.getLimitAngle()),
                        !isBlank(entity.getUnitAngle()) ? entity.getUnitAngle() : "deg"))
                .volume(new SpecMetricDto(safeDecimal(entity.getStandardVolume()), safeDecimal(entity.getLimitVolume()),
                        !isBlank(entity.getUnitVolume()) ? entity.getUnitVolume() : "mm³"))
                .height(new SpecMetricDto(safeDecimal(entity.getStandardHeight()), safeDecimal(entity.getLimitHeight()),
                        !isBlank(entity.getUnitHeight()) ? entity.getUnitHeight() : "mm"))
                .build();
    }

    private void applyPressfitRequest(PressFitConfig entity, MachinePressfitConfigRequest request, String position) {
        entity.setPosition(position);
        entity.setIsRequire(toFlag(request.getIsRequired() == null || Boolean.TRUE.equals(request.getIsRequired())));
        entity.setIsActive(toFlag(request.getIsActive() == null || Boolean.TRUE.equals(request.getIsActive())));

        SpecMetricDto force = request.getForce();
        entity.setStandardForce(safeDecimal(force != null ? force.getStandard() : null));
        entity.setLimitForce(safeDecimal(force != null ? force.getLimit() : null));
        entity.setUnitForce(force != null && !isBlank(force.getUnit()) ? force.getUnit() : "N");

        SpecMetricDto time = request.getTime();
        entity.setStandardTime(safeDecimal(time != null ? time.getStandard() : null));
        entity.setLimitTime(safeDecimal(time != null ? time.getLimit() : null));
        entity.setUnitTime(time != null && !isBlank(time.getUnit()) ? time.getUnit() : "s");

        SpecMetricDto distance = request.getDistance();
        entity.setStandardDistance(safeDecimal(distance != null ? distance.getStandard() : null));
        entity.setLimitDistance(safeDecimal(distance != null ? distance.getLimit() : null));
        entity.setUnitDistance(distance != null && !isBlank(distance.getUnit()) ? distance.getUnit() : "mm");

        entity.setUpdatedTime(Instant.now());
        entity.setUpdatedBy(auditLogHelper.currentOperatorLabel());
    }

    private MachinePressfitConfigDto toPressfitDto(PressFitConfig entity) {
        return MachinePressfitConfigDto.builder()
                .id(entity.getId())
                .position(entity.getPosition())
                .isRequired(fromFlag(entity.getIsRequire()))
                .isActive(fromFlag(entity.getIsActive()))
                .force(new SpecMetricDto(safeDecimal(entity.getStandardForce()), safeDecimal(entity.getLimitForce()),
                        !isBlank(entity.getUnitForce()) ? entity.getUnitForce() : "N"))
                .time(new SpecMetricDto(safeDecimal(entity.getStandardTime()), safeDecimal(entity.getLimitTime()),
                        !isBlank(entity.getUnitTime()) ? entity.getUnitTime() : "s"))
                .distance(new SpecMetricDto(safeDecimal(entity.getStandardDistance()), safeDecimal(entity.getLimitDistance()),
                        !isBlank(entity.getUnitDistance()) ? entity.getUnitDistance() : "mm"))
                .build();
    }

    private void restoreMachineFields(MachineConfig machine, Map<String, Object> before) {
        if (before.containsKey("customer")) machine.setCustomer(asNullableString(before.get("customer")));
        if (before.containsKey("factory")) machine.setFactory(asNullableString(before.get("factory")));
        if (before.containsKey("floor")) machine.setFloor(asNullableString(before.get("floor")));
        if (before.containsKey("productName")) machine.setProductName(asNullableString(before.get("productName")));
        if (before.containsKey("productType")) machine.setProductType(asNullableString(before.get("productType")));
        if (before.containsKey("lineName")) machine.setLineName(asNullableString(before.get("lineName")));
        if (before.containsKey("groupName")) machine.setGroupName(asNullableString(before.get("groupName")));
        if (before.containsKey("step")) machine.setStep(asInt(before.get("step"), machine.getStep()));
        if (before.containsKey("machineName")) machine.setMachineName(asString(before.get("machineName"), machine.getMachineName()));
        if (before.containsKey("stationIp")) machine.setStationIp(asString(before.get("stationIp"), machine.getStationIp()));
        if (before.containsKey("hostName")) machine.setHostName(asString(before.get("hostName"), machine.getHostName()));
        if (before.containsKey("description")) machine.setDescription(asNullableString(before.get("description")));
        if (before.containsKey("isActive")) machine.setActive(asBoolean(before.get("isActive"), machine.isActive()));
    }

    @SuppressWarnings("unchecked")
    private void restoreScrewFields(ScrewConfig entity, Map<String, Object> before) {
        entity.setPosition(asString(before.get("position"), entity.getPosition()));
        entity.setIsRequire(toFlag(asBoolean(before.get("isRequired"), true)));
        entity.setIsActive(toFlag(asBoolean(before.get("isActive"), true)));
        if (before.get("torque") instanceof Map<?, ?> m) {
            entity.setStandardTorque(asDecimal(m.get("standard"), BigDecimal.ZERO));
            entity.setLimitTorque(asDecimal(m.get("limit"), BigDecimal.ZERO));
            entity.setUnitTorque(asString(m.get("unit"), "kgf.cm"));
        }
        if (before.get("angle") instanceof Map<?, ?> m) {
            entity.setStandardAngle(asDecimal(m.get("standard"), BigDecimal.ZERO));
            entity.setLimitAngle(asDecimal(m.get("limit"), BigDecimal.ZERO));
            entity.setUnitAngle(asString(m.get("unit"), "deg"));
        }
        if (before.get("volume") instanceof Map<?, ?> m) {
            entity.setStandardVolume(asDecimal(m.get("standard"), BigDecimal.ZERO));
            entity.setLimitVolume(asDecimal(m.get("limit"), BigDecimal.ZERO));
            entity.setUnitVolume(asString(m.get("unit"), "mm³"));
        }
        if (before.get("height") instanceof Map<?, ?> m) {
            entity.setStandardHeight(asDecimal(m.get("standard"), BigDecimal.ZERO));
            entity.setLimitHeight(asDecimal(m.get("limit"), BigDecimal.ZERO));
            entity.setUnitHeight(asString(m.get("unit"), "mm"));
        }
        entity.setUpdatedTime(Instant.now());
        entity.setUpdatedBy(auditLogHelper.currentOperatorLabel());
    }

    private void restorePressfitFields(PressFitConfig entity, Map<String, Object> before) {
        entity.setPosition(asString(before.get("position"), entity.getPosition()));
        entity.setIsRequire(toFlag(asBoolean(before.get("isRequired"), true)));
        entity.setIsActive(toFlag(asBoolean(before.get("isActive"), true)));
        if (before.get("force") instanceof Map<?, ?> m) {
            entity.setStandardForce(asDecimal(m.get("standard"), BigDecimal.ZERO));
            entity.setLimitForce(asDecimal(m.get("limit"), BigDecimal.ZERO));
            entity.setUnitForce(asString(m.get("unit"), "N"));
        }
        if (before.get("time") instanceof Map<?, ?> m) {
            entity.setStandardTime(asDecimal(m.get("standard"), BigDecimal.ZERO));
            entity.setLimitTime(asDecimal(m.get("limit"), BigDecimal.ZERO));
            entity.setUnitTime(asString(m.get("unit"), "s"));
        }
        if (before.get("distance") instanceof Map<?, ?> m) {
            entity.setStandardDistance(asDecimal(m.get("standard"), BigDecimal.ZERO));
            entity.setLimitDistance(asDecimal(m.get("limit"), BigDecimal.ZERO));
            entity.setUnitDistance(asString(m.get("unit"), "mm"));
        }
        entity.setUpdatedTime(Instant.now());
        entity.setUpdatedBy(auditLogHelper.currentOperatorLabel());
    }

    private BooleanFlag toFlag(boolean value) {
        return value ? BooleanFlag.TRUE : BooleanFlag.FALSE;
    }

    private boolean fromFlag(BooleanFlag flag) {
        return flag == BooleanFlag.TRUE;
    }

    private BigDecimal safeDecimal(BigDecimal val) {
        return val != null ? val : BigDecimal.ZERO;
    }

    private boolean isBlank(String val) {
        return val == null || val.trim().isEmpty();
    }

    private String emptyToNull(String val) {
        return isBlank(val) ? null : val.trim();
    }

    private Long parseLong(String val) {
        if (isBlank(val)) return null;
        try {
            return Long.parseLong(val.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private String asString(Object val, String fallback) {
        return val != null ? String.valueOf(val) : fallback;
    }

    private String asNullableString(Object val) {
        return val != null ? emptyToNull(String.valueOf(val)) : null;
    }

    private boolean asBoolean(Object val, boolean fallback) {
        if (val instanceof Boolean b) return b;
        if (val != null) return Boolean.parseBoolean(String.valueOf(val));
        return fallback;
    }

    private Integer asInt(Object val, Integer fallback) {
        if (val instanceof Number n) return n.intValue();
        if (val != null) {
            try {
                return Integer.parseInt(String.valueOf(val));
            } catch (NumberFormatException ignored) {}
        }
        return fallback;
    }

    private BigDecimal asDecimal(Object val, BigDecimal fallback) {
        if (val instanceof BigDecimal bd) return bd;
        if (val instanceof Number n) return BigDecimal.valueOf(n.doubleValue());
        if (val != null) {
            try {
                return new BigDecimal(String.valueOf(val));
            } catch (NumberFormatException ignored) {}
        }
        return fallback;
    }
}

