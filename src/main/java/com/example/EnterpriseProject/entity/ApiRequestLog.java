package com.example.EnterpriseProject.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/**
 * Nhật ký lịch sử gọi API (HTTP Request / Response Log)
 */
@Entity
@Table(
        name = "api_request_logs",
        indexes = {
                @Index(name = "idx_arl_request_time", columnList = "request_time"),
                @Index(name = "idx_arl_client_ip", columnList = "client_ip"),
                @Index(name = "idx_arl_controller", columnList = "controller"),
                @Index(name = "idx_arl_area", columnList = "area")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ApiRequestLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "client_ip", length = 45)
    private String clientIp;

    @Column(name = "method", length = 10)
    private String method;

    @Column(name = "url", length = 500)
    private String url;

    @Column(name = "status_code")
    private Integer statusCode;

    @Column(name = "status_text", length = 50)
    private String statusText;

    @Column(name = "request_time")
    private Instant requestTime;

    @Column(name = "processing_time_ms")
    private Long processingTimeMs;

    @Column(name = "area", length = 50)
    private String area;

    @Column(name = "controller", length = 100)
    private String controller;

    @Column(name = "action", length = 100)
    private String action;

    @Column(name = "request_body", columnDefinition = "LONGTEXT")
    private String requestBody;

    @Column(name = "response_body", columnDefinition = "LONGTEXT")
    private String responseBody;
}

