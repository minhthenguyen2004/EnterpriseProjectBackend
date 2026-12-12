package com.example.EnterpriseProject.service;

import com.example.EnterpriseProject.entity.Carrier;
import com.example.EnterpriseProject.entity.CarrierConfig;
import com.example.EnterpriseProject.entity.CarrierInspectionLog;
import com.example.EnterpriseProject.enums.BooleanFlag;
import com.example.EnterpriseProject.payload.dto.carrier.*;
import com.example.EnterpriseProject.repository.CarrierConfigRepository;
import com.example.EnterpriseProject.repository.CarrierInspectionLogRepository;
import com.example.EnterpriseProject.repository.CarrierRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class CarrierServiceImpl implements CarrierService {

    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());

    private static final int DEFAULT_MAX_CYCLES = 5000;
    private static final int DEFAULT_WARNING_CYCLES = 4500;

    private final CarrierRepository carrierRepository;
    private final CarrierConfigRepository carrierConfigRepository;
    private final CarrierInspectionLogRepository carrierInspectionLogRepository;

    @Override
    @Transactional(readOnly = true)
    public CarrierRealtimeResponseDto getRealtimeCarriers(
            String carrierCode,
            String lineName,
            String productName,
            String status
    ) {
        List<Carrier> allCarriers = carrierRepository.findAll();
        List<CarrierConfig> allConfigs = carrierConfigRepository.findAll();

        long total = allCarriers.size();
        long normal = 0;
        long warning = 0;
        long inspection = 0;
        long locked = 0;

        for (Carrier c : allCarriers) {
            String st = normalizeStatus(c.getStatus());
            switch (st) {
                case "ACTIVE" -> normal++;
                case "WARNING" -> warning++;
                case "INSPECTION_REQUIRED" -> inspection++;
                case "LOCKED" -> locked++;
                default -> {
                }
            }
        }

        String qCode = trimLower(carrierCode);
        String qLine = trimLower(lineName);
        String qProduct = trimLower(productName);
        String qStatus = trimToNull(status);

        List<CarrierRealtimeResponseDto.CarrierItemDto> items = allCarriers.stream()
                .filter(c -> qCode == null || safeLower(c.getCarrierCode()).contains(qCode))
                .filter(c -> qLine == null || safeLower(c.getLineName()).contains(qLine))
                .filter(c -> qProduct == null || safeLower(c.getProductName()).contains(qProduct))
                .filter(c -> qStatus == null || "ALL".equalsIgnoreCase(qStatus)
                        || normalizeStatus(c.getStatus()).equalsIgnoreCase(qStatus))
                .sorted(Comparator.comparing(Carrier::getUpdatedTime, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(Carrier::getCarrierCode))
                .map(c -> mapCarrierItem(c, allConfigs))
                .toList();

        return CarrierRealtimeResponseDto.builder()
                .kpi(CarrierRealtimeResponseDto.KpiDto.builder()
                        .total(total)
                        .normal(normal)
                        .warning(warning)
                        .inspection(inspection)
                        .locked(locked)
                        .build())
                .items(items)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CarrierInspectionLog> getInspectionHistory(String carrierCode) {
        return carrierInspectionLogRepository.findByCarrierCodeOrderByInspectionTimeDesc(carrierCode);
    }

    @Override
    @Transactional
    public CarrierRealtimeResponseDto.CarrierItemDto inspectCarrier(String carrierCode, CarrierInspectRequest request) {
        Carrier carrier = findCarrierOrThrow(carrierCode);
        List<CarrierConfig> allConfigs = carrierConfigRepository.findAll();
        CarrierConfig matched = matchConfig(carrier, allConfigs);

        int maxCycles = resolveMaxCycles(matched);
        int warningCycles = resolveWarningCycles(matched, maxCycles);

        Instant now = Instant.now();
        boolean resetCycles = request != null && Boolean.TRUE.equals(request.getResetCycles());
        String result = request != null && !isBlank(request.getResult()) ? request.getResult().trim().toUpperCase() : "PASS";
        String inspector = request != null && !isBlank(request.getInspector()) ? request.getInspector().trim() : "QC-Inspector";
        String notes = request != null ? trimToNull(request.getNotes()) : null;

        int previousCycles = carrier.getCurrentCycleCount() != null ? carrier.getCurrentCycleCount() : 0;
        int newCycles = resetCycles ? 0 : previousCycles;

        CarrierInspectionLog log = CarrierInspectionLog.builder()
                .carrierCode(carrier.getCarrierCode())
                .inspectionType("PM_INSPECTION")
                .inspector(inspector)
                .result(result)
                .actionTaken(resetCycles ? "RESET_CYCLE" : "INSPECT")
                .cycleCountAtInspection(previousCycles)
                .note(buildInspectionNote(request != null ? request.getCoplanarity() : null, notes))
                .inspectionTime(now)
                .build();
        carrierInspectionLogRepository.save(log);

        carrier.setLastInspectionTime(now);
        carrier.setLastInspectionBy(inspector);
        carrier.setLastInspectionResult(result);
        carrier.setCurrentCycleCount(newCycles);
        carrier.setUpdatedTime(now);

        if ("FAIL".equalsIgnoreCase(result)) {
            carrier.setStatus("INSPECTION_REQUIRED");
        } else {
            carrier.setStatus(computeStatusFromCycles(newCycles, warningCycles, maxCycles));
        }

        Carrier saved = carrierRepository.save(carrier);
        return mapCarrierItem(saved, allConfigs);
    }

    @Override
    @Transactional
    public CarrierRealtimeResponseDto.CarrierItemDto lockCarrier(String carrierCode, CarrierLockRequest request) {
        Carrier carrier = findCarrierOrThrow(carrierCode);
        Instant now = Instant.now();
        String reason = request != null && !isBlank(request.getReason())
                ? request.getReason().trim()
                : "Khóa thủ công bởi Kỹ sư vận hành AutoLine.";
        String operator = request != null && !isBlank(request.getOperator())
                ? request.getOperator().trim()
                : "Engineer";

        carrier.setStatus("LOCKED");
        carrier.setUpdatedTime(now);
        Carrier saved = carrierRepository.save(carrier);

        carrierInspectionLogRepository.save(CarrierInspectionLog.builder()
                .carrierCode(saved.getCarrierCode())
                .inspectionType("MANUAL_LOCK")
                .inspector(operator)
                .result("LOCKED")
                .actionTaken("LOCK")
                .cycleCountAtInspection(saved.getCurrentCycleCount() != null ? saved.getCurrentCycleCount() : 0)
                .note(reason)
                .inspectionTime(now)
                .build());

        return mapCarrierItem(saved, carrierConfigRepository.findAll());
    }

    @Override
    @Transactional
    public CarrierRealtimeResponseDto.CarrierItemDto unlockCarrier(String carrierCode, CarrierLockRequest request) {
        Carrier carrier = findCarrierOrThrow(carrierCode);
        List<CarrierConfig> allConfigs = carrierConfigRepository.findAll();
        CarrierConfig matched = matchConfig(carrier, allConfigs);

        int maxCycles = resolveMaxCycles(matched);
        int warningCycles = resolveWarningCycles(matched, maxCycles);
        int currentCycles = carrier.getCurrentCycleCount() != null ? carrier.getCurrentCycleCount() : 0;

        Instant now = Instant.now();
        String reason = request != null && !isBlank(request.getReason())
                ? request.getReason().trim()
                : "Mở khóa thủ công sau kiểm tra.";
        String operator = request != null && !isBlank(request.getOperator())
                ? request.getOperator().trim()
                : "Engineer";

        carrier.setStatus(computeStatusFromCycles(currentCycles, warningCycles, maxCycles));
        carrier.setUpdatedTime(now);
        Carrier saved = carrierRepository.save(carrier);

        carrierInspectionLogRepository.save(CarrierInspectionLog.builder()
                .carrierCode(saved.getCarrierCode())
                .inspectionType("MANUAL_UNLOCK")
                .inspector(operator)
                .result("PASS")
                .actionTaken("UNLOCK")
                .cycleCountAtInspection(currentCycles)
                .note(reason)
                .inspectionTime(now)
                .build());

        return mapCarrierItem(saved, allConfigs);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CarrierInspectionLog> getRecentUnlockHistory() {
        return carrierInspectionLogRepository.findTop50ByOrderByInspectionTimeDescIdDesc();
    }

    @Override
    @Transactional
    public CarrierUnlockResultDto unlockCarriersByLine(CarrierUnlockRequest request) {
        String lineName = request != null ? trimToNull(request.getLineName()) : null;
        if (isBlank(lineName)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vui lòng chọn chuyền (lineName) cần mở khóa.");
        }
        String productName = request != null ? trimToNull(request.getProductName()) : null;
        List<Carrier> locked = carrierRepository.findByLineNameIgnoreCaseAndStatusIgnoreCase(lineName, "LOCKED").stream()
                .filter(c -> isBlank(productName)
                        || (!isBlank(c.getProductName()) && productName.equalsIgnoreCase(c.getProductName().trim())))
                .toList();

        List<String> codes = locked.stream().map(Carrier::getCarrierCode).toList();
        return performBatchUnlock(codes, request);
    }

    @Override
    @Transactional
    public CarrierUnlockResultDto unlockCarriersBatch(CarrierUnlockRequest request) {
        List<String> codes = (request != null && request.getCarrierCodes() != null)
                ? request.getCarrierCodes()
                : List.of();
        return performBatchUnlock(codes, request);
    }

    private CarrierUnlockResultDto performBatchUnlock(List<String> carrierCodes, CarrierUnlockRequest request) {
        List<CarrierConfig> allConfigs = carrierConfigRepository.findAll();
        boolean resetCycles = request != null && Boolean.TRUE.equals(request.getResetCycleCount());
        String operator = (request != null && !isBlank(request.getEmployeeId()))
                ? request.getEmployeeId().trim()
                : "Engineer";
        String inspType = (request != null && !isBlank(request.getInspectionType()))
                ? request.getInspectionType().trim().toUpperCase()
                : "MANUAL_UNLOCK";
        String result = (request != null && !isBlank(request.getResult()))
                ? request.getResult().trim().toUpperCase()
                : "PASS";
        String note = (request != null && !isBlank(request.getNote()))
                ? request.getNote().trim()
                : "Mở khóa khay gá.";
        Instant now = Instant.now();

        List<String> failedCodes = new ArrayList<>();
        List<CarrierRealtimeResponseDto.CarrierItemDto> unlockedCarriers = new ArrayList<>();
        List<CarrierInspectionLog> savedLogs = new ArrayList<>();

        for (String rawCode : carrierCodes) {
            if (isBlank(rawCode)) continue;
            String code = rawCode.trim();
            Optional<Carrier> opt = carrierRepository.findByCarrierCode(code);
            if (opt.isEmpty()) {
                failedCodes.add(code);
                continue;
            }
            Carrier carrier = opt.get();
            CarrierConfig matched = matchConfig(carrier, allConfigs);
            int maxCycles = resolveMaxCycles(matched);
            int warningCycles = resolveWarningCycles(matched, maxCycles);
            int previousCycles = carrier.getCurrentCycleCount() != null ? carrier.getCurrentCycleCount() : 0;
            int nextCycles = resetCycles ? 0 : previousCycles;

            carrier.setCurrentCycleCount(nextCycles);
            carrier.setLastInspectionTime(now);
            carrier.setLastInspectionBy(operator);
            carrier.setLastInspectionResult(result);
            carrier.setStatus("FAIL".equalsIgnoreCase(result)
                    ? "INSPECTION_REQUIRED"
                    : computeStatusFromCycles(nextCycles, warningCycles, maxCycles));
            carrier.setUpdatedTime(now);
            Carrier saved = carrierRepository.save(carrier);

            CarrierInspectionLog log = carrierInspectionLogRepository.save(CarrierInspectionLog.builder()
                    .carrierCode(saved.getCarrierCode())
                    .inspectionType(inspType)
                    .inspector(operator)
                    .result(result)
                    .actionTaken(resetCycles ? "UNLOCK_RESET_CYCLE" : "UNLOCK")
                    .cycleCountAtInspection(previousCycles)
                    .note(note)
                    .inspectionTime(now)
                    .build());

            unlockedCarriers.add(mapCarrierItem(saved, allConfigs));
            savedLogs.add(log);
        }

        return CarrierUnlockResultDto.builder()
                .unlockedCount(unlockedCarriers.size())
                .failedCodes(failedCodes)
                .unlockedCarriers(unlockedCarriers)
                .logs(savedLogs)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CarrierLifecycleConfigDto> getLifecycleConfigs(
            String lineName,
            String productName,
            String carrierType,
            Boolean isActive
    ) {
        String qLine = trimLower(lineName);
        String qProduct = trimLower(productName);
        String qType = trimLower(carrierType);

        return carrierConfigRepository.findAll().stream()
                .filter(cfg -> qLine == null || safeLower(cfg.getLineName()).contains(qLine))
                .filter(cfg -> qProduct == null || safeLower(cfg.getProductName()).contains(qProduct))
                .filter(cfg -> qType == null || safeLower(cfg.getCarrierType()).contains(qType))
                .filter(cfg -> isActive == null || (cfg.getIsActive() == BooleanFlag.TRUE) == isActive)
                .sorted(Comparator.comparing(CarrierConfig::getId, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(this::mapConfigDto)
                .toList();
    }

    @Override
    @Transactional
    public CarrierLifecycleConfigDto createLifecycleConfig(CarrierLifecycleConfigRequest request) {
        Instant now = Instant.now();
        CarrierConfig entity = CarrierConfig.builder()
                .createdTime(now)
                .updatedTime(now)
                .build();
        applyConfigRequest(entity, request);
        return mapConfigDto(carrierConfigRepository.save(entity));
    }

    @Override
    @Transactional
    public CarrierLifecycleConfigDto updateLifecycleConfig(Long id, CarrierLifecycleConfigRequest request) {
        CarrierConfig entity = carrierConfigRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "CarrierConfig not found: " + id));
        applyConfigRequest(entity, request);
        entity.setUpdatedTime(Instant.now());
        return mapConfigDto(carrierConfigRepository.save(entity));
    }

    @Override
    @Transactional
    public CarrierLifecycleConfigDto toggleLifecycleConfigActive(Long id) {
        CarrierConfig entity = carrierConfigRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "CarrierConfig not found: " + id));
        entity.setIsActive(entity.getIsActive() == BooleanFlag.TRUE ? BooleanFlag.FALSE : BooleanFlag.TRUE);
        entity.setUpdatedTime(Instant.now());
        return mapConfigDto(carrierConfigRepository.save(entity));
    }

    @Override
    @Transactional
    public void deleteLifecycleConfig(Long id) {
        if (!carrierConfigRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "CarrierConfig not found: " + id);
        }
        carrierConfigRepository.deleteById(id);
    }

    // ---------- Helpers ----------

    private Carrier findCarrierOrThrow(String carrierCode) {
        return carrierRepository.findByCarrierCode(carrierCode)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Carrier not found: " + carrierCode));
    }

    private CarrierRealtimeResponseDto.CarrierItemDto mapCarrierItem(Carrier c, List<CarrierConfig> configs) {
        CarrierConfig matched = matchConfig(c, configs);
        int maxCycles = resolveMaxCycles(matched);
        int warningCycles = resolveWarningCycles(matched, maxCycles);

        int currentCycles = c.getCurrentCycleCount() != null ? c.getCurrentCycleCount() : 0;
        int totalCycles = c.getTotalCycleCount() != null ? c.getTotalCycleCount() : currentCycles;
        double usagePct = maxCycles > 0 ? Math.round((currentCycles * 1000.0) / maxCycles) / 10.0 : 0.0;

        long hoursSince = 0;
        String lastInspDate = "-";
        if (c.getLastInspectionTime() != null) {
            hoursSince = Math.max(0, Duration.between(c.getLastInspectionTime(), Instant.now()).toHours());
            lastInspDate = DATE_FMT.format(c.getLastInspectionTime());
        }

        String status = normalizeStatus(c.getStatus());
        String severity = switch (status) {
            case "LOCKED" -> "critical";
            case "INSPECTION_REQUIRED" -> "urgent";
            case "WARNING" -> "warning";
            default -> "normal";
        };

        String lockReason = null;
        if ("LOCKED".equals(status)) {
            List<CarrierInspectionLog> logs =
                    carrierInspectionLogRepository.findByCarrierCodeOrderByInspectionTimeDesc(c.getCarrierCode());
            lockReason = logs.stream()
                    .filter(l -> "LOCK".equalsIgnoreCase(l.getActionTaken()) && !isBlank(l.getNote()))
                    .map(CarrierInspectionLog::getNote)
                    .findFirst()
                    .orElse("Khay đã bị khóa.");
        }

        return CarrierRealtimeResponseDto.CarrierItemDto.builder()
                .id(c.getCarrierCode())
                .carrierCode(c.getCarrierCode())
                .rfidTag(c.getCarrierCode())
                .lineName(safeStr(c.getLineName()))
                .stationName(matched != null && matched.getEndStep() != null ? "Step " + matched.getEndStep() : "-")
                .productName(safeStr(c.getProductName()))
                .productType(safeStr(c.getProductType()))
                .carrierType(safeStr(c.getCarrierType()))
                .currentCycles(currentCycles)
                .totalCycles(totalCycles)
                .maxCycles(maxCycles)
                .warningCycles(warningCycles)
                .usagePercentage(usagePct)
                .hoursSinceLastInspection(hoursSince)
                .lastInspectionDate(lastInspDate)
                .lastInspector(!isBlank(c.getLastInspectionBy()) ? c.getLastInspectionBy() : "-")
                .lastInspectionResult(safeStr(c.getLastInspectionResult()))
                .status(status)
                .severity(severity)
                .lockReason(lockReason)
                .build();
    }

    private CarrierConfig matchConfig(Carrier c, List<CarrierConfig> configs) {
        if (configs == null || configs.isEmpty()) return null;

        List<CarrierConfig> active = configs.stream()
                .filter(cfg -> cfg.getIsActive() == BooleanFlag.TRUE)
                .toList();
        List<CarrierConfig> pool = active.isEmpty() ? configs : active;

        // 1. Exact carrierCode
        for (CarrierConfig cfg : pool) {
            if (!isBlank(cfg.getCarrierCode()) && cfg.getCarrierCode().equalsIgnoreCase(safeStr(c.getCarrierCode()))) {
                return cfg;
            }
        }
        // 2. lineName + productName + carrierType
        for (CarrierConfig cfg : pool) {
            if (equalsIgnoreCaseNonBlank(cfg.getLineName(), c.getLineName())
                    && equalsIgnoreCaseNonBlank(cfg.getProductName(), c.getProductName())
                    && equalsIgnoreCaseNonBlank(cfg.getCarrierType(), c.getCarrierType())) {
                return cfg;
            }
        }
        // 3. carrierType
        for (CarrierConfig cfg : pool) {
            if (equalsIgnoreCaseNonBlank(cfg.getCarrierType(), c.getCarrierType())) {
                return cfg;
            }
        }
        return null;
    }

    private void applyConfigRequest(CarrierConfig entity, CarrierLifecycleConfigRequest req) {
        if (req == null) return;
        entity.setLineName(trimToNull(req.getLineName()));
        entity.setProductName(trimToNull(req.getProductName()));
        entity.setProductType(trimToNull(req.getProductType()));
        entity.setCarrierType(trimToNull(req.getCarrierType()));
        entity.setCarrierCode(trimToNull(req.getAssignedCarrierCode()));
        entity.setEndStep(parseEndStep(req.getEndStep()));
        entity.setMaxCycleCount(req.getMaxCycles() != null && req.getMaxCycles() > 0 ? req.getMaxCycles() : DEFAULT_MAX_CYCLES);
        entity.setWarningCycleCount(req.getWarningCycles() != null && req.getWarningCycles() > 0 ? req.getWarningCycles() : DEFAULT_WARNING_CYCLES);
        entity.setMaxIntervalHours(req.getMaxInspectionHours() != null ? req.getMaxInspectionHours() : 0);
        entity.setFixedScheduleTimes(req.getFixedInspectionHours() != null ? String.valueOf(req.getFixedInspectionHours()) : "0");
        entity.setIsActive(Boolean.FALSE.equals(req.getIsActive()) ? BooleanFlag.FALSE : BooleanFlag.TRUE);
        entity.setDescription(trimToNull(req.getNote()));
    }

    private CarrierLifecycleConfigDto mapConfigDto(CarrierConfig cfg) {
        return CarrierLifecycleConfigDto.builder()
                .id(cfg.getId())
                .lineName(safeStr(cfg.getLineName()))
                .productName(safeStr(cfg.getProductName()))
                .productType(safeStr(cfg.getProductType()))
                .carrierType(safeStr(cfg.getCarrierType()))
                .assignedCarrierCode(safeStr(cfg.getCarrierCode()))
                .endStep(cfg.getEndStep() != null ? String.valueOf(cfg.getEndStep()) : "")
                .maxCycles(cfg.getMaxCycleCount() != null ? cfg.getMaxCycleCount() : DEFAULT_MAX_CYCLES)
                .warningCycles(cfg.getWarningCycleCount() != null ? cfg.getWarningCycleCount() : DEFAULT_WARNING_CYCLES)
                .maxInspectionHours(cfg.getMaxIntervalHours() != null ? cfg.getMaxIntervalHours() : 0)
                .fixedInspectionHours(parseIntSafe(cfg.getFixedScheduleTimes(), 0))
                .isActive(cfg.getIsActive() == BooleanFlag.TRUE)
                .note(safeStr(cfg.getDescription()))
                .build();
    }

    private static int resolveMaxCycles(CarrierConfig cfg) {
        return cfg != null && cfg.getMaxCycleCount() != null && cfg.getMaxCycleCount() > 0
                ? cfg.getMaxCycleCount()
                : DEFAULT_MAX_CYCLES;
    }

    private static int resolveWarningCycles(CarrierConfig cfg, int maxCycles) {
        return cfg != null && cfg.getWarningCycleCount() != null && cfg.getWarningCycleCount() > 0
                ? cfg.getWarningCycleCount()
                : Math.round(maxCycles * 0.8f);
    }

    private static String computeStatusFromCycles(int currentCycles, int warningCycles, int maxCycles) {
        if (currentCycles >= maxCycles) return "LOCKED";
        if (maxCycles > 0 && (currentCycles * 100.0 / maxCycles) >= 95.0) return "INSPECTION_REQUIRED";
        if (currentCycles >= warningCycles) return "WARNING";
        return "ACTIVE";
    }

    private static String buildInspectionNote(Double coplanarity, String notes) {
        if (coplanarity == null) return notes;
        String cop = "Coplanarity: " + coplanarity + "mm";
        return isBlank(notes) ? cop : cop + " | " + notes;
    }

    private static String normalizeStatus(String s) {
        return isBlank(s) ? "ACTIVE" : s.trim().toUpperCase(Locale.ROOT);
    }

    private static Integer parseEndStep(String raw) {
        if (isBlank(raw)) return 0;
        String digits = raw.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) return 0;
        try {
            return Integer.parseInt(digits);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static int parseIntSafe(String raw, int fallback) {
        if (isBlank(raw)) return fallback;
        String digits = raw.replaceAll("[^0-9-]", "");
        if (digits.isEmpty()) return fallback;
        try {
            return Integer.parseInt(digits);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static boolean equalsIgnoreCaseNonBlank(String a, String b) {
        return !isBlank(a) && !isBlank(b) && a.trim().equalsIgnoreCase(b.trim());
    }

    private static String trimToNull(String s) {
        return isBlank(s) ? null : s.trim();
    }

    private static String trimLower(String s) {
        return isBlank(s) ? null : s.trim().toLowerCase(Locale.ROOT);
    }

    private static String safeStr(String s) {
        return s != null ? s : "";
    }

    private static String safeLower(String s) {
        return s != null ? s.toLowerCase(Locale.ROOT) : "";
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}

