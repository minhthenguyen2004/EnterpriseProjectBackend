package com.example.EnterpriseProject.service;

import com.example.EnterpriseProject.entity.MachineConfig;
import com.example.EnterpriseProject.entity.StepConfig;
import com.example.EnterpriseProject.enums.BooleanFlag;
import com.example.EnterpriseProject.payload.dto.MachineConfigDetailDto;
import com.example.EnterpriseProject.payload.dto.MachineConfigListResponseDto;
import com.example.EnterpriseProject.payload.dto.MachineConfigSummaryDto;
import com.example.EnterpriseProject.payload.input.MachineConfigUpsertRequest;
import com.example.EnterpriseProject.repository.MachineConfigRepository;
import com.example.EnterpriseProject.repository.ProductConfigRepository;
import com.example.EnterpriseProject.repository.StepConfigRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class MachineConfigServiceImpl implements MachineConfigService {

    private final MachineConfigRepository machineConfigRepository;
    private final ProductConfigRepository productConfigRepository;
    private final StepConfigRepository stepConfigRepository;
    private final MachineAuditLogHelper auditLogHelper;

    @Override
    @Transactional(readOnly = true)
    public MachineConfigListResponseDto getMachineConfigList() {
        List<MachineConfig> entities = machineConfigRepository.findAllByOrderByIdAsc();
        Map<String, String> keyRatioMap = buildKeyRatioMap();
        Map<String, Boolean> sfcStationMap = buildSfcStationMap();

        List<MachineConfigSummaryDto> machines = entities.stream()
                .map(entity -> toSummaryDto(entity, keyRatioMap, sfcStationMap))
                .toList();

        long allCount = machines.size();
        long activeCount = machines.stream()
                .filter(m -> Boolean.TRUE.equals(m.getIsActive()))
                .count();
        long standbyCount = allCount - activeCount;

        return MachineConfigListResponseDto.builder()
                .allCount(allCount)
                .activeCount(activeCount)
                .standbyCount(standbyCount)
                .machines(machines)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public MachineConfigDetailDto getMachineConfigById(Long id) {
        MachineConfig entity = findByIdOrThrow(id);
        Map<String, String> keyRatioMap = buildKeyRatioMap();
        String lookupKey = buildKeyLookup(
                entity.getProductName(),
                entity.getProductType(),
                entity.getStep(),
                entity.getGroupName()
        );

        StepConfig stepFlags = findPrimaryStepConfig(entity);

        return MachineConfigDetailDto.builder()
                .id(entity.getId())
                .customer(entity.getCustomer())
                .factory(entity.getFactory())
                .floor(entity.getFloor())
                .productName(entity.getProductName())
                .productType(entity.getProductType())
                .lineName(entity.getLineName())
                .groupName(entity.getGroupName())
                .step(entity.getStep())
                .keys(keyRatioMap.getOrDefault(lookupKey, "0/0"))
                .machineName(entity.getMachineName())
                .stationIp(entity.getStationIp())
                .hostName(entity.getHostName())
                .description(entity.getDescription())
                .isActive(entity.isActive())
                .isAutoLine(stepFlags != null && isTrue(stepFlags.getIsAutoLine()))
                .isSfcPreCheck(stepFlags != null && isTrue(stepFlags.getIsSfcPreCheck()))
                .isSfcStation(stepFlags != null && isTrue(stepFlags.getIsSfcStation()))
                .sendSfcOnPassOnly(stepFlags != null && isTrue(stepFlags.getSfcOnlyPass()))
                .allowFailPassThrough(stepFlags != null && isTrue(stepFlags.getAllowFail()))
                .createDate(entity.getCreateDate())
                .updateDate(entity.getUpdateDate())
                .build();
    }

    @Override
    @Transactional
    public MachineConfigSummaryDto createMachineConfig(MachineConfigUpsertRequest request) {
        String normalizedIp = trimToNull(request.getStationIp());
        if (normalizedIp != null && machineConfigRepository.existsByStationIp(normalizedIp)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Station IP already exists: " + normalizedIp);
        }

        MachineConfig entity = new MachineConfig();
        applyRequest(entity, request);
        MachineConfig saved = machineConfigRepository.save(entity);
        syncStepFlags(saved, request);

        auditLogHelper.recordAction(
                saved,
                "CREATE",
                "machine_configs",
                saved.getId(),
                null,
                auditLogHelper.snapshotMachine(saved),
                "Created machine " + saved.getMachineName() + " (" + saved.getStationIp() + ")"
        );

        return toSummaryDto(saved, buildKeyRatioMap(), buildSfcStationMap());
    }

    @Override
    @Transactional
    public MachineConfigSummaryDto updateMachineConfig(Long id, MachineConfigUpsertRequest request) {
        MachineConfig entity = findByIdOrThrow(id);

        String normalizedIp = trimToNull(request.getStationIp());
        if (normalizedIp != null && machineConfigRepository.existsByStationIpAndIdNot(normalizedIp, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Station IP already exists: " + normalizedIp);
        }

        Map<String, Object> before = auditLogHelper.snapshotMachine(entity);
        applyRequest(entity, request);
        MachineConfig saved = machineConfigRepository.save(entity);
        syncStepFlags(saved, request);

        auditLogHelper.recordAction(
                saved,
                "UPDATE",
                "machine_configs",
                saved.getId(),
                before,
                auditLogHelper.snapshotMachine(saved),
                "Updated machine " + saved.getMachineName() + " (" + saved.getStationIp() + ")"
        );

        return toSummaryDto(saved, buildKeyRatioMap(), buildSfcStationMap());
    }

    @Override
    @Transactional
    public void deleteMachineConfig(Long id) {
        MachineConfig existing = findByIdOrThrow(id);
        Map<String, Object> before = auditLogHelper.snapshotMachine(existing);
        machineConfigRepository.deleteById(id);

        auditLogHelper.recordAction(
                existing,
                "DELETE",
                "machine_configs",
                id,
                before,
                null,
                "Deleted machine " + existing.getMachineName() + " (" + existing.getStationIp() + ")"
        );
    }

    private MachineConfig findByIdOrThrow(Long id) {
        return machineConfigRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Machine config not found with id: " + id));
    }

    private void applyRequest(MachineConfig entity, MachineConfigUpsertRequest request) {
        entity.setCustomer(trimToNull(request.getCustomer()));
        entity.setFactory(trimToNull(request.getFactory()));
        entity.setFloor(trimToNull(request.getFloor()));
        entity.setProductName(trimToNull(request.getProductName()));
        entity.setProductType(trimToNull(request.getProductType()));
        entity.setLineName(trimToNull(request.getLineName()));
        entity.setGroupName(trimToNull(request.getGroupName()));
        entity.setStep(request.getStep());
        entity.setMachineName(request.getMachineName().trim());
        entity.setStationIp(request.getStationIp().trim());
        entity.setHostName(request.getHostName().trim());
        entity.setDescription(trimToNull(request.getDescription()));
        entity.setActive(request.getIsActive() == null || Boolean.TRUE.equals(request.getIsActive()));
    }

    private void syncStepFlags(MachineConfig machine, MachineConfigUpsertRequest request) {
        if (machine.getProductName() == null || machine.getLineName() == null || machine.getStep() == null) {
            return;
        }


        BooleanFlag autoLine = toFlag(Boolean.TRUE.equals(request.getIsAutoLine()));
        BooleanFlag sfcPreCheck = toFlag(Boolean.TRUE.equals(request.getIsSfcPreCheck()));
        BooleanFlag sfcStation = toFlag(Boolean.TRUE.equals(request.getIsSfcStation()));
        BooleanFlag sfcOnlyPass = toFlag(Boolean.TRUE.equals(request.getSendSfcOnPassOnly()));
        BooleanFlag allowFail = toFlag(Boolean.TRUE.equals(request.getAllowFailPassThrough()));

        List<StepConfig> rows = stepConfigRepository.findByMachineScope(
                machine.getProductName(),
                machine.getProductType(),
                machine.getLineName(),
                machine.getStep()
        );

        if (rows.isEmpty()) {
            StepConfig created = StepConfig.builder()
                    .productName(machine.getProductName())
                    .productType(machine.getProductType())
                    .lineName(machine.getLineName())
                    .step(machine.getStep())
                    .twinStep(0)
                    .mainKey("BARCODE_MAIN")
                    .uploadDataMode(0)
                    .isAutoLine(autoLine)
                    .isSfcPreCheck(sfcPreCheck)
                    .isSfcStation(sfcStation)
                    .sfcOnlyPass(sfcOnlyPass)
                    .allowFail(allowFail)
                    .build();
            stepConfigRepository.save(created);
            return;
        }

        for (StepConfig row : rows) {
            row.setIsAutoLine(autoLine);
            row.setIsSfcPreCheck(sfcPreCheck);
            row.setIsSfcStation(sfcStation);
            row.setSfcOnlyPass(sfcOnlyPass);
            row.setAllowFail(allowFail);
        }
        stepConfigRepository.saveAll(rows);
    }

    private boolean isTrue(BooleanFlag flag) {
        return flag == BooleanFlag.TRUE;
    }

    private BooleanFlag toFlag(boolean value) {
        return value ? BooleanFlag.TRUE : BooleanFlag.FALSE;
    }

    private StepConfig findPrimaryStepConfig(MachineConfig machine) {
        if (machine.getProductName() == null || machine.getLineName() == null || machine.getStep() == null) {
            return null;
        }
        List<StepConfig> rows = stepConfigRepository.findByMachineScope(
                machine.getProductName(),
                machine.getProductType(),
                machine.getLineName(),
                machine.getStep()
        );
        return rows.stream()
                .filter(r -> Integer.valueOf(0).equals(r.getTwinStep()))
                .findFirst()
                .or(() -> rows.stream().findFirst())
                .orElse(null);
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private Map<String, String> buildKeyRatioMap() {
        List<Object[]> groupedRows = productConfigRepository.countKeysGrouped(BooleanFlag.TRUE);
        Map<String, String> map = new HashMap<>();

        for (Object[] row : groupedRows) {
            String productName = (String) row[0];
            String productType = (String) row[1];
            Integer step = row[2] != null ? ((Number) row[2]).intValue() : null;
            String groupName = (String) row[3];
            long totalCount = row[4] != null ? ((Number) row[4]).longValue() : 0L;
            long sfcCount = row[5] != null ? ((Number) row[5]).longValue() : 0L;

            String lookupKey = buildKeyLookup(productName, productType, step, groupName);
            map.put(lookupKey, sfcCount + "/" + totalCount);
        }

        return map;
    }

    private Map<String, Boolean> buildSfcStationMap() {
        List<StepConfig> allSteps = stepConfigRepository.findAll();
        Map<String, Boolean> map = new HashMap<>();
        for (StepConfig row : allSteps) {
            String key = buildStepLookup(row.getProductName(), row.getProductType(), row.getLineName(), row.getStep());
            if (isTrue(row.getIsSfcStation())) {
                map.put(key, Boolean.TRUE);
            } else {
                map.putIfAbsent(key, Boolean.FALSE);
            }
        }
        return map;
    }

    private MachineConfigSummaryDto toSummaryDto(
            MachineConfig entity,
            Map<String, String> keyRatioMap,
            Map<String, Boolean> sfcStationMap
    ) {
        String keyLookup = buildKeyLookup(
                entity.getProductName(),
                entity.getProductType(),
                entity.getStep(),
                entity.getGroupName()
        );
        String stepLookup = buildStepLookup(
                entity.getProductName(),
                entity.getProductType(),
                entity.getLineName(),
                entity.getStep()
        );

        return MachineConfigSummaryDto.builder()
                .id(entity.getId())
                .customer(entity.getCustomer())
                .factory(entity.getFactory())
                .floor(entity.getFloor())
                .productName(entity.getProductName())
                .productType(entity.getProductType())
                .lineName(entity.getLineName())
                .groupName(entity.getGroupName())
                .step(entity.getStep())
                .keys(keyRatioMap.getOrDefault(keyLookup, "0/0"))
                .machineName(entity.getMachineName())
                .stationIp(entity.getStationIp())
                .hostName(entity.getHostName())
                .description(entity.getDescription())
                .isActive(entity.isActive())
                .isSfcStation(Boolean.TRUE.equals(sfcStationMap.get(stepLookup)))
                .build();
    }

    private String buildKeyLookup(String productName, String productType, Integer step, String groupName) {
        return (productName != null ? productName.trim() : "") + "|"
                + (productType != null ? productType.trim() : "") + "|"
                + (step != null ? step : "") + "|"
                + (groupName != null ? groupName.trim() : "");
    }

    private String buildStepLookup(String productName, String productType, String lineName, Integer step) {
        return (productName != null ? productName.trim() : "") + "|"
                + (productType != null ? productType.trim() : "") + "|"
                + (lineName != null ? lineName.trim() : "") + "|"
                + (step != null ? step : "");
    }
}
