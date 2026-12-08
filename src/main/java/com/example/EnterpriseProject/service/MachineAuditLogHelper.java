package com.example.EnterpriseProject.service;

import com.example.EnterpriseProject.entity.ActionLog;
import com.example.EnterpriseProject.entity.MachineConfig;
import com.example.EnterpriseProject.entity.User;
import com.example.EnterpriseProject.payload.dto.MachineAuditLogDto;
import com.example.EnterpriseProject.repository.ActionLogRepository;
import com.example.EnterpriseProject.repository.UserRepository;
import com.example.EnterpriseProject.security.services.UserDetailsImpl;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class MachineAuditLogHelper {

    private static final DateTimeFormatter TS_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());

    private final ActionLogRepository actionLogRepository;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;

    public String currentOperatorLabel() {
        OperatorIdentity op = resolveCurrentOperator();
        return op.employeeId + " - " + op.userName;
    }

    public void recordAction(
            MachineConfig machine,
            String actionType,
            String tableName,
            Object recordId,
            Object beforeSnapshot,
            Object afterSnapshot,
            String description
    ) {
        OperatorIdentity op = resolveCurrentOperator();

        ActionLog log = ActionLog.builder()
                .employeeId(op.employeeId)
                .userName(op.userName)
                .actionType(actionType)
                .category("MACHINE_CONFIG")
                .tableName(tableName)
                .recordId(recordId != null ? String.valueOf(recordId) : null)
                .productName(machine != null ? machine.getProductName() : null)
                .productType(machine != null ? machine.getProductType() : null)
                .lineName(machine != null ? machine.getLineName() : null)
                .step(machine != null ? machine.getStep() : null)
                .machineName(machine != null ? machine.getMachineName() : null)
                .groupName(machine != null ? machine.getGroupName() : null)
                .oldValues(toJson(beforeSnapshot))
                .newValues(toJson(afterSnapshot))
                .description(description)
                .status("SUCCESS")
                .createdAt(Instant.now())
                .build();

        actionLogRepository.save(log);
    }

    public Map<String, Object> snapshotMachine(MachineConfig entity) {
        if (entity == null) return null;
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("customer", entity.getCustomer());
        map.put("factory", entity.getFactory());
        map.put("floor", entity.getFloor());
        map.put("productName", entity.getProductName());
        map.put("productType", entity.getProductType());
        map.put("lineName", entity.getLineName());
        map.put("groupName", entity.getGroupName());
        map.put("step", entity.getStep());
        map.put("machineName", entity.getMachineName());
        map.put("stationIp", entity.getStationIp());
        map.put("hostName", entity.getHostName());
        map.put("description", entity.getDescription());
        map.put("isActive", entity.isActive());
        return map;
    }

    public MachineAuditLogDto toDto(ActionLog log) {
        return MachineAuditLogDto.builder()
                .id(log.getId())
                .timestamp(log.getCreatedAt() != null ? TS_FORMATTER.format(log.getCreatedAt()) : "")
                .operatorId(log.getEmployeeId() != null ? log.getEmployeeId() : "SYSTEM")
                .operatorName(log.getUserName() != null ? log.getUserName() : "System")
                .action(log.getActionType())
                .targetTable(log.getTableName())
                .recordId(log.getRecordId())
                .description(log.getDescription())
                .diff(MachineAuditLogDto.DiffDto.builder()
                        .before(parseJson(log.getOldValues()))
                        .after(parseJson(log.getNewValues()))
                        .build())
                .build();
    }

    public Map<String, Object> parseJsonAsMap(String json) {
        Object parsed = parseJson(json);
        if (parsed instanceof Map<?, ?> rawMap) {
            Map<String, Object> result = new LinkedHashMap<>();
            rawMap.forEach((k, v) -> result.put(String.valueOf(k), v));
            return result;
        }
        return Collections.emptyMap();
    }

    private String toJson(Object value) {
        if (value == null) return null;
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception ex) {
            return String.valueOf(value);
        }
    }

    private Object parseJson(String json) {
        if (json == null || json.isBlank()) return null;
        try {
            return objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
        } catch (Exception ex) {
            return json;
        }
    }

    private OperatorIdentity resolveCurrentOperator() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UserDetailsImpl details) {
            String empId = details.getCardId() != null && !details.getCardId().isBlank()
                    ? details.getCardId()
                    : details.getUsername();
            String displayName = userRepository.findByUsername(details.getUsername())
                    .map(User::getFullName)
                    .filter(name -> name != null && !name.isBlank())
                    .orElse(details.getUsername());
            return new OperatorIdentity(empId, displayName);
        }
        return new OperatorIdentity("SYSTEM", "System");
    }

    private record OperatorIdentity(String employeeId, String userName) {}
}

