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

    private final SnDetailRepository snDetailRepository;
    private final SnDetailDataRepository snDetailDataRepository;
    private final LinkCarrierRepository linkCarrierRepository;
    private final MachineConfigRepository machineConfigRepository;
    private final ErrorConfigRepository errorConfigRepository;

    @Override
    @Transactional(readOnly = true)
    public AutolineOperationLookupDto lookupOperationHistory(String query) {
        if (isBlank(query)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vui lòng nhập Serial Number, Carrier Code hoặc Keypart.");
        }
        String trimmed = query.trim();

        String codeType = "Serial Number (SN)";
        SnDetail anchor = snDetailRepository.findFirstBySerialNumberOrderByInStationTimeDesc(trimmed).orElse(null);

        if (anchor == null) {
            anchor = snDetailRepository.findFirstByCarrierCodeOrderByInStationTimeDesc(trimmed).orElse(null);
            if (anchor != null) {
                codeType = "Carrier Code";
            }
        }

        if (anchor == null) {
            Optional<LinkCarrier> lc = linkCarrierRepository.findByCarrierCode(trimmed);
            if (lc.isPresent() && !isBlank(lc.get().getSerialNumber())) {
                anchor = snDetailRepository.findFirstBySerialNumberOrderByInStationTimeDesc(lc.get().getSerialNumber().trim())
                        .orElse(null);
                if (anchor != null) {
                    codeType = "Carrier Code";
                }
            }
        }

        if (anchor == null) {
            List<SnDetailData> kpHits = snDetailDataRepository.findByKeypartValue(trimmed);
            if (!kpHits.isEmpty() && kpHits.get(0).getSnDetail() != null) {
                anchor = kpHits.get(0).getSnDetail();
                codeType = "Keypart";
            }
        }

        if (anchor == null || isBlank(anchor.getSerialNumber())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy lịch sử tra cứu cho mã: " + trimmed);
        }

        String serialNumber = anchor.getSerialNumber().trim();
        String anchorLine = safeStr(anchor.getLineName());
        String anchorProduct = safeStr(anchor.getProductName());
        String anchorProductType = safeStr(anchor.getProductType());
        boolean searchedByCarrier = "Carrier Code".equals(codeType);

        List<SnDetail> allSnRuns = snDetailRepository.findBySerialNumber(serialNumber).stream()
                .filter(r -> isBlank(anchorLine) || isBlank(r.getLineName()) || anchorLine.equalsIgnoreCase(r.getLineName().trim()))
                .filter(r -> isBlank(anchorProduct) || isBlank(r.getProductName()) || anchorProduct.equalsIgnoreCase(r.getProductName().trim()))
                .filter(r -> isBlank(anchorProductType) || isBlank(r.getProductType()) || anchorProductType.equalsIgnoreCase(r.getProductType().trim()))
                .sorted(Comparator.comparing(SnDetail::getInStationTime, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(SnDetail::getId))
                .toList();

        List<SnDetail> snRuns = allSnRuns;
        if (searchedByCarrier) {
            List<SnDetail> carrierScoped = allSnRuns.stream()
                    .filter(r -> !isBlank(r.getCarrierCode()) && trimmed.equalsIgnoreCase(r.getCarrierCode().trim()))
                    .toList();
            if (!carrierScoped.isEmpty()) {
                snRuns = carrierScoped;
            }
        }

        SnDetail latestRun = snRuns.isEmpty() ? anchor : snRuns.get(snRuns.size() - 1);
        String lineName = !isBlank(latestRun.getLineName()) ? latestRun.getLineName().trim() : anchorLine.trim();
        String productName = !isBlank(latestRun.getProductName()) ? latestRun.getProductName().trim() : anchorProduct.trim();
        String productType = !isBlank(latestRun.getProductType()) ? latestRun.getProductType().trim() : anchorProductType.trim();
        String carrierCode = searchedByCarrier
                ? trimmed
                : snRuns.stream()
                        .map(SnDetail::getCarrierCode)
                        .filter(c -> !isBlank(c))
                        .reduce((first, second) -> second)
                        .orElse(safeStr(anchor.getCarrierCode()));

        // Map latest SnDetail per step
        Map<Integer, SnDetail> latestByStep = new LinkedHashMap<>();
        for (SnDetail run : snRuns) {
            if (run.getStep() != null) {
                latestByStep.put(run.getStep(), run);
            }
        }

        // Load MachineConfig skeleton strictly for lineName + productName + productType
        List<MachineConfig> candidateConfigs = !isBlank(lineName)
                ? machineConfigRepository.findByLineNameOrderByStepAscIdAsc(lineName)
                : (!isBlank(productType) ? machineConfigRepository.findAllByOrderByIdAsc() : List.of());
        List<MachineConfig> productConfigs = candidateConfigs.stream()
                .filter(mc -> isBlank(productName)
                        || (!isBlank(mc.getProductName()) && productName.equalsIgnoreCase(mc.getProductName().trim())))
                .filter(mc -> isBlank(productType)
                        || (!isBlank(mc.getProductType()) && productType.equalsIgnoreCase(mc.getProductType().trim())))
                .toList();

        Map<Integer, MachineConfig> configByStep = new LinkedHashMap<>();
        for (MachineConfig mc : productConfigs) {
            if (mc.getStep() != null) {
                configByStep.putIfAbsent(mc.getStep(), mc);
            }
        }

        Set<Integer> allSteps = new TreeSet<>();
        allSteps.addAll(configByStep.keySet());
        allSteps.addAll(latestByStep.keySet());

        Map<String, String> errorDescMap = errorConfigRepository.findAll().stream()
                .collect(Collectors.toMap(
                        e -> String.valueOf(e.getCodeValue()),
                        e -> safeStr(e.getDescription()),
                        (a, b) -> a
                ));

        List<AutolineOperationLookupDto.RoutingStepDto> routingSteps = new ArrayList<>();
        int completedCount = 0;

        for (Integer stepNum : allSteps) {
            SnDetail run = latestByStep.get(stepNum);
            MachineConfig mc = configByStep.get(stepNum);

            String status;
            if (run == null) {
                status = "PENDING";
            } else if ("FAIL".equalsIgnoreCase(run.getStatus())
                    || (run.getFailQty() != null && run.getFailQty() > 0)
                    || !isBlank(run.getErrorCode())) {
                status = "FAIL";
            } else {
                status = "PASS";
                completedCount++;
            }

            String stationName = run != null && !isBlank(run.getMachineName())
                    ? run.getMachineName()
                    : (mc != null ? safeStr(mc.getMachineName()) : "Step " + stepNum);
            String groupName = run != null && !isBlank(run.getGroupName())
                    ? run.getGroupName()
                    : (mc != null ? safeStr(mc.getGroupName()) : "");
            String errCode = run != null && !isBlank(run.getErrorCode()) ? run.getErrorCode().trim() : null;

            routingSteps.add(AutolineOperationLookupDto.RoutingStepDto.builder()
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
                    .build());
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

    private static String safeStr(String s) {
        return s != null ? s : "";
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}

