package com.example.EnterpriseProject.payload.dto.apilog;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApiRequestLogFilterOptionsDto {
    private List<String> areas;
    private List<String> controllers;
    private List<String> actions;
    private List<String> clientIps;
}

