package com.secondhand.controller;

import com.secondhand.common.ApiResponse;
import com.secondhand.dto.FinanceBackupRequest;
import com.secondhand.dto.FinanceBackupResponse;
import com.secondhand.service.FinanceAuthService;
import com.secondhand.service.FinanceBackupService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/finance/backup")
public class FinanceBackupController {
    private final FinanceAuthService authService;
    private final FinanceBackupService backupService;

    public FinanceBackupController(FinanceAuthService authService, FinanceBackupService backupService) {
        this.authService = authService;
        this.backupService = backupService;
    }

    @GetMapping
    public ApiResponse<FinanceBackupResponse> get(
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        Long userId = authService.requireUser(authorization).getId();
        return ApiResponse.ok(backupService.get(userId));
    }

    @PutMapping
    public ApiResponse<FinanceBackupResponse> save(
            @Valid @RequestBody FinanceBackupRequest request,
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        Long userId = authService.requireUser(authorization).getId();
        return ApiResponse.ok(backupService.save(userId, request));
    }
}
