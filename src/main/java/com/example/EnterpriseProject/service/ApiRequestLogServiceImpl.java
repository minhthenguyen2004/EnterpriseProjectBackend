package com.example.EnterpriseProject.service;

import com.example.EnterpriseProject.entity.ApiRequestLog;
import com.example.EnterpriseProject.payload.dto.apilog.ApiRequestLogFilterOptionsDto;
import com.example.EnterpriseProject.payload.dto.apilog.ApiRequestLogItemDto;
import com.example.EnterpriseProject.payload.dto.apilog.ApiRequestLogResponseDto;
import com.example.EnterpriseProject.repository.ApiRequestLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ApiRequestLogServiceImpl implements ApiRequestLogService {

    private static final ZoneId APP_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter DISPLAY_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS").withZone(APP_ZONE);

    private final ApiRequestLogRepository apiRequestLogRepository;

    @Override
    public ApiRequestLogFilterOptionsDto getFilterOptions() {
        return ApiRequestLogFilterOptionsDto.builder()
                .areas(apiRequestLogRepository.findDistinctAreas())
                .controllers(apiRequestLogRepository.findDistinctControllers())
                .actions(apiRequestLogRepository.findDistinctActions())
                .clientIps(apiRequestLogRepository.findDistinctClientIps())
                .build();
    }

    @Override
    public ApiRequestLogResponseDto queryLogs(
            String dateTime,
            String area,
            String controller,
            String action,
            String clientIp,
            Integer topLimit
    ) {
        Instant startTime = parseDateTime(dateTime);
        int limit = (topLimit != null && topLimit > 0) ? Math.min(topLimit, 1000) : 100;

        List<ApiRequestLog> rows = apiRequestLogRepository.findByFilterCriteria(
                startTime,
                normalizeFilter(area),
                normalizeFilter(controller),
                normalizeFilter(action),
                normalizeFilter(clientIp),
                PageRequest.of(0, limit)
        );

        List<ApiRequestLogItemDto> items = rows.stream()
                .filter(this::isMachineJsonRequest)
                .map(this::toDto)
                .toList();

        long totalCount = items.size();
        long successCount = items.stream()
                .filter(item -> item.getStatusCode() != null && item.getStatusCode() >= 200 && item.getStatusCode() < 400)
                .count();
        long errorCount = totalCount - successCount;
        long avgProcessingTimeMs = totalCount > 0
                ? Math.round(items.stream()
                        .mapToLong(item -> item.getProcessingTimeMs() != null ? item.getProcessingTimeMs() : 0L)
                        .average()
                        .orElse(0.0))
                : 0L;

        return ApiRequestLogResponseDto.builder()
                .logs(items)
                .totalCount(totalCount)
                .successCount(successCount)
                .errorCount(errorCount)
                .avgProcessingTimeMs(avgProcessingTimeMs)
                .build();
    }

    private boolean isMachineJsonRequest(ApiRequestLog entity) {
        String url = entity.getUrl() != null ? entity.getUrl() : "";
        if (url.startsWith("/api/auth") || url.startsWith("/api/access-control") || url.startsWith("/api/api-request-logs")) {
            return false;
        }
        String body = entity.getRequestBody() != null ? entity.getRequestBody().trim() : "";
        return body.startsWith("{") || body.startsWith("[");
    }

    private ApiRequestLogItemDto toDto(ApiRequestLog entity) {
        return ApiRequestLogItemDto.builder()
                .id(entity.getId())
                .clientIp(entity.getClientIp())
                .method(entity.getMethod())
                .url(entity.getUrl())
                .statusCode(entity.getStatusCode())
                .statusText(entity.getStatusText())
                .requestTime(entity.getRequestTime() != null ? DISPLAY_FMT.format(entity.getRequestTime()) : "-")
                .processingTimeMs(entity.getProcessingTimeMs())
                .area(entity.getArea())
                .controller(entity.getController())
                .action(entity.getAction())
                .requestBody(entity.getRequestBody())
                .responseBody(entity.getResponseBody())
                .build();
    }

    private String normalizeFilter(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        if (trimmed.isEmpty() || "ALL".equalsIgnoreCase(trimmed)) {
            return null;
        }
        return trimmed;
    }

    private Instant parseDateTime(String dateTime) {
        if (dateTime == null || dateTime.trim().isEmpty()) {
            return null;
        }
        try {
            return LocalDateTime.parse(dateTime.trim()).atZone(APP_ZONE).toInstant();
        } catch (Exception e) {
            return null;
        }
    }
}

