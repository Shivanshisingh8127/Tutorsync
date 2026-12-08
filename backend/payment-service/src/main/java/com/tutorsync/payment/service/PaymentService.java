package com.tutorsync.payment.service;

import com.tutorsync.common.exception.BusinessException;
import com.tutorsync.common.exception.ConflictException;
import com.tutorsync.common.exception.ForbiddenException;
import com.tutorsync.common.exception.ResourceNotFoundException;
import com.tutorsync.common.security.UserRole;
import com.tutorsync.payment.client.BookingClient;
import com.tutorsync.payment.dto.AdminDashboardResponse;
import com.tutorsync.payment.dto.InitiatePaymentRequest;
import com.tutorsync.payment.dto.PaymentResponse;
import com.tutorsync.payment.entity.PaymentEntity;
import com.tutorsync.payment.entity.PaymentStatus;
import com.tutorsync.payment.gateway.PaymentGateway;
import com.tutorsync.payment.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private static final BigDecimal PLATFORM_FEE_RATE = new BigDecimal("0.10");

    private final PaymentRepository paymentRepository;
    private final BookingClient bookingClient;
    private final PaymentGateway paymentGateway;
    private final KafkaTemplate<String, String> kafkaTemplate;

    @Transactional
    public PaymentResponse processPayment(UUID studentUserId, InitiatePaymentRequest request) {
        // Idempotency control: return existing transaction if already processed with this key
        Optional<PaymentEntity> existing = paymentRepository.findByIdempotencyKey(request.getIdempotencyKey());
        if (existing.isPresent()) {
            return toResponse(existing.get());
        }

        BookingClient.BookingSummary booking = bookingClient.getBooking(request.getBookingId());
        if (!booking.studentId().equals(studentUserId)) {
            throw new ForbiddenException("You can only pay for your own bookings");
        }
        if ("CANCELLED".equalsIgnoreCase(booking.status())) {
            throw new BusinessException("Cannot pay for a cancelled booking");
        }
        if (paymentRepository.existsByBookingIdAndStatus(booking.id(), PaymentStatus.COMPLETED)) {
            throw new ConflictException("This booking has already been paid");
        }

        BigDecimal amount = booking.totalAmount();
        BigDecimal platformFee = amount.multiply(PLATFORM_FEE_RATE).setScale(2, RoundingMode.HALF_UP);
        BigDecimal tutorEarnings = amount.subtract(platformFee);
        String currency = request.getCurrency() != null ? request.getCurrency().toUpperCase() : "USD";

        PaymentGateway.PaymentGatewayResult result =
                paymentGateway.charge(amount, currency, request.getIdempotencyKey());

        PaymentEntity payment = paymentRepository.save(PaymentEntity.builder()
                .bookingId(booking.id())
                .studentId(booking.studentId())
                .tutorId(booking.tutorId())
                .amount(amount)
                .platformFee(platformFee)
                .tutorEarnings(tutorEarnings)
                .currency(currency)
                .provider(paymentGateway.providerName())
                .providerReference(result.providerReference())
                .idempotencyKey(request.getIdempotencyKey())
                .status(result.success() ? PaymentStatus.COMPLETED : PaymentStatus.FAILED)
                .build());

        if (result.success()) {
            confirmBooking(booking.id());
        }

        return toResponse(payment);
    }

    @Transactional(readOnly = true)
    public Page<PaymentResponse> getHistory(UUID userId, UserRole role, Pageable pageable) {
        if (role == UserRole.ADMIN) {
            return paymentRepository.findAll(pageable).map(this::toResponse);
        }
        Page<PaymentEntity> page = (role == UserRole.TUTOR)
                ? paymentRepository.findByTutorIdOrderByCreatedAtDesc(userId, pageable)
                : paymentRepository.findByStudentIdOrderByCreatedAtDesc(userId, pageable);
        return page.map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public PaymentResponse getPayment(UUID id, UUID requesterId, UserRole role) {
        PaymentEntity payment = paymentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payment", id));
        if (role != UserRole.ADMIN
                && !payment.getStudentId().equals(requesterId)
                && !payment.getTutorId().equals(requesterId)) {
            throw new ForbiddenException("Access denied to this payment record");
        }
        return toResponse(payment);
    }

    @Transactional(readOnly = true)
    public BigDecimal getTutorEarnings(UUID tutorUserId) {
        return paymentRepository.sumTutorEarnings(tutorUserId);
    }

    @Transactional
    public PaymentResponse refundPayment(UUID paymentId) {
        PaymentEntity payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment", paymentId));
        if (payment.getStatus() != PaymentStatus.COMPLETED) {
            throw new BusinessException("Only completed payments can be refunded");
        }
        paymentGateway.refund(payment.getProviderReference(), payment.getAmount());
        payment.setStatus(PaymentStatus.REFUNDED);
        return toResponse(paymentRepository.save(payment));
    }

    @Transactional(readOnly = true)
    public AdminDashboardResponse getAdminDashboard() {
        return AdminDashboardResponse.builder()
                .totalRevenue(paymentRepository.sumTotalRevenue())
                .completedTransactions(paymentRepository.countByStatus(PaymentStatus.COMPLETED))
                .refundedTransactions(paymentRepository.countByStatus(PaymentStatus.REFUNDED))
                .totalTransactions(paymentRepository.count())
                .build();
    }

    private void confirmBooking(UUID bookingId) {
        try {
            bookingClient.confirmBooking(bookingId);
        } catch (Exception ex) {
            log.warn("Synchronous booking confirmation fallback failed for {}: {}", bookingId, ex.getMessage());
        }
        try {
            kafkaTemplate.send("payment.completed", bookingId.toString());
        } catch (Exception ex) {
            log.warn("Kafka payment.completed event could not be published (non-fatal): {}", ex.getMessage());
        }
    }

    private PaymentResponse toResponse(PaymentEntity p) {
        return PaymentResponse.builder()
                .id(p.getId())
                .bookingId(p.getBookingId())
                .studentId(p.getStudentId())
                .tutorId(p.getTutorId())
                .amount(p.getAmount())
                .platformFee(p.getPlatformFee())
                .tutorEarnings(p.getTutorEarnings())
                .currency(p.getCurrency())
                .provider(p.getProvider())
                .providerReference(p.getProviderReference())
                .idempotencyKey(p.getIdempotencyKey())
                .status(p.getStatus())
                .createdAt(p.getCreatedAt())
                .build();
    }
}
