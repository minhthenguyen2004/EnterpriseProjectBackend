package com.example.EnterpriseProject.service;

import com.example.EnterpriseProject.entity.*;
import com.example.EnterpriseProject.payload.dto.autoline.AutolineOperationLookupDto;
import com.example.EnterpriseProject.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AutolineOperationsServiceImpl implements AutolineOperationsService {

    private static final DateTimeFormatter DATETIME_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());

    private static final String TYPE_SN = "Serial Number (SN)";
    private static final String TYPE_CARRIER = "Carrier Code";
    private static final String TYPE_KEYPART = "Keypart";

    private final SnDetailRepository snDetailRepository;
    private final SnDetailDataRepository snDetailDataRepository;
    private final LinkCarrierRepository linkCarrierRepository;
    private final MachineConfigRepository machineConfigRepository;
    private final ErrorConfigRepository errorConfigRepository;

    private record AnchorResult(SnDetail anchor, String codeType) {}

    @Override
    @Transactional(readOnly = true)
    public AutolineOperationLookupDto lookupOperationHistory(String query) {
        if (isBlank(query)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vui lòng nhập Serial Number, Carrier Code hoặc Keypart.");
        }
        String trimmed = query.trim();

        // Tìm bản ghi gốc (anchor) theo thứ tự ưu tiên: SN -> Carrier (sn_details) -> LinkCarrier -> Keypart
        AnchorResult resolved = resolveAnchor(trimmed);
        SnDetail anchor = resolved.anchor();
        String codeType = resolved.codeType();
        String serialNumber = anchor.getSerialNumber().trim();

        // Lấy toàn bộ lịch sử các bước đã chạy của SN (lọc đúng line, product, productType)
        List<SnDetail> snRuns = loadSnRuns(serialNumber, anchor, codeType, trimmed);

        // Xác định thông tin chung của lô/sản phẩm từ bản ghi mới nhất
        SnDetail latestRun = snRuns.isEmpty() ? anchor : snRuns.get(snRuns.size() - 1);
        String lineName = firstNonBlank(latestRun.getLineName(), anchor.getLineName());
        String productName = firstNonBlank(latestRun.getProductName(), anchor.getProductName());
        String productType = firstNonBlank(latestRun.getProductType(), anchor.getProductType());
        String carrierCode = resolveCarrierCode(codeType, trimmed, snRuns, anchor);

        // Gom bản ghi mới nhất theo từng step & nạp cấu hình trạm chuẩn từ machine_configs
        Map<Integer, SnDetail> latestByStep = mapLatestRunByStep(snRuns);
        Map<Integer, MachineConfig> configByStep = loadConfigByStep(lineName, productName, productType);
        Map<String, String> errorDescMap = loadErrorDescriptions();

        // Hợp nhất danh sách step và dựng dữ liệu từng bước
        Set<Integer> allSteps = new TreeSet<>();
        allSteps.addAll(configByStep.keySet());
        allSteps.addAll(latestByStep.keySet());

        List<AutolineOperationLookupDto.RoutingStepDto> routingSteps = new ArrayList<>();
        int completedCount = 0;
        for (Integer stepNum : allSteps) {
            AutolineOperationLookupDto.RoutingStepDto stepDto = buildRoutingStep(
                    stepNum,
                    latestByStep.get(stepNum),
                    configByStep.get(stepNum),
                    errorDescMap
            );
            if ("PASS".equals(stepDto.getStatus())) {
                completedCount++;
            }
            routingSteps.add(stepDto);
        }

        Integer selectedStepNumber = latestRun.getStep() != null
                ? latestRun.getStep()
                : (!routingSteps.isEmpty() ? routingSteps.get(0).getStepNumber() : null);

        return AutolineOperationLookupDto.builder()
                .codeType(codeType)
                .serialNumber(serialNumber)
                .carrierCode(carrierCode)
                .productName(productName)
                .productCategory(productType)
                .lineName(lineName)
                .totalSteps(routingSteps.size())
                .completedSteps(completedCount)
                .selectedStepNumber(selectedStepNumber)
                .routingSteps(routingSteps)
                .build();
    }

    /**
     * Tìm bản ghi gốc (anchor) theo thứ tự ưu tiên:
     * 1) Serial Number trong sn_details
     * 2) Carrier Code trong sn_details
     * 3) Carrier Code trong link_carriers -> tra ngược sang sn_details
     * 4) Keypart value trong sn_detail_datas
     */
    private AnchorResult resolveAnchor(String trimmed) {
        SnDetail bySn = snDetailRepository.findFirstBySerialNumberOrderByInStationTimeDesc(trimmed).orElse(null);
        if (bySn != null && !isBlank(bySn.getSerialNumber())) {
            return new AnchorResult(bySn, TYPE_SN);
        }

        SnDetail byCarrier = snDetailRepository.findFirstByCarrierCodeOrderByInStationTimeDesc(trimmed).orElse(null);
        if (byCarrier != null && !isBlank(byCarrier.getSerialNumber())) {
            return new AnchorResult(byCarrier, TYPE_CARRIER);
        }

        Optional<LinkCarrier> lc = linkCarrierRepository.findByCarrierCode(trimmed);
        if (lc.isPresent() && !isBlank(lc.get().getSerialNumber())) {
            SnDetail fromLink = snDetailRepository
                    .findFirstBySerialNumberOrderByInStationTimeDesc(lc.get().getSerialNumber().trim())
                    .orElse(null);
            if (fromLink != null && !isBlank(fromLink.getSerialNumber())) {
                return new AnchorResult(fromLink, TYPE_CARRIER);
            }
        }

        List<SnDetailData> kpHits = snDetailDataRepository.findByKeypartValue(trimmed);
        if (!kpHits.isEmpty() && kpHits.get(0).getSnDetail() != null
                && !isBlank(kpHits.get(0).getSnDetail().getSerialNumber())) {
            return new AnchorResult(kpHits.get(0).getSnDetail(), TYPE_KEYPART);
        }

        throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy lịch sử tra cứu cho mã: " + trimmed);
    }

    /**
     * Lấy danh sách các lần chạy của SN, lọc khớp lineName / productName / productType với anchor.
     * Nếu tra cứu bằng Carrier Code thì ưu tiên lọc theo đúng carrierCode đó.
     */
    private List<SnDetail> loadSnRuns(String serialNumber, SnDetail anchor, String codeType, String trimmed) {
        String anchorLine = safeStr(anchor.getLineName());
        String anchorProduct = safeStr(anchor.getProductName());
        String anchorProductType = safeStr(anchor.getProductType());

        List<SnDetail> allSnRuns = snDetailRepository.findBySerialNumber(serialNumber).stream()
                .filter(r -> isBlank(anchorLine) || isBlank(r.getLineName()) || anchorLine.equalsIgnoreCase(r.getLineName().trim()))
                .filter(r -> isBlank(anchorProduct) || isBlank(r.getProductName()) || anchorProduct.equalsIgnoreCase(r.getProductName().trim()))
                .filter(r -> isBlank(anchorProductType) || isBlank(r.getProductType()) || anchorProductType.equalsIgnoreCase(r.getProductType().trim()))
                .sorted(Comparator.comparing(SnDetail::getInStationTime, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(SnDetail::getId))
                .toList();

        if (TYPE_CARRIER.equals(codeType)) {
            List<SnDetail> carrierScoped = allSnRuns.stream()
                    .filter(r -> !isBlank(r.getCarrierCode()) && trimmed.equalsIgnoreCase(r.getCarrierCode().trim()))
                    .toList();
            if (!carrierScoped.isEmpty()) {
                return carrierScoped;
            }
        }
        return allSnRuns;
    }

    /**
     * Xác định Carrier Code hiển thị: ưu tiên mã người dùng nhập nếu tìm theo Carrier,
     * ngược lại lấy Carrier Code mới nhất từ lịch sử chạy của SN.
     */
    private String resolveCarrierCode(String codeType, String trimmed, List<SnDetail> snRuns, SnDetail anchor) {
        if (TYPE_CARRIER.equals(codeType)) {
            return trimmed;
        }
        return snRuns.stream()
                .map(SnDetail::getCarrierCode)
                .filter(c -> !isBlank(c))
                .reduce((first, second) -> second)
                .orElse(safeStr(anchor.getCarrierCode()));
    }

    /**
     * Gom bản ghi SnDetail mới nhất cho từng step (theo thứ tự thời gian tăng dần của snRuns).
     */
    private Map<Integer, SnDetail> mapLatestRunByStep(List<SnDetail> snRuns) {
        Map<Integer, SnDetail> latestByStep = new LinkedHashMap<>();
        for (SnDetail run : snRuns) {
            if (run.getStep() != null) {
                latestByStep.put(run.getStep(), run);
            }
        }
        return latestByStep;
    }

    /**
     * Nạp danh sách cấu hình trạm chuẩn từ machine_configs theo lineName, productName, productType.
     */
    private Map<Integer, MachineConfig> loadConfigByStep(String lineName, String productName, String productType) {
        List<MachineConfig> candidateConfigs = !isBlank(lineName)
                ? machineConfigRepository.findByLineNameOrderByStepAscIdAsc(lineName)
                : (!isBlank(productType) ? machineConfigRepository.findAllByOrderByIdAsc() : List.of());

        Map<Integer, MachineConfig> configByStep = new LinkedHashMap<>();
        for (MachineConfig mc : candidateConfigs) {
            boolean matchProduct = isBlank(productName)
                    || (!isBlank(mc.getProductName()) && productName.equalsIgnoreCase(mc.getProductName().trim()));
            boolean matchType = isBlank(productType)
                    || (!isBlank(mc.getProductType()) && productType.equalsIgnoreCase(mc.getProductType().trim()));

            if (matchProduct && matchType && mc.getStep() != null) {
                configByStep.putIfAbsent(mc.getStep(), mc);
            }
        }
        return configByStep;
    }

    /**
     * Nạp toàn bộ bảng tra cứu mô tả mã lỗi (error_code -> description).
     */
    private Map<String, String> loadErrorDescriptions() {
        return errorConfigRepository.findAll().stream()
                .collect(Collectors.toMap(
                        e -> String.valueOf(e.getCodeValue()),
                        e -> safeStr(e.getDescription()),
                        (a, b) -> a
                ));
    }

    /**
     * Dựng DTO cho một bước (step) từ dữ liệu chạy thực tế (run) và cấu hình trạm (mc).
     */
    private AutolineOperationLookupDto.RoutingStepDto buildRoutingStep(
            Integer stepNum,
            SnDetail run,
            MachineConfig mc,
            Map<String, String> errorDescMap
    ) {
        String status = resolveStepStatus(run);
        String stationName = run != null && !isBlank(run.getMachineName())
                ? run.getMachineName()
                : (mc != null ? safeStr(mc.getMachineName()) : "Step " + stepNum);
        String rawGroupName = run != null && !isBlank(run.getGroupName())
                ? run.getGroupName()
                : (mc != null ? safeStr(mc.getGroupName()) : "");
        String hostName = mc != null ? safeStr(mc.getHostName()) : "";
        String groupName = (!isBlank(hostName) && !isBlank(rawGroupName))
                ? hostName + " (" + rawGroupName + ")"
                : (!isBlank(hostName) ? hostName : rawGroupName);
        String errCode = run != null && !isBlank(run.getErrorCode()) ? run.getErrorCode().trim() : null;

        return AutolineOperationLookupDto.RoutingStepDto.builder()
                .stepNumber(stepNum)
                .stepCode("STEP-" + String.format("%02d", stepNum))
                .stationName(stationName)
                .groupName(groupName)
                .stationDescription(mc != null ? safeStr(mc.getDescription()) : "")
                .passTimestamp(run != null && run.getInStationTime() != null
                        ? DATETIME_FMT.format(run.getInStationTime())
                        : null)
                .status(status)
                .inspectorId(run != null ? safeStr(run.getEmployeeId()) : null)
                .cycleTimeSeconds(run != null && run.getCycleTime() != null ? run.getCycleTime().doubleValue() : null)
                .errorCode(errCode)
                .errorDescription(errCode != null ? errorDescMap.getOrDefault(errCode, "") : null)
                .build();
    }

    /**
     * Xác định trạng thái của một bước: PENDING (chưa chạy), FAIL (lỗi) hoặc PASS (đạt).
     */
    private String resolveStepStatus(SnDetail run) {
        if (run == null) {
            return "PENDING";
        }
        if ("FAIL".equalsIgnoreCase(run.getStatus())
                || (run.getFailQty() != null && run.getFailQty() > 0)
                || !isBlank(run.getErrorCode())) {
            return "FAIL";
        }
        return "PASS";
    }

    /**
     * Trả về chuỗi primary nếu không rỗng, ngược lại trả về fallback đã trim.
     */
    private static String firstNonBlank(String primary, String fallback) {
        return !isBlank(primary) ? primary.trim() : safeStr(fallback).trim();
    }

    private static String safeStr(String s) {
        return s != null ? s : "";
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
