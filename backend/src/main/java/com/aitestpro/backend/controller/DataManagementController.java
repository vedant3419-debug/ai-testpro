package com.aitestpro.backend.controller;

import com.aitestpro.backend.dto.datamanagement.DataOperationLogResponse;
import com.aitestpro.backend.dto.datamanagement.DatabaseVerificationResponse;
import com.aitestpro.backend.service.DataOperationLogService;
import com.aitestpro.backend.service.DatabaseVerificationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/data-management")
public class DataManagementController {

    private final DatabaseVerificationService databaseVerificationService;
    private final DataOperationLogService dataOperationLogService;

    public DataManagementController(
            DatabaseVerificationService databaseVerificationService,
            DataOperationLogService dataOperationLogService
    ) {
        this.databaseVerificationService = databaseVerificationService;
        this.dataOperationLogService = dataOperationLogService;
    }

    @GetMapping("/verification")
    public DatabaseVerificationResponse verification() {
        return databaseVerificationService.verify();
    }

    @GetMapping("/operations")
    public List<DataOperationLogResponse> operations() {
        return dataOperationLogService.listRecent();
    }
}
