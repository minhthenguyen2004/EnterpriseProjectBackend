package com.example.EnterpriseProject.payload.dto.control;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ActionLogPageResponseDto {
    private List<ActionLogItemDto> items;
    private long totalRecords;
    private int totalPages;
    private int currentPage;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ActionLogItemDto {
        private String id;
        private Long rawId;
        private String timestamp;
        private String operatorId;
        private String actionType;
        private String subsystem;
        private String targetTable;
        private String targetType;
        private String targetCode;
        private String description;
        private String status;
        private boolean canRestore;
        private MetadataDto metadata;
        private DiffDto diff;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MetadataDto {
        private String clientIp;
        private String hostname;
        private String sessionId;
        private String spName;
        private long latencyMs;
        private Map<String, Object> requestPayload;
        private Map<String, Object> responseBody;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DiffDto {
        private Map<String, Object> beforeState;
        private Map<String, Object> afterState;
        private List<String> changedFields;
    }
}

