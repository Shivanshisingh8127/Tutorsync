package com.tutorsync.payment.controller;

import com.tutorsync.common.dto.ApiResponse;
import com.tutorsync.common.security.SecurityConstants;
import com.tutorsync.common.security.UserRole;
import com.tutorsync.payment.dto.InitiatePaymentRequest;
import com.tutorsync.payment.dto.PaymentResponse;
import com.tutorsync.payment.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.UUID;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
@Tag(name = "Payments", description = "Idempotent payment processing, history, and tutor earnings")
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Process a payment for a booking (idempotent)")
    public ResponseEntity<ApiResponse<PaymentResponse>> pay(
            @RequestHeader(SecurityConstants.HEADER_USER_ID) UUID studentUserId,
            @Valid @RequestBody InitiatePaymentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Payment processed", paymentService.processPayment(studentUserId, request)));
    }

    @GetMapping("/history")
    @Operation(summary = "Get payment history for current student, tutor, or admin")
    public ResponseEntity<ApiResponse<Page<PaymentResponse>>> history(
            @RequestHeader(SecurityConstants.HEADER_USER_ID) UUID userId,
            @RequestHeader(SecurityConstants.HEADER_USER_ROLE) UserRole role,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(paymentService.getHistory(userId, role, pageable)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get payment details by ID")
    public ResponseEntity<ApiResponse<PaymentResponse>> getPayment(
            @PathVariable UUID id,
            @RequestHeader(SecurityConstants.HEADER_USER_ID) UUID userId,
            @RequestHeader(SecurityConstants.HEADER_USER_ROLE) UserRole role) {
        return ResponseEntity.ok(ApiResponse.ok(paymentService.getPayment(id, userId, role)));
    }

    @GetMapping("/earnings")
    @PreAuthorize("hasRole('TUTOR')")
    @Operation(summary = "Get total completed earnings for current tutor")
    public ResponseEntity<ApiResponse<BigDecimal>> earnings(
            @RequestHeader(SecurityConstants.HEADER_USER_ID) UUID tutorUserId) {
        return ResponseEntity.ok(ApiResponse.ok(paymentService.getTutorEarnings(tutorUserId)));
    }

    @PostMapping("/{id}/refund")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Refund a completed payment (admin only)")
    public ResponseEntity<ApiResponse<PaymentResponse>> refund(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok("Payment refunded", paymentService.refundPayment(id)));
    }
}
