package com.example.EnterpriseProject.payload.dto.apilog;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApiRequestLogItemDto {
    private Long id;
    private String clientIp;
    private String method;
    private String url;
    private Integer statusCode;
    private String statusText;
    private String requestTime;
    private Long processingTimeMs;
    private String area;
    private String controller;
    private String action;
    private String requestBody;
    private String responseBody;
}

