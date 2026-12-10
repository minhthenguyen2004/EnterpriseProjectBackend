package com.example.EnterpriseProject.controller;

import com.example.EnterpriseProject.payload.dto.apilog.ApiRequestLogFilterOptionsDto;
import com.example.EnterpriseProject.payload.dto.apilog.ApiRequestLogResponseDto;
import com.example.EnterpriseProject.service.ApiRequestLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/api-request-logs")
@RequiredArgsConstructor
public class ApiRequestLogController {

    private final ApiRequestLogService apiRequestLogService;

    @GetMapping("/filters")
    public ResponseEntity<Map<String, Object>> getFilterOptions() {
        ApiRequestLogFilterOptionsDto data = apiRequestLogService.getFilterOptions();
        return ResponseEntity.ok(Map.of(
                "status", 0,
                "message", "Success",
                "data", data
        ));
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> queryLogs(
            @RequestParam(required = false) String dateTime,
            @RequestParam(required = false) String area,
            @RequestParam(required = false) String controller,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String clientIp,
            @RequestParam(required = false, defaultValue = "100") Integer topLimit
    ) {
        ApiRequestLogResponseDto data = apiRequestLogService.queryLogs(
                dateTime, area, controller, action, clientIp, topLimit
        );
        return ResponseEntity.ok(Map.of(
                "status", 0,
                "message", "Success",
                "data", data
        ));
    }
}

