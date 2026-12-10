package com.example.EnterpriseProject.service;

import com.example.EnterpriseProject.entity.*;
import com.example.EnterpriseProject.payload.dto.autoline.SnTelemetryDto;
import com.example.EnterpriseProject.repository.ProductConfigRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Thành phần chuyên trách ánh xạ dữ liệu chi tiết theo SN / Trạm máy
 * (KeyParts, AOI, Screw, PressFit, Vibration) sang SnTelemetryDto.
 */
@Component
@RequiredArgsConstructor
public class AutolineTelemetryMapper {

    private static final ZoneId APP_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter TIME_MS_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS").withZone(APP_ZONE);

    private final ProductConfigRepository productConfigRepository;

    /**
     * Tổng hợp và khử trùng lặp cả 5 nhóm dữ liệu telemetry cho một SN hoặc một trạm máy.
     */
    public SnTelemetryDto mapTelemetryRows(
            List<SnDetailData> detailDatas,
            List<AoiData> aoiRows,
            List<ScrewData> screwRows,
            List<PressFitData> pressFitRows,
            List<VibrationData> vibrationRows,
            String defaultStepLabel
    ) {
        return SnTelemetryDto.builder()
                .keyParts(mapKeyParts(detailDatas, defaultStepLabel))
                .aoiData(mapAoiData(aoiRows, defaultStepLabel))
                .screwData(mapScrewData(screwRows, defaultStepLabel))
                .pressFitData(mapPressFitData(pressFitRows, defaultStepLabel))
                .vibrationData(mapVibrationData(vibrationRows, defaultStepLabel))
                .build();
    }

    /**
     * Ánh xạ danh sách KeyParts (khử trùng lặp theo step + idKey).
     */
    private List<SnTelemetryDto.KeyPartItemDto> mapKeyParts(List<SnDetailData> detailDatas, String defaultStepLabel) {
        List<Long> keyIds = detailDatas.stream()
                .map(SnDetailData::getIdKey)
                .filter(Objects::nonNull)
                .distinct()
                .toList();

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
        return new ArrayList<>(latestKeyParts.values());
    }

    /**
     * Ánh xạ dữ liệu AOI (giữ lại đầy đủ các ảnh khác nhau qua imagePath và cropImagePath).
     */
    private List<SnTelemetryDto.AoiDataItemDto> mapAoiData(List<AoiData> aoiRows, String defaultStepLabel) {
        Map<String, SnTelemetryDto.AoiDataItemDto> latestAoi = new LinkedHashMap<>();
        for (AoiData a : aoiRows) {
            String dedupKey = defaultStepLabel + "|" + safeStr(a.getType()) + "|"
                    + safeStr(a.getCamera()) + "|" + safeStr(a.getFov()) + "|"
                    + safeStr(a.getComponentName()) + "|" + safeStr(a.getLocation()) + "|"
                    + safeStr(a.getImagePath()) + "|" + safeStr(a.getCropImagePath());

            latestAoi.putIfAbsent(dedupKey, SnTelemetryDto.AoiDataItemDto.builder()
                    .id(a.getId())
                    .type(safeStr(a.getType()))
                    .step(defaultStepLabel)
                    .camera(safeStr(a.getCamera()))
                    .pov(safeStr(a.getFov()))
                    .location(safeStr(a.getLocation()))
                    .component(safeStr(a.getComponentName()))
                    .result(!isBlank(a.getResult())
                            ? a.getResult().trim().toUpperCase()
                            : (!isBlank(a.getErrorCode()) ? "FAIL" : "PASS"))
                    .defectDetail(!isBlank(a.getDescription()) ? a.getDescription() : safeStr(a.getErrorCode()))
                    .confidence(a.getScore() != null ? a.getScore().stripTrailingZeros().toPlainString() + "%" : "-")
                    .imagePath(a.getImagePath())
                    .cropImagePath(a.getCropImagePath())
                    .build());
        }
        return new ArrayList<>(latestAoi.values());
    }

    /**
     * Ánh xạ dữ liệu bắn vít (Screw Data).
     */
    private List<SnTelemetryDto.ScrewDataItemDto> mapScrewData(List<ScrewData> screwRows, String defaultStepLabel) {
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
        return new ArrayList<>(latestScrew.values());
    }

    /**
     * Ánh xạ dữ liệu máy ép nén (PressFit Data).
     */
    private List<SnTelemetryDto.PressFitDataItemDto> mapPressFitData(List<PressFitData> pressFitRows, String defaultStepLabel) {
        Map<String, SnTelemetryDto.PressFitDataItemDto> latestPressFit = new LinkedHashMap<>();
        for (PressFitData p : pressFitRows) {
            String dedupKey = defaultStepLabel + "|" + safeStr(p.getPosition()) + "|" + safeStr(p.getAction());
            latestPressFit.putIfAbsent(dedupKey, SnTelemetryDto.PressFitDataItemDto.builder()
                    .id(p.getId())
                    .step(defaultStepLabel)
                    .position(safeStr(p.getPosition()))
                    .action(safeStr(p.getAction()))
                    .force(formatNumberUnit(p.getRealForce(), safeStr(p.getUnitForce())))
                    .distance(formatNumberUnit(p.getRealDistance(), safeStr(p.getUnitDistance())))
                    .duration(formatNumberUnit(p.getRealTime(), safeStr(p.getUnitTime())))
                    .result(!isBlank(p.getResult())
                            ? p.getResult().trim().toUpperCase()
                            : (!isBlank(p.getErrorCode()) ? "FAIL" : "PASS"))
                    .errorCode(!isBlank(p.getErrorCode()) ? p.getErrorCode() : "-")
                    .time(p.getCreatedTime() != null ? TIME_MS_FMT.format(p.getCreatedTime()) : "-")
                    .build());
        }
        return new ArrayList<>(latestPressFit.values());
    }

    /**
     * Ánh xạ dữ liệu kiểm tra độ rung (Vibration Data).
     */
    private List<SnTelemetryDto.VibrationDataItemDto> mapVibrationData(List<VibrationData> vibrationRows, String defaultStepLabel) {
        Map<String, SnTelemetryDto.VibrationDataItemDto> latestVibration = new LinkedHashMap<>();
        for (VibrationData v : vibrationRows) {
            String dedupKey = defaultStepLabel + "|" + safeStr(v.getPosition()) + "|" + safeStr(v.getAction()) + "|" + safeStr(v.getController());
            latestVibration.putIfAbsent(dedupKey, SnTelemetryDto.VibrationDataItemDto.builder()
                    .id(v.getId())
                    .step(defaultStepLabel)
                    .machineType(safeStr(v.getMachineType()))
                    .controller(safeStr(v.getController()))
                    .position(safeStr(v.getPosition()))
                    .action(safeStr(v.getAction()))
                    .voltage(v.getVoltage() != null ? v.getVoltage().stripTrailingZeros().toPlainString() : "-")
                    .pressure(v.getPressure() != null ? v.getPressure().stripTrailingZeros().toPlainString() : "-")
                    .time(v.getTime() != null ? v.getTime().stripTrailingZeros().toPlainString() : "-")
                    .unit(safeStr(v.getUnit()))
                    .result(!isBlank(v.getResult())
                            ? v.getResult().trim().toUpperCase()
                            : (!isBlank(v.getErrorCode()) ? "FAIL" : "PASS"))
                    .errorCode(!isBlank(v.getErrorCode()) ? v.getErrorCode() : "-")
                    .build());
        }
        return new ArrayList<>(latestVibration.values());
    }

    private static String formatNumberUnit(BigDecimal value, String unit) {
        if (value == null) return "-";
        String num = value.stripTrailingZeros().toPlainString();
        return isBlank(unit) ? num : (num + " " + unit.trim());
    }

    private static String safeStr(String s) {
        return s != null ? s : "";
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}

