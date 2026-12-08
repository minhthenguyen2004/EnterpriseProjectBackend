package com.example.EnterpriseProject.service;

import com.example.EnterpriseProject.entity.MachineStatus;
import com.example.EnterpriseProject.entity.MachineStatusHistory;
import com.example.EnterpriseProject.payload.dto.MachineStatusDto;
import com.example.EnterpriseProject.payload.dto.MachineStatusHistoryDto;
import com.example.EnterpriseProject.payload.dto.MachineStatusListResponseDto;
import com.example.EnterpriseProject.payload.dto.MachineStatusSummaryDto;
import com.example.EnterpriseProject.repository.MachineStatusHistoryRepository;
import com.example.EnterpriseProject.repository.MachineStatusRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

@Service
public class MachineStatusServiceImpl implements MachineStatusService {

    private static final Map<String, Integer> STATUS_PRIORITY = Map.of(
            "ERROR", 1,
            "IDLE", 2,
            "STOP", 3,
            "RUN", 4
    );

    @Autowired
    private MachineStatusRepository machineStatusRepository;

    @Autowired
    private MachineStatusHistoryRepository machineStatusHistoryRepository;

    @Override
    @Transactional(readOnly = true)
    public MachineStatusListResponseDto getMachineStatuses(String productType, String status, String sortBy) {
        String normalizedType = isAllOrBlank(productType) ? null : productType.trim();
        String normalizedStatus = isAllOrBlank(status) ? null : status.trim().toUpperCase();

        List<MachineStatus> entities = machineStatusRepository.findByFilters(normalizedType, normalizedStatus);

        List<MachineStatusDto> dtos = entities.stream()
                .map(this::toDto)
                .sorted(resolveComparator(sortBy))
                .toList();

        List<String> productTypes = machineStatusRepository.findDistinctProductTypes();
        MachineStatusSummaryDto summary = computeSummary(dtos);

        return MachineStatusListResponseDto.builder()
                .machines(dtos)
                .productTypes(productTypes)
                .summary(summary)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<MachineStatusHistoryDto> getMachineStatusHistory(Long machineId) {
        if (!machineStatusRepository.existsById(machineId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Machine status not found with id: " + machineId);
        }

        return machineStatusHistoryRepository.findByMachineStatus_IdOrderByUpdateDateDesc(machineId)
                .stream()
                .map(h -> MachineStatusHistoryDto.builder()
                        .id(h.getId())
                        .currentStatus(h.getCurrentStatus())
                        .newStatus(h.getNewStatus())
                        .updateDate(h.getUpdateDate())
                        .build())
                .toList();
    }

    @Override
    @Transactional
    public MachineStatusDto updateMachineStatus(Long machineId, String newStatus) {
        MachineStatus machine = machineStatusRepository.findById(machineId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Machine status not found with id: " + machineId));

        String normalizedNewStatus = newStatus.trim().toUpperCase();
        String previousStatus = machine.getStatus() != null ? machine.getStatus().toUpperCase() : "RUN";
        Instant now = Instant.now();

        if (!previousStatus.equals(normalizedNewStatus)) {
            MachineStatusHistory history = MachineStatusHistory.builder()
                    .machineStatus(machine)
                    .currentStatus(previousStatus)
                    .newStatus(normalizedNewStatus)
                    .updateDate(now)
                    .build();
            machineStatusHistoryRepository.save(history);
        }

        machine.setStatus(normalizedNewStatus);
        machine.setUpdateDate(now);
        MachineStatus saved = machineStatusRepository.save(machine);
        return toDto(saved);
    }

    private MachineStatusDto toDto(MachineStatus entity) {
        return MachineStatusDto.builder()
                .id(entity.getId())
                .ipAddress(entity.getIpAddress())
                .machineName(entity.getMachineName())
                .productName(entity.getProductName())
                .productType(entity.getProductType())
                .lineName(entity.getLineName())
                .groupName(entity.getGroupName())
                .step(entity.getStep())
                .status(entity.getStatus() != null ? entity.getStatus().toUpperCase() : "RUN")
                .updateDate(entity.getUpdateDate())
                .build();
    }

    private MachineStatusSummaryDto computeSummary(List<MachineStatusDto> machines) {
        long total = machines.size();
        long run = 0;
        long idle = 0;
        long stop = 0;
        long error = 0;

        for (MachineStatusDto m : machines) {
            switch (m.getStatus()) {
                case "RUN" -> run++;
                case "IDLE" -> idle++;
                case "STOP" -> stop++;
                case "ERROR" -> error++;
                default -> { }
            }
        }

        return MachineStatusSummaryDto.builder()
                .total(total)
                .run(run)
                .idle(idle)
                .stop(stop)
                .error(error)
                .build();
    }

    private Comparator<MachineStatusDto> resolveComparator(String sortBy) {
        if ("name".equalsIgnoreCase(sortBy)) {
            return Comparator.comparing(m -> nullSafe(m.getMachineName()), String.CASE_INSENSITIVE_ORDER);
        }
        if ("ip".equalsIgnoreCase(sortBy)) {
            return Comparator.comparing(m -> nullSafe(m.getIpAddress()), String.CASE_INSENSITIVE_ORDER);
        }
        if ("status".equalsIgnoreCase(sortBy)) {
            return Comparator.comparingInt(m -> STATUS_PRIORITY.getOrDefault(m.getStatus(), 99));
        }
        return Comparator.comparing(MachineStatusDto::getId, Comparator.nullsLast(Comparator.naturalOrder()));
    }

    private boolean isAllOrBlank(String value) {
        return value == null || value.isBlank() || "all".equalsIgnoreCase(value.trim());
    }

    private String nullSafe(String s) {
        return s == null ? "" : s;
    }
}

