package com.tutorsync.payment.controller;

import com.tutorsync.common.dto.ApiResponse;
import com.tutorsync.common.security.UserRole;
import com.tutorsync.payment.dto.AdminDashboardResponse;
import com.tutorsync.payment.dto.PaymentResponse;
import com.tutorsync.payment.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin - Payments", description = "Admin platform revenue dashboard and transaction monitoring")
public class AdminPaymentController {

    private final PaymentService paymentService;

    @GetMapping("/dashboard")
    @Operation(summary = "Get platform revenue and transaction metrics")
    public ResponseEntity<ApiResponse<AdminDashboardResponse>> dashboard() {
        return ResponseEntity.ok(ApiResponse.ok(paymentService.getAdminDashboard()));
    }

    @GetMapping("/transactions")
    @Operation(summary = "List all platform payment transactions")
    public ResponseEntity<ApiResponse<Page<PaymentResponse>>> transactions(
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(paymentService.getHistory(null, UserRole.ADMIN, pageable)));
    }
}
