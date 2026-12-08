package com.tutorsync.payment.dto;

import com.tutorsync.payment.entity.PaymentStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentResponse {
    private UUID id;
    private UUID bookingId;
    private UUID studentId;
    private UUID tutorId;
    private BigDecimal amount;
    private BigDecimal platformFee;
    private BigDecimal tutorEarnings;
    private String currency;
    private String provider;
    private String providerReference;
    private String idempotencyKey;
    private PaymentStatus status;
    private Instant createdAt;
}
