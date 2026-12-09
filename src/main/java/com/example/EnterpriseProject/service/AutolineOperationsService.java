package com.example.EnterpriseProject.service;

import com.example.EnterpriseProject.payload.dto.autoline.AutolineOperationLookupDto;

public interface AutolineOperationsService {

    AutolineOperationLookupDto lookupOperationHistory(String query);
}

