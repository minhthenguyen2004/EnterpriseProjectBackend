package com.example.EnterpriseProject.service;

import com.example.EnterpriseProject.entity.*;
import com.example.EnterpriseProject.enums.BooleanFlag;
import com.example.EnterpriseProject.payload.dto.control.*;
import com.example.EnterpriseProject.repository.*;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Service chỉ đọc (Read-Only / Search & Lookup) phục vụ 4 tab của Automation Line Control.
 */
@Service
@RequiredArgsConstructor
public class AutolineControlServiceImpl implements AutolineControlService {

    private static final ZoneId APP_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter DATETIME_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(APP_ZONE);
    private static final DateTimeFormatter TIME_ONLY_FMT =
            DateTimeFormatter.ofPattern("HH:mm:ss").withZone(APP_ZONE);

    private final MachineConfigRepository machineConfigRepository;
    private final ProductConfigRepository productConfigRepository;
    private final SnDetailRepository snDetailRepository;
    private final SnDetailDataRepository snDetailDataRepository;
    private final LinkCarrierRepository linkCarrierRepository;
    private final CarrierRepository carrierRepository;
    private final PrecheckStatusRepository precheckStatusRepository;
    private final ErrorLogRepository errorLogRepository;
    private final ActionLogRepository actionLogRepository;
    private final ObjectMapper objectMapper;
    private final StepConfigRepository stepConfigRepository;

    /**
     * Nạp danh mục bộ lọc động từ CSDL, có lọc theo customer / mode (switch | adapter).
     */
    @Override
    @Transactional(readOnly = true)
    public AutolineControlOptionsDto getOptions(String mode, String customer) {
        List<MachineConfig> allConfigs = machineConfigRepository.findAllByOrderByIdAsc();
        List<MachineConfig> scopedConfigs = filterConfigsByModeAndCustomer(allConfigs, mode, customer);

        Map<String, AutolineControlOptionsDto.ModelOptionDto> modelMap = new LinkedHashMap<>();
        Map<String, AutolineControlOptionsDto.StationOptionDto> stationMap = new LinkedHashMap<>();
        Set<String> lines = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        Set<String> customers = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        Set<String> productTypes = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);

        for (MachineConfig mc : allConfigs) {
            if (!isBlank(mc.getCustomer())) customers.add(mc.getCustomer().trim());
            if (!isBlank(mc.getLineName())) lines.add(mc.getLineName().trim());
            if (!isBlank(mc.getProductType())) productTypes.add(mc.getProductType().trim());
        }

        for (MachineConfig mc : scopedConfigs) {
            if (!isBlank(mc.getProductName())) {
                String pName = mc.getProductName().trim();
                String pType = safeStr(mc.getProductType()).trim();
                String modelKey = (pName + "::" + pType).toUpperCase();
                String modelId = pType.isEmpty() ? pName : (pName + "::" + pType);
                modelMap.putIfAbsent(modelKey, AutolineControlOptionsDto.ModelOptionDto.builder()
                        .id(modelId)
                        .name(pName)
                        .productType(pType)
                        .customer(safeStr(mc.getCustomer()))
                        .build());
            }
            if (!isBlank(mc.getGroupName())) {
                String gName = mc.getGroupName().trim();
                String pName = safeStr(mc.getProductName()).trim();
                String key = (pName + "|" + gName).toUpperCase();
                stationMap.putIfAbsent(key, AutolineControlOptionsDto.StationOptionDto.builder()
                        .id(gName)
                        .name(gName)
                        .lineName(safeStr(mc.getLineName()))
                        .step(mc.getStep())
                        .hostName(safeStr(mc.getHostName()))
                        .stationIp(safeStr(mc.getStationIp()))
                        .customer(safeStr(mc.getCustomer()))
                        .productName(pName)
                        .build());
            }
        }

        List<AutolineControlOptionsDto.StationOptionDto> sortedStations = stationMap.values().stream()
                .sorted(Comparator.comparing(AutolineControlOptionsDto.StationOptionDto::getStep, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(AutolineControlOptionsDto.StationOptionDto::getName, String.CASE_INSENSITIVE_ORDER))
                .toList();

        return AutolineControlOptionsDto.builder()
                .models(new ArrayList<>(modelMap.values()))
                .stations(sortedStations)
                .lines(new ArrayList<>(lines))
                .customers(new ArrayList<>(customers))
                .productTypes(new ArrayList<>(productTypes))
                .errorSources(errorLogRepository.findDistinctErrorSources())
                .phases(errorLogRepository.findDistinctPhases())
                .build();
    }

    /**
     * Tìm kiếm thông tin trạm và danh sách SFC Keyparts cho Tab 1 (Switch) và Tab 2 (Adapter).
     */
    @Override
    @Transactional(readOnly = true)
    public SfcContextResponseDto getSfcContext(
            String mode,
            String customer,
            String searchTerm,
            String productFamily,
            String stationGroup
    ) {
        List<MachineConfig> allConfigs = machineConfigRepository.findAllByOrderByIdAsc();
        List<MachineConfig> scopedConfigs = filterConfigsByModeAndCustomer(allConfigs, mode, customer);

        String trimmedTerm = safeStr(searchTerm).trim();
        SnDetail anchorSn = resolveSnOrCarrier(trimmedTerm);
        List<SnDetail> snRuns = anchorSn != null ? loadScopedSnRuns(anchorSn, trimmedTerm) : List.of();
        SnDetail latestRun = !snRuns.isEmpty() ? snRuns.get(snRuns.size() - 1) : anchorSn;

        String paramProductName = "";
        String paramProductType = "";
        if (!isBlank(productFamily)) {
            String[] parts = productFamily.trim().split("::", 2);
            paramProductName = parts[0].trim();
            if (parts.length > 1) {
                paramProductType = parts[1].trim();
            }
        }

        String targetProduct = !isBlank(paramProductName)
                ? paramProductName
                : (latestRun != null ? safeStr(latestRun.getProductName()).trim() : "");
        String targetProductType = !isBlank(paramProductType)
                ? paramProductType
                : (latestRun != null ? safeStr(latestRun.getProductType()).trim() : "");
        String targetLine = latestRun != null ? safeStr(latestRun.getLineName()).trim() : "";

        // Xây dựng danh sách các trạm (group) mà SN/Carrier đã chạy qua (giống Autoline Operations)
        List<AutolineControlOptionsDto.StationOptionDto> availableStations =
                buildAvailableStationsForRuns(scopedConfigs, snRuns, targetProduct, targetProductType, targetLine);

        String targetGroup = !isBlank(stationGroup)
                ? stationGroup.trim()
                : (latestRun != null ? safeStr(latestRun.getGroupName()).trim() : "");

        SnDetail targetRun = findRunForGroup(snRuns, targetGroup, latestRun);

        MachineConfig matchedMachine = null;
        if (targetRun != null && !isBlank(targetRun.getIpAddress())) {
            String runIp = targetRun.getIpAddress().trim();
            matchedMachine = scopedConfigs.stream()
                    .filter(mc -> !isBlank(mc.getStationIp()) && runIp.equalsIgnoreCase(mc.getStationIp().trim()))
                    .findFirst()
                    .orElse(null);
        }
        if (matchedMachine == null) {
            matchedMachine = findBestMachineConfig(scopedConfigs, targetProduct, targetGroup);
        }
        if (matchedMachine == null && !scopedConfigs.isEmpty()) {
            matchedMachine = scopedConfigs.get(0);
        }

        String resolvedProduct = !isBlank(targetProduct)
                ? targetProduct
                : (matchedMachine != null ? safeStr(matchedMachine.getProductName()).trim() : "");
        String resolvedGroup = !isBlank(targetGroup)
                ? targetGroup
                : (matchedMachine != null ? safeStr(matchedMachine.getGroupName()).trim() : "");
        String resolvedProductType = !isBlank(targetProductType)
                ? targetProductType
                : (matchedMachine != null ? safeStr(matchedMachine.getProductType()).trim() : "");
        Integer resolvedStep = matchedMachine != null ? matchedMachine.getStep() : (targetRun != null ? targetRun.getStep() : null);

        List<SfcContextResponseDto.SfcKeypartItemDto> keyparts = buildSfcKeyparts(
                resolvedProduct,
                resolvedProductType,
                resolvedGroup,
                snRuns,
                targetRun
        );

        String resolvedProductFamilyId = !isBlank(resolvedProductType)
                ? (resolvedProduct + "::" + resolvedProductType)
                : resolvedProduct;

        String resolvedSn = targetRun != null
                ? safeStr(targetRun.getSerialNumber())
                : (anchorSn != null ? safeStr(anchorSn.getSerialNumber()) : "");

        return SfcContextResponseDto.builder()
                .serialNumber(resolvedSn)
                .customer(matchedMachine != null ? safeStr(matchedMachine.getCustomer()) : safeStr(customer))
                .productFamily(resolvedProductFamilyId)
                .stationGroup(resolvedGroup)
                .host(matchedMachine != null ? safeStr(matchedMachine.getHostName()) : "")
                .stationIp(matchedMachine != null ? safeStr(matchedMachine.getStationIp()) : (targetRun != null ? safeStr(targetRun.getIpAddress()) : ""))
                .lineName(matchedMachine != null ? safeStr(matchedMachine.getLineName()) : (targetRun != null ? safeStr(targetRun.getLineName()) : ""))
                .step(resolvedStep)
                .availableStations(availableStations)
                .keyparts(keyparts)
                .build();
    }

    /**
     * Tra cứu tiến trình sản xuất cho Tab 3 (ALABEL Process Lookup) theo SN, Carrier hoặc Keypart.
     */
    @Override
    @Transactional(readOnly = true)
    public AlabelProcessLookupDto lookupAlabelProcess(String searchType, String query, String model) {
        if (isBlank(query)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vui lòng nhập từ khóa tìm kiếm.");
        }
        String trimmed = query.trim();
        String normalizedType = isBlank(searchType) ? "sn" : searchType.trim().toLowerCase();

        SnDetail anchor = findAnchorBySearchType(normalizedType, trimmed);
        if (anchor == null || isBlank(anchor.getSerialNumber())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy tiến trình cho mã: " + trimmed);
        }

        String sn = anchor.getSerialNumber().trim();
        String detectedModel = !isBlank(model) ? model.trim() : safeStr(anchor.getProductName()).trim();

        List<SnDetail> runs = snDetailRepository.findBySerialNumber(sn).stream()
                .filter(r -> isBlank(detectedModel) || isBlank(r.getProductName())
                        || detectedModel.equalsIgnoreCase(r.getProductName().trim()))
                .sorted(Comparator.comparing(SnDetail::getInStationTime, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(SnDetail::getId))
                .toList();

        SnDetail latestRun = runs.isEmpty() ? anchor : runs.get(runs.size() - 1);
        String carrierId = !isBlank(latestRun.getCarrierCode()) ? latestRun.getCarrierCode().trim() : safeStr(anchor.getCarrierCode());
        String carrierStatus = resolveCarrierStatus(carrierId);
        int boundKeys = snDetailDataRepository.findBySnDetail(latestRun).size();
        int totalKeys = !isBlank(detectedModel)
                ? productConfigRepository.findByProductNameOrderByStepAscIdAsc(detectedModel).stream()
                        .filter(pc -> latestRun.getStep() == null || Objects.equals(pc.getStep(), latestRun.getStep()))
                        .toList().size()
                : boundKeys;

        List<AlabelProcessLookupDto.RouteHistoryItemDto> routeHistory = runs.stream()
                .map(r -> AlabelProcessLookupDto.RouteHistoryItemDto.builder()
                        .step(r.getStep() != null ? String.format("%03d", r.getStep()) : "-")
                        .station(!isBlank(r.getGroupName()) ? r.getGroupName() : safeStr(r.getMachineName()))
                        .status(resolveRunStatus(r))
                        .time(r.getInStationTime() != null ? TIME_ONLY_FMT.format(r.getInStationTime()) : "-")
                        .build())
                .toList();

        SnDetail stepSource = "carrier".equalsIgnoreCase(normalizedType) ? anchor : latestRun;
        String targetLine = safeStr(stepSource.getLineName());
        String targetProduct = safeStr(stepSource.getProductName());
        String targetProductType = !isBlank(stepSource.getProductType()) ? stepSource.getProductType() : detectedModel;

        List<Map<String, String>> steps = machineConfigRepository.findAllByOrderByIdAsc().stream()
                .filter(mc -> mc.getStep() != null)
                .filter(mc -> isBlank(targetLine) || (!isBlank(mc.getLineName()) && targetLine.equalsIgnoreCase(mc.getLineName().trim())))
                .filter(mc -> isBlank(targetProduct) || (!isBlank(mc.getProductName()) && targetProduct.equalsIgnoreCase(mc.getProductName().trim())))
                .filter(mc -> isBlank(targetProductType) || (!isBlank(mc.getProductType()) && targetProductType.equalsIgnoreCase(mc.getProductType().trim())))
                .sorted(Comparator.comparing(MachineConfig::getStep))
                .collect(java.util.stream.Collectors.toMap(
                        mc -> String.format("%03d", mc.getStep()),
                        mc -> {
                            String stepStr = String.format("%03d", mc.getStep());
                            String stationName = !isBlank(mc.getGroupName()) ? mc.getGroupName() : safeStr(mc.getMachineName());
                            return Map.of(
                                    "step", stepStr,
                                    "label", "Step " + stepStr + (!isBlank(stationName) ? " - " + stationName : "")
                            );
                        },
                        (a, b) -> a,
                        java.util.LinkedHashMap::new
                ))
                .values().stream().toList();

        List<ProductConfig> matchedProductConfigs = !isBlank(targetProduct)
                ? productConfigRepository.findByProductNameOrderByStepAscIdAsc(targetProduct).stream()
                        .filter(pc -> isBlank(targetProductType) || isBlank(pc.getProductType())
                                || targetProductType.equalsIgnoreCase(pc.getProductType().trim()))
                        .toList()
                : List.of();

        List<Map<String, String>> keyparts = matchedProductConfigs.stream()
                .filter(pc -> !isBlank(pc.getKeyName()) || !isBlank(pc.getDisplayName()))
                .map(pc -> {
                    String name = !isBlank(pc.getDisplayName()) ? pc.getDisplayName() : pc.getKeyName();
                    String stepLabel = pc.getStep() != null ? "Step " + String.format("%03d", pc.getStep()) : "";
                    return Map.of(
                            "id", String.valueOf(pc.getId()),
                            "label", name + (!isBlank(stepLabel) ? " (" + stepLabel + ")" : "")
                    );
                })
                .toList();

        return AlabelProcessLookupDto.builder()
                .identifier(!isBlank(sn) ? sn : trimmed)
                .type(normalizedType)
                .detectedModel(detectedModel)
                .modelCode(detectedModel)
                .carrierId(carrierId)
                .carrierStatus(carrierStatus)
                .lineName(safeStr(stepSource.getLineName()))
                .currentStation(!isBlank(latestRun.getGroupName()) ? latestRun.getGroupName() : safeStr(latestRun.getMachineName()))
                .currentStationName(safeStr(latestRun.getMachineName()))
                .routerStep(latestRun.getStep() != null ? String.format("%03d", latestRun.getStep()) : "-")
                .stepName(safeStr(latestRun.getGroupName()))
                .wipStatus(resolveRunStatus(latestRun))
                .keypartsCount(AlabelProcessLookupDto.KeypartsCountDto.builder()
                        .bound(boundKeys)
                        .total(Math.max(totalKeys, boundKeys))
                        .build())
                .lastUpdated(latestRun.getInStationTime() != null ? TIME_ONLY_FMT.format(latestRun.getInStationTime()) : "-")
                .routeHistory(routeHistory)
                .steps(steps)
                .keyparts(keyparts)
                .build();
    }

    /**
     * Tra cứu bảng sn_details / sn_details_datas cho Sub-tab 6 (SNDetails).
     */
    @Override
    @Transactional(readOnly = true)
    public List<AlabelSnDetailRowDto> searchSnDetails(String targetType, String targetCode, String model, Integer topLimit) {
        if (isBlank(targetCode)) {
            return List.of();
        }
        String trimmed = targetCode.trim();
        int limit = (topLimit != null && topLimit > 0) ? Math.min(topLimit, 1000) : 100;

        List<SnDetail> runs = "carrier".equalsIgnoreCase(targetType)
                ? snDetailRepository.findByCarrierCode(trimmed)
                : snDetailRepository.findBySerialNumber(trimmed);

        List<SnDetail> filtered = runs.stream()
                .filter(r -> isBlank(model)
                        || (!isBlank(r.getProductName()) && model.trim().equalsIgnoreCase(r.getProductName().trim()))
                        || (!isBlank(r.getProductType()) && model.trim().equalsIgnoreCase(r.getProductType().trim())))
                .sorted(Comparator.comparing(SnDetail::getInStationTime, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(SnDetail::getId, Comparator.reverseOrder()))
                .limit(limit)
                .toList();

        List<AlabelSnDetailRowDto> rows = new ArrayList<>();
        for (SnDetail run : filtered) {
            String stationLabel = !isBlank(run.getGroupName()) ? run.getGroupName() : safeStr(run.getMachineName());
            String updatedStr = run.getInStationTime() != null ? DATETIME_FMT.format(run.getInStationTime()) : "-";
            String status = resolveRunStatus(run);
            String yieldStr = (run.getPassQty() != null ? run.getPassQty() : 0) + ":"
                    + (run.getGoodQty() != null ? run.getGoodQty() : 0) + ":"
                    + (run.getFailQty() != null ? run.getFailQty() : 0);
            String ipOrMachine = !isBlank(run.getIpAddress()) ? run.getIpAddress() : safeStr(run.getMachineName());

            rows.add(AlabelSnDetailRowDto.builder()
                    .id(run.getId())
                    .key("STEP_" + (run.getStep() != null ? run.getStep() : 0))
                    .value(safeStr(run.getSerialNumber()))
                    .station(stationLabel)
                    .updatedAt(updatedStr)
                    .status(status)
                    .productName(safeStr(run.getProductName()))
                    .productType(safeStr(run.getProductType()))
                    .lineName(safeStr(run.getLineName()))
                    .step(run.getStep())
                    .serialNumber(safeStr(run.getSerialNumber()))
                    .carrierCode(safeStr(run.getCarrierCode()))
                    .yieldDisplay(yieldStr)
                    .empNo(safeStr(run.getEmployeeId()))
                    .ipAddress(ipOrMachine)
                    .build());
        }
        return rows;
    }

    /**
     * Tra cứu bảng error_logs đa tiêu chí cho Sub-tab 7 (Error Logs).
     */
    @Override
    @Transactional(readOnly = true)
    public List<AlabelErrorLogRowDto> searchErrorLogs(
            String targetType,
            String targetCode,
            String model,
            String productType,
            String line,
            String errorSource,
            String stage,
            String station,
            Integer topLimit
    ) {
        int limit = (topLimit != null && topLimit > 0) ? Math.min(topLimit, 1000) : 100;
        String snFilter = !"carrier".equalsIgnoreCase(targetType) ? trimToNull(targetCode) : null;
        String carrierFilter = "carrier".equalsIgnoreCase(targetType) ? trimToNull(targetCode) : null;

        List<ErrorLog> logs = errorLogRepository.searchErrorLogsForControl(
                snFilter,
                carrierFilter,
                trimToNull(model),
                trimToNull(productType),
                trimToNull(line),
                trimToNull(errorSource),
                trimToNull(stage),
                trimToNull(station),
                PageRequest.of(0, limit)
        );

        return logs.stream()
                .map(e -> AlabelErrorLogRowDto.builder()
                        .id("ERR-" + e.getId())
                        .station(!isBlank(e.getGroupName()) ? e.getGroupName() : ("Step " + safeStr(String.valueOf(e.getStep()))))
                        .code(safeStr(e.getErrorCode()))
                        .source(safeStr(e.getErrorSource()))
                        .stage(safeStr(e.getPhase()))
                        .message(safeStr(e.getLogMessage()))
                        .time(e.getCreatedTime() != null ? DATETIME_FMT.format(e.getCreatedTime()) : "-")
                        .sn(safeStr(e.getSerialNumber()))
                        .carrierCode(safeStr(e.getCarrierCode()))
                        .build())
                .toList();
    }

    /**
     * Tìm kiếm & phân trang lịch sử kiểm toán từ bảng action_logs cho Tab 4.
     */
    @Override
    @Transactional(readOnly = true)
    public ActionLogPageResponseDto searchActionLogs(
            String fromDate,
            String toDate,
            String actionType,
            String subsystem,
            String keyword,
            Integer page,
            Integer size
    ) {
        int pageIdx = (page != null && page >= 0) ? page : 0;
        int pageSize = (size != null && size > 0) ? Math.min(size, 200) : 25;

        String normalizedAction = ("ALL".equalsIgnoreCase(safeStr(actionType).trim()) || isBlank(actionType))
                ? null
                : actionType.trim();
        String mappedCategory = mapSubsystemToCategory(subsystem);

        Page<ActionLog> result = actionLogRepository.searchActionLogs(
                parseDateTime(fromDate),
                parseDateTime(toDate),
                normalizedAction,
                mappedCategory,
                trimToNull(keyword),
                PageRequest.of(pageIdx, pageSize)
        );

        List<ActionLogPageResponseDto.ActionLogItemDto> items = result.getContent().stream()
                .map(this::toActionLogItemDto)
                .toList();

        return ActionLogPageResponseDto.builder()
                .items(items)
                .totalRecords(result.getTotalElements())
                .totalPages(Math.max(1, result.getTotalPages()))
                .currentPage(pageIdx + 1)
                .build();
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    /**
     * Lọc danh sách MachineConfig theo customer / mode (switch | adapter).
     * Nếu DB chưa có bản ghi gắn riêng customer SWITCH/ADAPTER thì fallback về toàn bộ để không bị rỗng.
     */
    private List<MachineConfig> filterConfigsByModeAndCustomer(
            List<MachineConfig> allConfigs,
            String mode,
            String explicitCustomer
    ) {
        if (!isBlank(explicitCustomer) && !"ALL".equalsIgnoreCase(explicitCustomer.trim())) {
            String cust = explicitCustomer.trim();
            return allConfigs.stream()
                    .filter(mc -> !isBlank(mc.getCustomer()) && cust.equalsIgnoreCase(mc.getCustomer().trim()))
                    .toList();
        }
        if ("switch".equalsIgnoreCase(mode)) {
            List<MachineConfig> switchRows = allConfigs.stream()
                    .filter(mc -> !isBlank(mc.getCustomer()) && mc.getCustomer().toUpperCase().contains("SWITCH"))
                    .toList();
            if (!switchRows.isEmpty()) return switchRows;
        }
        if ("adapter".equalsIgnoreCase(mode)) {
            List<MachineConfig> adapterRows = allConfigs.stream()
                    .filter(mc -> !isBlank(mc.getCustomer()) && mc.getCustomer().toUpperCase().contains("ADAPTER"))
                    .toList();
            if (!adapterRows.isEmpty()) return adapterRows;
        }
        return allConfigs;
    }

    private SnDetail resolveSnOrCarrier(String term) {
        if (isBlank(term)) return null;
        SnDetail bySn = snDetailRepository.findFirstBySerialNumberOrderByInStationTimeDesc(term).orElse(null);
        if (bySn != null) return bySn;

        SnDetail byCarrier = snDetailRepository.findFirstByCarrierCodeOrderByInStationTimeDesc(term).orElse(null);
        if (byCarrier != null) return byCarrier;

        return linkCarrierRepository.findFirstByCarrierCodeOrderByInStationTimeDescIdDesc(term)
                .map(LinkCarrier::getSerialNumber)
                .filter(sn -> !isBlank(sn))
                .flatMap(sn -> snDetailRepository.findFirstBySerialNumberOrderByInStationTimeDesc(sn.trim()))
                .orElse(null);
    }

    private List<SnDetail> loadScopedSnRuns(SnDetail anchor, String searchTerm) {
        if (anchor == null || isBlank(anchor.getSerialNumber())) return List.of();
        String sn = anchor.getSerialNumber().trim();
        String anchorLine = safeStr(anchor.getLineName()).trim();
        String anchorProduct = safeStr(anchor.getProductName()).trim();
        String anchorType = safeStr(anchor.getProductType()).trim();

        List<SnDetail> allRuns = snDetailRepository.findBySerialNumber(sn).stream()
                .filter(r -> isBlank(anchorLine) || isBlank(r.getLineName()) || anchorLine.equalsIgnoreCase(r.getLineName().trim()))
                .filter(r -> isBlank(anchorProduct) || isBlank(r.getProductName()) || anchorProduct.equalsIgnoreCase(r.getProductName().trim()))
                .filter(r -> isBlank(anchorType) || isBlank(r.getProductType()) || anchorType.equalsIgnoreCase(r.getProductType().trim()))
                .sorted(Comparator.comparing(SnDetail::getInStationTime, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(SnDetail::getId))
                .toList();

        if (!isBlank(searchTerm) && !sn.equalsIgnoreCase(searchTerm)) {
            List<SnDetail> carrierScoped = allRuns.stream()
                    .filter(r -> !isBlank(r.getCarrierCode()) && searchTerm.equalsIgnoreCase(r.getCarrierCode().trim()))
                    .toList();
            if (!carrierScoped.isEmpty()) {
                return carrierScoped;
            }
        }
        return allRuns;
    }

    private List<AutolineControlOptionsDto.StationOptionDto> buildAvailableStationsForRuns(
            List<MachineConfig> scopedConfigs,
            List<SnDetail> snRuns,
            String productName,
            String productType,
            String lineName
    ) {
        if (snRuns.isEmpty()) {
            return List.of();
        }
        Set<Integer> ranSteps = new LinkedHashSet<>();
        Set<String> ranGroups = new LinkedHashSet<>();
        for (SnDetail run : snRuns) {
            if (run.getStep() != null) ranSteps.add(run.getStep());
            if (!isBlank(run.getGroupName())) ranGroups.add(run.getGroupName().trim().toUpperCase());
        }

        Map<String, AutolineControlOptionsDto.StationOptionDto> map = new LinkedHashMap<>();
        for (MachineConfig mc : scopedConfigs) {
            boolean matchProduct = isBlank(productName) || (!isBlank(mc.getProductName()) && productName.equalsIgnoreCase(mc.getProductName().trim()));
            boolean matchType = isBlank(productType) || (!isBlank(mc.getProductType()) && productType.equalsIgnoreCase(mc.getProductType().trim()));
            boolean matchLine = isBlank(lineName) || (!isBlank(mc.getLineName()) && lineName.equalsIgnoreCase(mc.getLineName().trim()));
            if (!matchProduct || !matchType || !matchLine || isBlank(mc.getGroupName())) {
                continue;
            }
            String gName = mc.getGroupName().trim();
            boolean hasRan = (mc.getStep() != null && ranSteps.contains(mc.getStep()))
                    || ranGroups.contains(gName.toUpperCase());
            if (!hasRan) {
                continue;
            }
            map.putIfAbsent(gName.toUpperCase(), AutolineControlOptionsDto.StationOptionDto.builder()
                    .id(gName)
                    .name(gName)
                    .lineName(safeStr(mc.getLineName()))
                    .step(mc.getStep())
                    .hostName(safeStr(mc.getHostName()))
                    .stationIp(safeStr(mc.getStationIp()))
                    .customer(safeStr(mc.getCustomer()))
                    .productName(safeStr(mc.getProductName()))
                    .build());
        }
        return map.values().stream()
                .sorted(Comparator.comparing(AutolineControlOptionsDto.StationOptionDto::getStep, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(AutolineControlOptionsDto.StationOptionDto::getName, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    private SnDetail findRunForGroup(List<SnDetail> snRuns, String groupName, SnDetail fallback) {
        if (snRuns.isEmpty() || isBlank(groupName)) return fallback;
        for (int i = snRuns.size() - 1; i >= 0; i--) {
            SnDetail r = snRuns.get(i);
            if (!isBlank(r.getGroupName()) && groupName.equalsIgnoreCase(r.getGroupName().trim())) {
                return r;
            }
        }
        return fallback;
    }

    private MachineConfig findBestMachineConfig(List<MachineConfig> configs, String productName, String groupName) {
        return configs.stream()
                .filter(mc -> isBlank(productName) || (!isBlank(mc.getProductName()) && productName.equalsIgnoreCase(mc.getProductName().trim())))
                .filter(mc -> isBlank(groupName) || (!isBlank(mc.getGroupName()) && groupName.equalsIgnoreCase(mc.getGroupName().trim())))
                .findFirst()
                .orElse(null);
    }

    /**
     * Lấy toàn bộ keyparts của tất cả các step thuộc groupName đã chọn,
     * gộp giá trị đã quét từ các lần chạy của SN/Carrier trong group đó và khử trùng lặp (distinct) theo keyName.
     */
    private List<SfcContextResponseDto.SfcKeypartItemDto> buildSfcKeyparts(
            String productName,
            String productType,
            String groupName,
            List<SnDetail> snRuns,
            SnDetail matchedSn
    ) {
        if (isBlank(productName)) {
            return List.of();
        }
        List<ProductConfig> configs = productConfigRepository.findByProductNameOrderByStepAscIdAsc(productName);
        List<ProductConfig> filtered = configs.stream()
                .filter(pc -> isBlank(productType) || isBlank(pc.getProductType()) || productType.equalsIgnoreCase(pc.getProductType().trim()))
                .filter(pc -> isBlank(groupName) || (!isBlank(pc.getGroupName()) && groupName.equalsIgnoreCase(pc.getGroupName().trim())))
                .toList();

        // Thu thập giá trị đã quét từ tất cả các bản ghi sn_details thuộc groupName đang chọn
        List<SnDetail> runsForGroup = snRuns.stream()
                .filter(r -> isBlank(groupName) || (!isBlank(r.getGroupName()) && groupName.equalsIgnoreCase(r.getGroupName().trim())))
                .toList();
        if (runsForGroup.isEmpty() && matchedSn != null) {
            runsForGroup = List.of(matchedSn);
        }

        Map<Long, String> scannedValues = new HashMap<>();
        for (SnDetail r : runsForGroup) {
            for (SnDetailData d : snDetailDataRepository.findBySnDetail(r)) {
                String val = !isBlank(d.getValue()) ? d.getValue() : safeStr(d.getValueMax());
                if (!isBlank(val) || !scannedValues.containsKey(d.getIdKey())) {
                    scannedValues.put(d.getIdKey(), val);
                }
            }
        }

        boolean precheckPassed = false;
        if (matchedSn != null && !isBlank(matchedSn.getCarrierCode())) {
            precheckPassed = precheckStatusRepository
                    .findFirstByCarrierCodeOrderByPreCheckDateDescIdDesc(matchedSn.getCarrierCode().trim())
                    .map(p -> p.getIsPreCheck() == BooleanFlag.TRUE)
                    .orElse(false);
        }

        // Khử trùng lặp (distinct) theo keyName; ưu tiên giữ bản ghi có keyValue thực tế
        Map<String, SfcContextResponseDto.SfcKeypartItemDto> distinctByKeyName = new LinkedHashMap<>();
        for (ProductConfig pc : filtered) {
            String kName = !isBlank(pc.getKeyName()) ? pc.getKeyName().trim() : safeStr(pc.getDisplayName()).trim();
            String dedupKey = kName.toUpperCase();
            String keyVal = scannedValues.getOrDefault(pc.getId(), "");
            String precheck = !isBlank(keyVal) || precheckPassed ? "PASSED" : "PENDING";
            boolean required = pc.getIsRequire() == BooleanFlag.TRUE;
            boolean isSfcSelected = pc.getIsSfc() == BooleanFlag.TRUE;

            SfcContextResponseDto.SfcKeypartItemDto candidate = SfcContextResponseDto.SfcKeypartItemDto.builder()
                    .id("kp-" + pc.getId())
                    .selected(isSfcSelected)
                    .keyName(kName)
                    .keyValue(keyVal)
                    .step(pc.getStep() != null ? String.format("%03d", pc.getStep()) : "-")
                    .sfcFlag(isSfcSelected ? "Y" : "N")
                    .sfcPrecheck(precheck)
                    .isRequired(required)
                    .type(!isBlank(pc.getValueType()) ? pc.getValueType() : "string")
                    .build();

            SfcContextResponseDto.SfcKeypartItemDto existing = distinctByKeyName.get(dedupKey);
            if (existing == null) {
                distinctByKeyName.put(dedupKey, candidate);
            } else {
                // Giữ lại giá trị không rỗng và hợp nhất cờ sfc / required
                boolean mergedSfc = existing.isSelected() || candidate.isSelected();
                boolean mergedReq = existing.isRequired() || candidate.isRequired();
                String mergedVal = !isBlank(existing.getKeyValue()) ? existing.getKeyValue() : candidate.getKeyValue();
                existing.setSelected(mergedSfc);
                existing.setSfcFlag(mergedSfc ? "Y" : "N");
                existing.setRequired(mergedReq);
                existing.setKeyValue(mergedVal);
                if (!isBlank(mergedVal) || precheckPassed) {
                    existing.setSfcPrecheck("PASSED");
                }
            }
        }
        return new ArrayList<>(distinctByKeyName.values());
    }

    private SnDetail findAnchorBySearchType(String searchType, String trimmed) {
        if ("carrier".equals(searchType)) {
            SnDetail byCarrier = snDetailRepository.findFirstByCarrierCodeOrderByInStationTimeDesc(trimmed).orElse(null);
            if (byCarrier != null) return byCarrier;
            return linkCarrierRepository.findFirstByCarrierCodeOrderByInStationTimeDescIdDesc(trimmed)
                    .map(LinkCarrier::getSerialNumber)
                    .filter(sn -> !isBlank(sn))
                    .flatMap(sn -> snDetailRepository.findFirstBySerialNumberOrderByInStationTimeDesc(sn.trim()))
                    .orElse(null);
        }
        if ("keypart".equals(searchType)) {
            List<SnDetailData> hits = snDetailDataRepository.findByKeypartValue(trimmed);
            return !hits.isEmpty() ? hits.get(0).getSnDetail() : null;
        }
        return snDetailRepository.findFirstBySerialNumberOrderByInStationTimeDesc(trimmed).orElse(null);
    }

    private String resolveCarrierStatus(String carrierCode) {
        if (isBlank(carrierCode)) return "UNKNOWN";
        return carrierRepository.findById(carrierCode)
                .map(c -> safeStr(c.getStatus()))
                .orElse("ATTACHED_ON_CONVEYOR");
    }

    private String resolveRunStatus(SnDetail run) {
        if (run == null) return "PENDING";
        if ("FAIL".equalsIgnoreCase(run.getStatus())
                || (run.getFailQty() != null && run.getFailQty() > 0)
                || !isBlank(run.getErrorCode())) {
            return "FAIL";
        }
        return "PASS";
    }

    private ActionLogPageResponseDto.ActionLogItemDto toActionLogItemDto(ActionLog log) {
        Map<String, Object> beforeMap = parseJsonMap(log.getOldValues());
        Map<String, Object> afterMap = parseJsonMap(log.getNewValues());
        List<String> changedFields = computeChangedFields(beforeMap, afterMap);

        return ActionLogPageResponseDto.ActionLogItemDto.builder()
                .id("ACT-" + log.getId())
                .rawId(log.getId())
                .timestamp(log.getCreatedAt() != null ? DATETIME_FMT.format(log.getCreatedAt()) : "-")
                .operatorId(!isBlank(log.getEmployeeId()) ? log.getEmployeeId() : safeStr(log.getUserName()))
                .actionType(!isBlank(log.getActionType()) ? log.getActionType().trim().toLowerCase() : "general")
                .subsystem(mapCategoryToSubsystem(log.getCategory()))
                .targetTable(safeStr(log.getTableName()))
                .targetType(isBlank(log.getRecordId()) ? "sn" : "record")
                .targetCode(!isBlank(log.getRecordId()) ? log.getRecordId() : safeStr(log.getMachineName()))
                .description(safeStr(log.getDescription()))
                .status(!isBlank(log.getStatus()) ? log.getStatus() : "SUCCESS")
                .canRestore(false)
                .metadata(ActionLogPageResponseDto.MetadataDto.builder()
                        .clientIp(safeStr(log.getClientIp()))
                        .hostname(safeStr(log.getMachineName()))
                        .sessionId("SESS-" + log.getId())
                        .spName(safeStr(log.getTableName()))
                        .latencyMs(0L)
                        .requestPayload(beforeMap)
                        .responseBody(afterMap)
                        .build())
                .diff(ActionLogPageResponseDto.DiffDto.builder()
                        .beforeState(beforeMap)
                        .afterState(afterMap)
                        .changedFields(changedFields)
                        .build())
                .build();
    }

    private Map<String, Object> parseJsonMap(String json) {
        if (isBlank(json)) return Collections.emptyMap();
        try {
            return objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            return Map.of("raw", json);
        }
    }

    private List<String> computeChangedFields(Map<String, Object> beforeMap, Map<String, Object> afterMap) {
        Set<String> allKeys = new LinkedHashSet<>();
        allKeys.addAll(beforeMap.keySet());
        allKeys.addAll(afterMap.keySet());
        List<String> changed = new ArrayList<>();
        for (String key : allKeys) {
            if (!Objects.equals(beforeMap.get(key), afterMap.get(key))) {
                changed.add(key);
            }
        }
        return changed;
    }

    private String mapSubsystemToCategory(String subsystem) {
        if (isBlank(subsystem) || "ALL".equalsIgnoreCase(subsystem.trim())) {
            return null;
        }
        String s = subsystem.trim().toLowerCase();
        if ("machine".equals(s)) return "MACHINE_CONFIG";
        if ("alabel".equals(s)) return "ALABEL";
        return subsystem.trim();
    }

    private String mapCategoryToSubsystem(String category) {
        if (isBlank(category)) return "general";
        String c = category.trim().toUpperCase();
        if (c.contains("MACHINE")) return "machine";
        if (c.contains("ALABEL")) return "alabel";
        return "general";
    }

    private Instant parseDateTime(String dateTime) {
        if (isBlank(dateTime)) return null;
        try {
            return LocalDateTime.parse(dateTime.trim()).atZone(APP_ZONE).toInstant();
        } catch (Exception e) {
            return null;
        }
    }

    private static String trimToNull(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    private static String safeStr(String s) {
        return s != null ? s : "";
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}

