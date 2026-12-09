package com.example.EnterpriseProject.controller;

import com.example.EnterpriseProject.payload.dto.autoline.AutolineOperationLookupDto;
import com.example.EnterpriseProject.payload.output.DataResponse;
import com.example.EnterpriseProject.service.AutolineOperationsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Autoline Operations", description = "Endpoints for looking up serial number / carrier routing operation history")
@RestController
@RequestMapping("/api/autoline-operations")
@RequiredArgsConstructor
public class AutolineOperationsController {

    private final AutolineOperationsService autolineOperationsService;

    @Operation(summary = "Lookup operation history by SN, Carrier Code, or Keypart")
    @GetMapping("/lookup")
    public ResponseEntity<DataResponse<AutolineOperationLookupDto>> lookup(
            @RequestParam String query
    ) {
        return ResponseEntity.ok(DataResponse.ok(autolineOperationsService.lookupOperationHistory(query)));
    }
}

