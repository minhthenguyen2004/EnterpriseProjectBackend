package com.example.EnterpriseProject.payload.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MachineAuditLogDto {
    private Long id;
    private String timestamp;
    private String operatorId;
    private String operatorName;
    private String action;
    private String targetTable;
    private String recordId;
    private String description;
    private DiffDto diff;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DiffDto {
        private Object before;
        private Object after;
    }
}

