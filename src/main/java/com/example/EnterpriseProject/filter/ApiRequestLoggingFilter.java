package com.example.EnterpriseProject.filter;

import com.example.EnterpriseProject.entity.ApiRequestLog;
import com.example.EnterpriseProject.repository.ApiRequestLogRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

@Slf4j
@Component
@Order(Ordered.LOWEST_PRECEDENCE - 10)
@RequiredArgsConstructor
public class ApiRequestLoggingFilter extends OncePerRequestFilter {

    private static final int MAX_BODY_LENGTH = 20_000;

    private final ApiRequestLogRepository apiRequestLogRepository;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        if (path == null || !path.startsWith("/api/")) {
            return true;
        }
        // Chỉ log các request JSON gửi từ máy móc trong xưởng, bỏ qua các API quản trị/web UI
        if (path.startsWith("/api/api-request-logs")
                || path.startsWith("/api/auth")
                || path.startsWith("/api/access-control")) {
            return true;
        }
        String contentType = request.getContentType();
        return contentType == null || !contentType.toLowerCase().contains("application/json");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        ContentCachingRequestWrapper wrappedRequest = new ContentCachingRequestWrapper(request, MAX_BODY_LENGTH);
        ContentCachingResponseWrapper wrappedResponse = new ContentCachingResponseWrapper(response);

        Instant requestTime = Instant.now();
        long startNs = System.nanoTime();

        try {
            filterChain.doFilter(wrappedRequest, wrappedResponse);
        } finally {
            long processingTimeMs = (System.nanoTime() - startNs) / 1_000_000L;
            try {
                saveLog(wrappedRequest, wrappedResponse, requestTime, processingTimeMs);
            } catch (Exception ex) {
                log.warn("Failed to persist API request log: {}", ex.getMessage());
            }
            wrappedResponse.copyBodyToResponse();
        }
    }

    private void saveLog(
            ContentCachingRequestWrapper request,
            ContentCachingResponseWrapper response,
            Instant requestTime,
            long processingTimeMs
    ) {
        String uri = request.getRequestURI();
        String query = request.getQueryString();
        String fullUrl = query != null ? uri + "?" + query : uri;
        if (fullUrl.length() > 500) {
            fullUrl = fullUrl.substring(0, 500);
        }

        String[] segments = uri.replaceFirst("^/api/?", "").split("/");
        String area = "API";
        String controller = segments.length > 0 && !segments[0].isEmpty() ? segments[0] : "root";
        String action = segments.length > 1 && !segments[1].isEmpty() ? segments[1] : request.getMethod();

        int statusCode = response.getStatus();
        HttpStatus resolved = HttpStatus.resolve(statusCode);
        String statusText = resolved != null ? resolved.getReasonPhrase() : String.valueOf(statusCode);

        String reqBody = extractBody(request.getContentAsByteArray());
        String resBody = extractBody(response.getContentAsByteArray());

        ApiRequestLog entry = ApiRequestLog.builder()
                .clientIp(resolveClientIp(request))
                .method(request.getMethod())
                .url(fullUrl)
                .statusCode(statusCode)
                .statusText(statusText)
                .requestTime(requestTime)
                .processingTimeMs(processingTimeMs)
                .area(area)
                .controller(controller)
                .action(action)
                .requestBody(reqBody)
                .responseBody(resBody)
                .build();

        apiRequestLogRepository.save(entry);
    }

    private String resolveClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private String extractBody(byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            return null;
        }
        String text = new String(bytes, StandardCharsets.UTF_8);
        return text.length() > MAX_BODY_LENGTH ? text.substring(0, MAX_BODY_LENGTH) : text;
    }
}

