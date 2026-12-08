package com.example.EnterpriseProject.service;

import com.example.EnterpriseProject.entity.*;
import com.example.EnterpriseProject.payload.dto.autoline.AutolineFilterOptionsDto;
import com.example.EnterpriseProject.payload.dto.autoline.AutolineMachineDetailDto;
import com.example.EnterpriseProject.payload.dto.autoline.AutolineOverviewDto;
import com.example.EnterpriseProject.payload.dto.autoline.SnTelemetryDto;
import com.example.EnterpriseProject.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AutolineServiceImpl implements AutolineService {

    private static final DateTimeFormatter HOUR_FMT = DateTimeFormatter.ofPattern("HH:00").withZone(ZoneId.systemDefault());
    private static final DateTimeFormatter DATETIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());
    private static final DateTimeFormatter TIME_MS_FMT = DateTimeFormatter.ofPattern("HH:mm:ss.SSS").withZone(ZoneId.systemDefault());

    private final MachineConfigRepository machineConfigRepository;
    private final MachineStatusRepository machineStatusRepository;
    private final MachineStatusHistoryRepository machineStatusHistoryRepository;
    private final SnDetailRepository snDetailRepository;
    private final SnDetailDataRepository snDetailDataRepository;
    private final ProductConfigRepository productConfigRepository;
    private final UphConfigRepository uphConfigRepository;
    private final ErrorLogRepository errorLogRepository;
    private final ErrorConfigRepository errorConfigRepository;
    private final AoiDataRepository aoiDataRepository;
    private final ScrewDataRepository screwDataRepository;

    @Override
    @Transactional(readOnly = true)
    public AutolineFilterOptionsDto getFilters() {
        List<MachineConfig> configs = machineConfigRepository.findAllByOrderByIdAsc();
        List<MachineStatus> statuses = machineStatusRepository.findAll();

        Map<String, AutolineFilterOptionsDto.LineOptionDto> lineMap = new LinkedHashMap<>();
        Set<String> productTypes = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        Set<String> productSuggestions = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);

        for (MachineConfig cfg : configs) {
            if (!isBlank(cfg.getLineName())) {
                String line = cfg.getLineName().trim();
                lineMap.putIfAbsent(line, AutolineFilterOptionsDto.LineOptionDto.builder()
                        .id(line)
                        .name(line)
                        .factory(!isBlank(cfg.getFactory()) ? cfg.getFactory().trim() : "")
                        .build());
            }
            if (!isBlank(cfg.getProductType())) {
                productTypes.add(cfg.getProductType().trim());
            }
            if (!isBlank(cfg.getProductName())) {
                productSuggestions.add(cfg.getProductName().trim());
            }
        }

        for (MachineStatus st : statuses) {
            if (!isBlank(st.getLineName())) {
                String line = st.getLineName().trim();
                lineMap.putIfAbsent(line, AutolineFilterOptionsDto.LineOptionDto.builder()
                        .id(line)
                        .name(line)
                        .factory("")
                        .build());
            }
            if (!isBlank(st.getProductType())) {
                productTypes.add(st.getProductType().trim());
            }
            if (!isBlank(st.getProductName())) {
                productSuggestions.add(st.getProductName().trim());
            }
        }

        List<AutolineFilterOptionsDto.ProductTypeOptionDto> typeOptions = new ArrayList<>();
        typeOptions.add(AutolineFilterOptionsDto.ProductTypeOptionDto.builder()
                .id("all")
                .name("All Product Types")
                .build());
        for (String pt : productTypes) {
            typeOptions.add(AutolineFilterOptionsDto.ProductTypeOptionDto.builder()
                    .id(pt)
                    .name(pt)
                    .build());
        }

        return AutolineFilterOptionsDto.builder()
                .lines(new ArrayList<>(lineMap.values()))
                .productTypes(typeOptions)
                .productSuggestions(new ArrayList<>(productSuggestions))
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public AutolineOverviewDto getOverview(
            String lineName,
            String productType,
            String productName,
            String startDate,
            String endDate
    ) {
        String effectiveLine = trimToNull(lineName);
        if (effectiveLine == null || "all".equalsIgnoreCase(effectiveLine)) {
            effectiveLine = resolveDefaultLine();
        }
        String effectiveType = (isBlank(productType) || "all".equalsIgnoreCase(productType)) ? null : productType.trim();
        String effectiveProduct = trimToNull(productName);

        Instant startInstant = parseInstant(startDate);
        Instant endInstant = parseInstant(endDate);

        // 1. Machines on the selected line
        List<MachineConfig> lineConfigs = effectiveLine != null
                ? machineConfigRepository.findByLineNameOrderByStepAscIdAsc(effectiveLine)
                : machineConfigRepository.findAllByOrderByIdAsc();

        List<MachineConfig> filteredConfigs = lineConfigs.stream()
                .filter(c -> effectiveType == null || effectiveType.equalsIgnoreCase(safeStr(c.getProductType())))
                .filter(c -> effectiveProduct == null || safeStr(c.getProductName()).toLowerCase().contains(effectiveProduct.toLowerCase()))
                .toList();

        List<MachineStatus> allStatuses = machineStatusRepository.findAll();
        Map<String, MachineStatus> statusByIp = new HashMap<>();
        for (MachineStatus ms : allStatuses) {
            if (!isBlank(ms.getIpAddress())) {
                statusByIp.put(ms.getIpAddress().trim(), ms);
            }
        }

        // 2. SN details & Error logs in filter window
        List<SnDetail> snList = snDetailRepository.findForAutolineOverview(
                effectiveLine, effectiveType, effectiveProduct, startInstant, endInstant
        );
        List<ErrorLog> errorLogs = errorLogRepository.findForAutolineOverview(
                effectiveLine, effectiveType, effectiveProduct, startInstant, endInstant
        );

        // Group SNs by IP or step
        Map<String, List<SnDetail>> snByIp = new HashMap<>();
        for (SnDetail sn : snList) {
            if (!isBlank(sn.getIpAddress())) {
                snByIp.computeIfAbsent(sn.getIpAddress().trim(), k -> new ArrayList<>()).add(sn);
            }
        }

        // 3. Machine runtime breakdown from MachineStatusHistory
        List<String> machineIps = filteredConfigs.stream()
                .map(MachineConfig::getStationIp)
                .filter(ip -> !isBlank(ip))
                .distinct()
                .toList();

        Instant windowEnd = endInstant != null ? endInstant : Instant.now();
        Instant windowStart = startInstant != null ? startInstant : windowEnd.minus(Duration.ofHours(8));
        if (!windowEnd.isAfter(windowStart)) {
            windowStart = windowEnd.minus(Duration.ofHours(8));
        }
        double windowHours = Math.max(1.0, Duration.between(windowStart, windowEnd).toMinutes() / 60.0);

        Map<String, double[]> runtimeByIp = computeRuntimeByIp(machineIps, statusByIp, windowStart, windowEnd, windowHours);

        // 4. Build machine cards
        List<AutolineOverviewDto.AutolineMachineCardDto> machineCards = new ArrayList<>();
        List<AutolineOverviewDto.MachineRuntimeItemDto> runtimeDetails = new ArrayList<>();
        Map<String, String> stationLabelByIp = new HashMap<>();

        double sumRunH = 0, sumIdleH = 0, sumStopH = 0, sumErrorH = 0;

        for (int i = 0; i < filteredConfigs.size(); i++) {
            MachineConfig mc = filteredConfigs.get(i);
            String ip = safeStr(mc.getStationIp());
            MachineStatus ms = statusByIp.get(ip);
            String status = ms != null && !isBlank(ms.getStatus()) ? ms.getStatus().toUpperCase() : "IDLE";

            List<SnDetail> stationSns = snByIp.getOrDefault(ip, List.of());
            long mPass = 0, mFail = 0;
            double mCycleSum = 0;
            int mCycleCount = 0;

            for (SnDetail sn : stationSns) {
                int pass = sn.getPassQty() != null ? sn.getPassQty() : ("PASS".equalsIgnoreCase(sn.getStatus()) ? 1 : 0);
                int fail = sn.getFailQty() != null ? sn.getFailQty() : ("FAIL".equalsIgnoreCase(sn.getStatus()) ? 1 : 0);
                mPass += pass;
                mFail += fail;
                if (sn.getCycleTime() != null && sn.getCycleTime().doubleValue() > 0) {
                    mCycleSum += sn.getCycleTime().doubleValue();
                    mCycleCount++;
                }
            }
            long mInput = mPass + mFail;
            if (mInput == 0 && !stationSns.isEmpty()) {
                mInput = stationSns.size();
                mPass = stationSns.stream().filter(s -> !"FAIL".equalsIgnoreCase(s.getStatus())).count();
                mFail = mInput - mPass;
            }

            double mYield = mInput > 0 ? round2((mPass * 100.0) / mInput) : 0.0;
            double mTakt = mCycleCount > 0 ? round2(mCycleSum / mCycleCount) : 0.0;
            double[] rt = runtimeByIp.getOrDefault(ip, new double[]{windowHours, 0, 0, 0});
            double avail = windowHours > 0 ? round1((rt[0] * 100.0) / windowHours) : 0.0;

            sumRunH += rt[0];
            sumIdleH += rt[1];
            sumStopH += rt[2];
            sumErrorH += rt[3];

            String stationNo = mc.getStep() != null ? String.format("ST-%02d", mc.getStep()) : String.format("OP-%02d", i + 1);
            stationLabelByIp.put(ip, stationNo + " (" + mc.getMachineName() + ")");

            machineCards.add(AutolineOverviewDto.AutolineMachineCardDto.builder()
                    .id(String.valueOf(mc.getId()))
                    .stationNo(stationNo)
                    .machineName(mc.getMachineName())
                    .name(mc.getMachineName())
                    .hostName(mc.getHostName())
                    .model(!isBlank(mc.getGroupName()) ? mc.getGroupName() : mc.getProductName())
                    .productType(mc.getProductType())
                    .lineName(mc.getLineName())
                    .step(mc.getStep())
                    .status(status)
                    .input(mInput)
                    .output(mPass)
                    .ngCount(mFail)
                    .yieldRate(mYield)
                    .taktTime(mTakt)
                    .ip(ip)
                    .uptimePct(avail)
                    .build());

            runtimeDetails.add(AutolineOverviewDto.MachineRuntimeItemDto.builder()
                    .name(mc.getMachineName())
                    .run(round1(rt[0]))
                    .idle(round1(rt[1]))
                    .stop(round1(rt[2]))
                    .error(round1(rt[3]))
                    .availability(avail)
                    .build());
        }

        // 5. Line-level KPIs (1 bảng mạch / Serial Number đi qua nhiều máy chỉ tính 1 Input/Output cho toàn line)
        Map<String, List<SnDetail>> snBySerial = new LinkedHashMap<>();
        double cycleSum = 0;
        int cycleCount = 0;
        for (SnDetail sn : snList) {
            String snKey = !isBlank(sn.getSerialNumber()) ? sn.getSerialNumber().trim() : ("__ROW_" + sn.getId());
            snBySerial.computeIfAbsent(snKey, k -> new ArrayList<>()).add(sn);
            if (sn.getCycleTime() != null && sn.getCycleTime().doubleValue() > 0) {
                cycleSum += sn.getCycleTime().doubleValue();
                cycleCount++;
            }
        }

        Integer lastStep = filteredConfigs.stream()
                .map(MachineConfig::getStep)
                .filter(Objects::nonNull)
                .max(Integer::compareTo)
                .orElse(null);
        boolean anyReachedLastStep = lastStep != null
                && snList.stream().anyMatch(s -> Objects.equals(s.getStep(), lastStep));

        long totalInput = snBySerial.size();
        long totalPass = 0;
        long totalFail = 0;
        List<SnDetail> lineBoardOutcomes = new ArrayList<>(snBySerial.size());

        for (List<SnDetail> runs : snBySerial.values()) {
            SnDetail latest = runs.get(0); // snList đã sort mới nhất trước
            lineBoardOutcomes.add(latest);
            if ("FAIL".equalsIgnoreCase(latest.getStatus())) {
                totalFail++;
            } else if (anyReachedLastStep) {
                Optional<SnDetail> lastStepRun = runs.stream()
                        .filter(r -> Objects.equals(r.getStep(), lastStep))
                        .findFirst();
                if (lastStepRun.isPresent()) {
                    if ("FAIL".equalsIgnoreCase(lastStepRun.get().getStatus())) {
                        totalFail++;
                    } else {
                        totalPass++;
                    }
                }
            } else {
                totalPass++;
            }
        }

        double lineYield = totalInput > 0 ? round2((totalPass * 100.0) / totalInput) : 0.0;
        double lineUph = Math.round(totalPass / windowHours);
        double avgCycle = cycleCount > 0 ? round2(cycleSum / cycleCount) : 0.0;

        double targetUph = 120.0;
        double stdCycle = 30.0;
        String targetLine = effectiveLine;
        List<UphConfig> uphList = uphConfigRepository.findAll();
        Optional<UphConfig> lineUphOpt = uphList.stream()
                .filter(u -> targetLine == null || targetLine.equalsIgnoreCase(safeStr(u.getLineName())))
                .findFirst();
        if (lineUphOpt.isPresent()) {
            if (lineUphOpt.get().getTargetUph() != null && lineUphOpt.get().getTargetUph() > 0) {
                targetUph = lineUphOpt.get().getTargetUph();
            }
            if (lineUphOpt.get().getTargetCycleTime() != null && lineUphOpt.get().getTargetCycleTime().doubleValue() > 0) {
                stdCycle = lineUphOpt.get().getTargetCycleTime().doubleValue();
            }
        }
        double perf = targetUph > 0 ? round1((lineUph * 100.0) / targetUph) : 0.0;

        AutolineOverviewDto.KpiDto kpi = AutolineOverviewDto.KpiDto.builder()
                .input(AutolineOverviewDto.KpiMetricDto.builder()
                        .value(totalInput).target(targetUph * windowHours).unit("pcs").diff("").build())
                .output(AutolineOverviewDto.KpiMetricDto.builder()
                        .value(totalPass).target(targetUph * windowHours).unit("pcs").ngCount(totalFail).build())
                .yieldRate(AutolineOverviewDto.KpiMetricDto.builder()
                        .value(lineYield).target(98.5).unit("%").status(lineYield >= 98.0 ? "success" : "warning").build())
                .uph(AutolineOverviewDto.KpiMetricDto.builder()
                        .value(lineUph).target(targetUph).unit("pcs/h").diff("").build())
                .cycleTime(AutolineOverviewDto.KpiMetricDto.builder()
                        .value(avgCycle).standard(stdCycle).unit("s").diff("").build())
                .performance(AutolineOverviewDto.KpiMetricDto.builder()
                        .value(perf).target(90.0).unit("%").status(perf >= 90.0 ? "success" : "warning").build())
                .build();

        // 6. Top Errors
        List<AutolineOverviewDto.TopErrorDto> topErrors = buildTopErrors(errorLogs, stationLabelByIp);

        // 7. Hourly Trend (tính theo từng bảng mạch duy nhất để khớp với Output tổng của line)
        List<AutolineOverviewDto.HourlyTrendDto> hourlyTrend = buildHourlyTrend(lineBoardOutcomes);

        // 8. Overall Runtime
        double totalRuntimeHours = sumRunH + sumIdleH + sumStopH + sumErrorH;
        AutolineOverviewDto.RuntimeOverviewDto runtimeOverview = AutolineOverviewDto.RuntimeOverviewDto.builder()
                .totalHours(round1(totalRuntimeHours))
                .runPct(totalRuntimeHours > 0 ? round1(sumRunH * 100.0 / totalRuntimeHours) : 0.0)
                .idlePct(totalRuntimeHours > 0 ? round1(sumIdleH * 100.0 / totalRuntimeHours) : 0.0)
                .stopPct(totalRuntimeHours > 0 ? round1(sumStopH * 100.0 / totalRuntimeHours) : 0.0)
                .errorPct(totalRuntimeHours > 0 ? round1(sumErrorH * 100.0 / totalRuntimeHours) : 0.0)
                .runHours(round1(sumRunH) + "h")
                .idleHours(round1(sumIdleH) + "h")
                .stopHours(round1(sumStopH) + "h")
                .errorHours(round1(sumErrorH) + "h")
                .machineDetails(runtimeDetails)
                .build();

        return AutolineOverviewDto.builder()
                .kpi(kpi)
                .machines(machineCards)
                .topErrors(topErrors)
                .hourlyTrend(hourlyTrend)
                .runtimeOverview(runtimeOverview)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public AutolineMachineDetailDto getMachineDetail(
            String ipAddress,
            String lineName,
            Integer step,
            String productType,
            String productName,
            String startDate,
            String endDate
    ) {
        MachineConfig mc = machineConfigRepository.findFirstByStationIp(ipAddress).orElse(null);
        MachineStatus ms = machineStatusRepository.findByIpAddress(ipAddress).orElse(null);

        if (mc == null && ms == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Machine not found with IP: " + ipAddress);
        }

        String effectiveLine = trimToNull(lineName);
        if (effectiveLine == null || "all".equalsIgnoreCase(effectiveLine)) {
            effectiveLine = mc != null ? trimToNull(mc.getLineName()) : trimToNull(ms.getLineName());
        }
        String effectiveType = (isBlank(productType) || "all".equalsIgnoreCase(productType)) ? null : productType.trim();
        String effectiveProduct = trimToNull(productName);
        Integer effectiveStep = step != null ? step : (mc != null ? mc.getStep() : ms.getStep());

        Instant startInstant = parseInstant(startDate);
        Instant endInstant = parseInstant(endDate);

        List<SnDetail> snList = snDetailRepository.findForAutolineMachine(
                ipAddress, effectiveLine, effectiveType, effectiveProduct, startInstant, endInstant
        );
        List<ErrorLog> errorLogs = errorLogRepository.findForAutolineMachine(
                ipAddress, effectiveLine, effectiveType, effectiveProduct, startInstant, endInstant
        );

        String latestSn = !snList.isEmpty() ? safeStr(snList.get(0).getSerialNumber()) : "N/A";
        AutolineMachineDetailDto.InfoDto info = AutolineMachineDetailDto.InfoDto.builder()
                .serialNumber(latestSn)
                .productName(mc != null ? safeStr(mc.getProductName()) : safeStr(ms.getProductName()))
                .productType(mc != null ? safeStr(mc.getProductType()) : safeStr(ms.getProductType()))
                .lineName(effectiveLine != null ? effectiveLine : "")
                .groupName(mc != null ? safeStr(mc.getGroupName()) : safeStr(ms.getGroupName()))
                .machineName(mc != null ? mc.getMachineName() : ms.getMachineName())
                .ipAddress(ipAddress)
                .build();

        // Runtime
        Instant windowEnd = endInstant != null ? endInstant : Instant.now();
        Instant windowStart = startInstant != null ? startInstant : windowEnd.minus(Duration.ofHours(8));
        if (!windowEnd.isAfter(windowStart)) {
            windowStart = windowEnd.minus(Duration.ofHours(8));
        }
        double windowHours = Math.max(1.0, Duration.between(windowStart, windowEnd).toMinutes() / 60.0);
        Map<String, MachineStatus> statusMap = ms != null ? Map.of(ipAddress, ms) : Map.of();
        double[] rt = computeRuntimeByIp(List.of(ipAddress), statusMap, windowStart, windowEnd, windowHours)
                .getOrDefault(ipAddress, new double[]{windowHours, 0, 0, 0});

        AutolineMachineDetailDto.RuntimeDto runtime = AutolineMachineDetailDto.RuntimeDto.builder()
                .totalTime(formatHoursToHm(windowHours))
                .runTime(formatHoursToHm(rt[0]))
                .runPercent(round1(rt[0] * 100.0 / windowHours))
                .idleTime(formatHoursToHm(rt[1]))
                .idlePercent(round1(rt[1] * 100.0 / windowHours))
                .stopTime(formatHoursToHm(rt[2]))
                .stopPercent(round1(rt[2] * 100.0 / windowHours))
                .errorTime(formatHoursToHm(rt[3]))
                .errorPercent(round1(rt[3] * 100.0 / windowHours))
                .availability(round1(rt[0] * 100.0 / windowHours))
                .build();

        // Serial Numbers (mỗi serial number chỉ giữ bản ghi mới nhất, hiển thị đầy đủ theo bộ lọc)
        Map<String, SnDetail> latestBySn = new LinkedHashMap<>();
        for (SnDetail sn : snList) {
            String key = safeStr(sn.getSerialNumber()).trim();
            if (key.isEmpty()) {
                key = "__EMPTY_" + sn.getId();
            }
            latestBySn.putIfAbsent(key, sn);
        }

        List<AutolineMachineDetailDto.SerialNumberItemDto> serialNumbers = latestBySn.values().stream()
                .map(sn -> {
                    String res;
                    if (!isBlank(sn.getStatus())) {
                        res = sn.getStatus().trim().toUpperCase();
                    } else if ((sn.getFailQty() != null && sn.getFailQty() > 0) || !isBlank(sn.getErrorCode())) {
                        res = "FAIL";
                    } else {
                        res = "PASS";
                    }
                    return AutolineMachineDetailDto.SerialNumberItemDto.builder()
                            .id(sn.getId())
                            .serialNumber(safeStr(sn.getSerialNumber()))
                            .sequence(sn.getStationSequence() != null ? "SEQ-" + String.format("%03d", sn.getStationSequence()) : "-")
                            .dateTime(sn.getInStationTime() != null ? DATETIME_FMT.format(sn.getInStationTime()) : "-")
                            .result(res)
                            .errorCode(!isBlank(sn.getErrorCode()) ? sn.getErrorCode() : "-")
                            .build();
                })
                .toList();

        // Hourly Yield & Hourly Error Codes
        List<AutolineMachineDetailDto.HourlyYieldDto> hourlyYieldData = buildMachineHourlyYield(snList);
        List<AutolineMachineDetailDto.HourlyErrorCodeDto> hourlyErrorCodeData = buildMachineHourlyErrors(errorLogs);

        SnTelemetryDto initialTelemetry = !snList.isEmpty()
                ? getSnTelemetry(snList.get(0).getId(), ipAddress)
                : getMachineTelemetry(ipAddress, startDate, endDate);

        return AutolineMachineDetailDto.builder()
                .info(info)
                .runtime(runtime)
                .serialNumbers(serialNumbers)
                .hourlyYieldData(hourlyYieldData)
                .hourlyErrorCodeData(hourlyErrorCodeData)
                .keyParts(initialTelemetry.getKeyParts())
                .aoiData(initialTelemetry.getAoiData())
                .screwData(initialTelemetry.getScrewData())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public SnTelemetryDto getMachineTelemetry(String ipAddress, String startDate, String endDate) {
        Instant startInstant = parseInstant(startDate);
        Instant endInstant = parseInstant(endDate);

        List<SnDetailData> detailDatas = snDetailDataRepository.findByMachineIpInWindow(ipAddress, startInstant, endInstant)
                .stream().limit(200).toList();
        List<AoiData> aoiRows = aoiDataRepository.findByMachineIpInWindow(ipAddress, startInstant, endInstant)
                .stream().limit(200).toList();
        List<ScrewData> screwRows = screwDataRepository.findByMachineIpInWindow(ipAddress, startInstant, endInstant)
                .stream().limit(200).toList();

        String defaultStepLabel = machineConfigRepository.findFirstByStationIp(ipAddress)
                .map(MachineConfig::getStep)
                .map(step -> "Step " + String.format("%02d", step))
                .orElse("-");

        return mapTelemetryRows(detailDatas, aoiRows, screwRows, defaultStepLabel);
    }

    @Override
    @Transactional(readOnly = true)
    public SnTelemetryDto getSnTelemetry(Long snDetailId, String ipAddress) {
        SnDetail sn = snDetailRepository.findById(snDetailId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "SnDetail not found: " + snDetailId));

        String effectiveIp = !isBlank(ipAddress) ? ipAddress.trim() : trimToNull(sn.getIpAddress());
        String carrierCode = trimToNull(sn.getCarrierCode());
        String serialNumber = trimToNull(sn.getSerialNumber());
        Integer step = sn.getStep();
        String stepLabel = step != null ? "Step " + String.format("%02d", step) : "-";

        List<SnDetailData> detailDatas = snDetailDataRepository.findBySnDetailCriteria(
                snDetailId, effectiveIp, carrierCode, serialNumber, step);
        List<AoiData> aoiRows = aoiDataRepository.findBySnDetailCriteria(
                snDetailId, effectiveIp, carrierCode, serialNumber, step);
        List<ScrewData> screwRows = screwDataRepository.findBySnDetailCriteria(
                snDetailId, effectiveIp, carrierCode, serialNumber, step);

        return mapTelemetryRows(detailDatas, aoiRows, screwRows, stepLabel);
    }

    private SnTelemetryDto mapTelemetryRows(
            List<SnDetailData> detailDatas,
            List<AoiData> aoiRows,
            List<ScrewData> screwRows,
            String defaultStepLabel
    ) {
        List<Long> keyIds = detailDatas.stream().map(SnDetailData::getIdKey).filter(Objects::nonNull).distinct().toList();
        Map<Long, ProductConfig> keyMap = productConfigRepository.findAllById(keyIds).stream()
                .collect(Collectors.toMap(ProductConfig::getId, p -> p));

        Map<String, SnTelemetryDto.KeyPartItemDto> latestKeyParts = new LinkedHashMap<>();
        for (SnDetailData d : detailDatas) {
            ProductConfig pc = keyMap.get(d.getIdKey());
            String kName = pc != null
                    ? (!isBlank(pc.getDisplayName()) ? pc.getDisplayName() : pc.getKeyName())
                    : ("KEY #" + d.getIdKey());
            String rowStep = d.getSnDetail() != null && d.getSnDetail().getStep() != null
                    ? "Step " + String.format("%02d", d.getSnDetail().getStep())
                    : defaultStepLabel;
            String dedupKey = rowStep + "|" + (d.getIdKey() != null ? d.getIdKey() : kName);
            latestKeyParts.putIfAbsent(dedupKey, SnTelemetryDto.KeyPartItemDto.builder()
                    .id(d.getId())
                    .step(rowStep)
                    .keyName(kName)
                    .value(!isBlank(d.getValue()) ? d.getValue() : safeStr(d.getValueMax()))
                    .build());
        }
        List<SnTelemetryDto.KeyPartItemDto> keyParts = new ArrayList<>(latestKeyParts.values());

        Map<String, SnTelemetryDto.AoiDataItemDto> latestAoi = new LinkedHashMap<>();
        for (AoiData a : aoiRows) {
            String dedupKey = defaultStepLabel + "|" + safeStr(a.getType()) + "|"
                    + safeStr(a.getCamera()) + "|" + safeStr(a.getFov()) + "|"
                    + safeStr(a.getComponentName()) + "|" + safeStr(a.getLocation());
            latestAoi.putIfAbsent(dedupKey, SnTelemetryDto.AoiDataItemDto.builder()
                    .id(a.getId())
                    .type(safeStr(a.getType()))
                    .step(defaultStepLabel)
                    .camera(safeStr(a.getCamera()))
                    .pov(safeStr(a.getFov()))
                    .result(!isBlank(a.getResult())
                            ? a.getResult().trim().toUpperCase()
                            : (!isBlank(a.getErrorCode()) ? "FAIL" : "PASS"))
                    .defectDetail(!isBlank(a.getDescription()) ? a.getDescription() : safeStr(a.getErrorCode()))
                    .confidence(a.getScore() != null ? a.getScore().stripTrailingZeros().toPlainString() + "%" : "-")
                    .imagePath(a.getImagePath())
                    .cropImagePath(a.getCropImagePath())
                    .build());
        }
        List<SnTelemetryDto.AoiDataItemDto> aoiData = new ArrayList<>(latestAoi.values());

        Map<String, SnTelemetryDto.ScrewDataItemDto> latestScrew = new LinkedHashMap<>();
        for (ScrewData s : screwRows) {
            String dedupKey = defaultStepLabel + "|" + safeStr(s.getPosition()) + "|" + safeStr(s.getAction());
            latestScrew.putIfAbsent(dedupKey, SnTelemetryDto.ScrewDataItemDto.builder()
                    .id(s.getId())
                    .step(defaultStepLabel)
                    .position(safeStr(s.getPosition()))
                    .action(safeStr(s.getAction()))
                    .torque(formatNumberUnit(s.getTorque(), !isBlank(s.getUnitTorque()) ? s.getUnitTorque() : safeStr(s.getUnit())))
                    .angle(formatNumberUnit(s.getAngle(), !isBlank(s.getUnitAngle()) ? s.getUnitAngle() : "°"))
                    .timeS(s.getTime() != null ? s.getTime().doubleValue() : 0.0)
                    .result(!isBlank(s.getResult())
                            ? s.getResult().trim().toUpperCase()
                            : (!isBlank(s.getErrorCode()) ? "FAIL" : "PASS"))
                    .errorCode(!isBlank(s.getErrorCode()) ? s.getErrorCode() : "-")
                    .time(s.getCreatedTime() != null ? TIME_MS_FMT.format(s.getCreatedTime()) : "-")
                    .build());
        }
        List<SnTelemetryDto.ScrewDataItemDto> screwData = new ArrayList<>(latestScrew.values());

        return SnTelemetryDto.builder()
                .keyParts(keyParts)
                .aoiData(aoiData)
                .screwData(screwData)
                .build();
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private String resolveDefaultLine() {
        return machineConfigRepository.findAllByOrderByIdAsc().stream()
                .map(MachineConfig::getLineName)
                .filter(l -> !isBlank(l))
                .findFirst()
                .orElseGet(() -> machineStatusRepository.findAll().stream()
                        .map(MachineStatus::getLineName)
                        .filter(l -> !isBlank(l))
                        .findFirst()
                        .orElse(null));
    }

    private Map<String, double[]> computeRuntimeByIp(
            List<String> ips,
            Map<String, MachineStatus> statusByIp,
            Instant windowStart,
            Instant windowEnd,
            double windowHours
    ) {
        Map<String, double[]> result = new HashMap<>();
        if (ips.isEmpty()) return result;

        List<MachineStatusHistory> histories = machineStatusHistoryRepository.findByIpAddressesInWindow(ips, windowStart, windowEnd);
        Map<String, List<MachineStatusHistory>> historyByIp = histories.stream()
                .collect(Collectors.groupingBy(h -> safeStr(h.getMachineStatus().getIpAddress())));

        for (String ip : ips) {
            List<MachineStatusHistory> list = historyByIp.getOrDefault(ip, List.of());
            double[] buckets = new double[4]; // 0=RUN, 1=IDLE, 2=STOP, 3=ERROR

            if (list.isEmpty()) {
                MachineStatus ms = statusByIp.get(ip);
                String st = ms != null && !isBlank(ms.getStatus()) ? ms.getStatus().toUpperCase() : "IDLE";
                buckets[statusIndex(st)] = windowHours;
                result.put(ip, buckets);
                continue;
            }

            Instant cursor = windowStart;
            String activeStatus = !isBlank(list.get(0).getCurrentStatus()) ? list.get(0).getCurrentStatus() : "RUN";

            for (MachineStatusHistory h : list) {
                Instant ts = h.getUpdateDate();
                if (ts != null && ts.isAfter(cursor)) {
                    double hrs = Duration.between(cursor, ts).toMillis() / 3600000.0;
                    buckets[statusIndex(activeStatus)] += hrs;
                    cursor = ts;
                }
                if (!isBlank(h.getNewStatus())) {
                    activeStatus = h.getNewStatus();
                }
            }
            if (windowEnd.isAfter(cursor)) {
                double hrs = Duration.between(cursor, windowEnd).toMillis() / 3600000.0;
                buckets[statusIndex(activeStatus)] += hrs;
            }
            result.put(ip, buckets);
        }
        return result;
    }

    private int statusIndex(String status) {
        if (status == null) return 1;
        return switch (status.trim().toUpperCase()) {
            case "RUN" -> 0;
            case "STOP" -> 2;
            case "ERROR" -> 3;
            default -> 1;
        };
    }

    private List<AutolineOverviewDto.TopErrorDto> buildTopErrors(List<ErrorLog> logs, Map<String, String> stationLabelByIp) {
        if (logs.isEmpty()) return List.of();

        Map<String, String> errorDescMap = errorConfigRepository.findAll().stream()
                .collect(Collectors.toMap(
                        e -> String.valueOf(e.getCodeValue()),
                        e -> safeStr(e.getDescription()),
                        (a, b) -> a
                ));

        Map<String, List<ErrorLog>> grouped = logs.stream()
                .filter(e -> !isBlank(e.getErrorCode()))
                .collect(Collectors.groupingBy(e -> e.getErrorCode().trim()));

        long total = logs.size();
        return grouped.entrySet().stream()
                .sorted((a, b) -> Integer.compare(b.getValue().size(), a.getValue().size()))
                .limit(5)
                .map(entry -> {
                    String code = entry.getKey();
                    List<ErrorLog> items = entry.getValue();
                    ErrorLog sample = items.get(0);
                    String title = errorDescMap.getOrDefault(code,
                            !isBlank(sample.getLogMessage()) ? sample.getLogMessage() : "Error " + code);
                    String station = stationLabelByIp.getOrDefault(safeStr(sample.getIpAddress()),
                            sample.getStep() != null ? "ST-" + String.format("%02d", sample.getStep()) : safeStr(sample.getIpAddress()));
                    double pct = total > 0 ? round1(items.size() * 100.0 / total) : 0.0;
                    String severity = pct >= 25.0 ? "danger" : pct >= 10.0 ? "warning" : "neutral";
                    return AutolineOverviewDto.TopErrorDto.builder()
                            .code(code)
                            .title(title)
                            .station(station)
                            .count(items.size())
                            .percentage(pct)
                            .severity(severity)
                            .build();
                })
                .toList();
    }

    private List<AutolineOverviewDto.HourlyTrendDto> buildHourlyTrend(List<SnDetail> snList) {
        if (snList.isEmpty()) return List.of();
        Map<String, long[]> byHour = new TreeMap<>();
        for (SnDetail sn : snList) {
            if (sn.getInStationTime() == null) continue;
            String hour = HOUR_FMT.format(sn.getInStationTime());
            long[] counts = byHour.computeIfAbsent(hour, k -> new long[2]); // [pass, fail]
            int pass = sn.getPassQty() != null ? sn.getPassQty() : ("PASS".equalsIgnoreCase(sn.getStatus()) ? 1 : 0);
            int fail = sn.getFailQty() != null ? sn.getFailQty() : ("FAIL".equalsIgnoreCase(sn.getStatus()) ? 1 : 0);
            counts[0] += pass;
            counts[1] += fail;
        }
        return byHour.entrySet().stream()
                .map(e -> {
                    long p = e.getValue()[0];
                    long f = e.getValue()[1];
                    long tot = p + f;
                    double y = tot > 0 ? round1(p * 100.0 / tot) : 0.0;
                    return AutolineOverviewDto.HourlyTrendDto.builder()
                            .time(e.getKey())
                            .output(p)
                            .yieldRate(y)
                            .targetYield(98.5)
                            .build();
                })
                .toList();
    }

    private List<AutolineMachineDetailDto.HourlyYieldDto> buildMachineHourlyYield(List<SnDetail> snList) {
        if (snList.isEmpty()) return List.of();
        Map<String, long[]> byHour = new TreeMap<>();
        for (SnDetail sn : snList) {
            if (sn.getInStationTime() == null) continue;
            String startH = HOUR_FMT.format(sn.getInStationTime());
            String endH = HOUR_FMT.format(sn.getInStationTime().plus(Duration.ofHours(1)));
            String label = startH + " - " + endH;
            long[] counts = byHour.computeIfAbsent(label, k -> new long[2]);
            int pass = sn.getPassQty() != null ? sn.getPassQty() : ("PASS".equalsIgnoreCase(sn.getStatus()) ? 1 : 0);
            int fail = sn.getFailQty() != null ? sn.getFailQty() : ("FAIL".equalsIgnoreCase(sn.getStatus()) ? 1 : 0);
            counts[0] += pass;
            counts[1] += fail;
        }
        return byHour.entrySet().stream()
                .map(e -> {
                    long p = e.getValue()[0];
                    long f = e.getValue()[1];
                    long tot = p + f;
                    return AutolineMachineDetailDto.HourlyYieldDto.builder()
                            .hour(e.getKey())
                            .passQty(p)
                            .failQty(f)
                            .yieldRate(tot > 0 ? round1(p * 100.0 / tot) : 0.0)
                            .build();
                })
                .toList();
    }

    private List<AutolineMachineDetailDto.HourlyErrorCodeDto> buildMachineHourlyErrors(List<ErrorLog> logs) {
        if (logs.isEmpty()) return List.of();

        Map<String, String> errorDescMap = errorConfigRepository.findAll().stream()
                .collect(Collectors.toMap(
                        e -> String.valueOf(e.getCodeValue()),
                        e -> safeStr(e.getDescription()),
                        (a, b) -> a
                ));

        Map<String, Map<String, Long>> byHourCode = new TreeMap<>();
        for (ErrorLog log : logs) {
            if (log.getCreatedTime() == null || isBlank(log.getErrorCode())) continue;
            String startH = HOUR_FMT.format(log.getCreatedTime());
            String endH = HOUR_FMT.format(log.getCreatedTime().plus(Duration.ofHours(1)));
            String label = startH + " - " + endH;
            byHourCode.computeIfAbsent(label, k -> new LinkedHashMap<>())
                    .merge(log.getErrorCode().trim(), 1L, Long::sum);
        }

        return byHourCode.entrySet().stream()
                .map(e -> {
                    long total = e.getValue().values().stream().mapToLong(Long::longValue).sum();
                    List<AutolineMachineDetailDto.ErrorItemDto> items = e.getValue().entrySet().stream()
                            .map(ce -> AutolineMachineDetailDto.ErrorItemDto.builder()
                                    .code(ce.getKey())
                                    .name(errorDescMap.getOrDefault(ce.getKey(), "Error " + ce.getKey()))
                                    .count(ce.getValue())
                                    .build())
                            .toList();
                    return AutolineMachineDetailDto.HourlyErrorCodeDto.builder()
                            .hour(e.getKey())
                            .totalErrors(total)
                            .errors(items)
                            .build();
                })
                .toList();
    }

    private Instant parseInstant(String isoLocalDateTime) {
        if (isBlank(isoLocalDateTime)) return null;
        try {
            return LocalDateTime.parse(isoLocalDateTime.trim()).atZone(ZoneId.systemDefault()).toInstant();
        } catch (Exception ex) {
            try {
                return Instant.parse(isoLocalDateTime.trim());
            } catch (Exception ignored) {
                return null;
            }
        }
    }

    private String formatHoursToHm(double hours) {
        long totalMinutes = Math.max(0, Math.round(hours * 60));
        long h = totalMinutes / 60;
        long m = totalMinutes % 60;
        return h + "h " + String.format("%02dm", m);
    }

    private String formatNumberUnit(BigDecimal val, String unit) {
        if (val == null) return "-";
        String num = val.stripTrailingZeros().toPlainString();
        return isBlank(unit) ? num : num + " " + unit;
    }

    private double round1(double val) {
        return Math.round(val * 10.0) / 10.0;
    }

    private double round2(double val) {
        return Math.round(val * 100.0) / 100.0;
    }

    private boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    private String trimToNull(String s) {
        return isBlank(s) ? null : s.trim();
    }

    private String safeStr(String s) {
        return s != null ? s : "";
    }
}
