package com.tutorsync.payment.service;

import com.tutorsync.payment.client.BookingClient;
import com.tutorsync.payment.dto.InitiatePaymentRequest;
import com.tutorsync.payment.dto.PaymentResponse;
import com.tutorsync.payment.entity.PaymentEntity;
import com.tutorsync.payment.entity.PaymentStatus;
import com.tutorsync.payment.gateway.PaymentGateway;
import com.tutorsync.payment.repository.PaymentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentRepository paymentRepository;
    @Mock
    private BookingClient bookingClient;
    @Mock
    private PaymentGateway paymentGateway;
    @Mock
    private KafkaTemplate<String, String> kafkaTemplate;

    @InjectMocks
    private PaymentService paymentService;

    @Test
    void processPayment_duplicateIdempotencyKey_returnsExistingWithoutRecharging() {
        UUID studentId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();

        PaymentEntity existing = PaymentEntity.builder()
                .id(paymentId)
                .studentId(studentId)
                .amount(new BigDecimal("50.00"))
                .status(PaymentStatus.COMPLETED)
                .idempotencyKey("idem-123")
                .build();

        InitiatePaymentRequest req = new InitiatePaymentRequest();
        req.setBookingId(UUID.randomUUID());
        req.setIdempotencyKey("idem-123");

        when(paymentRepository.findByIdempotencyKey("idem-123")).thenReturn(Optional.of(existing));

        PaymentResponse res = paymentService.processPayment(studentId, req);

        assertThat(res.getId()).isEqualTo(paymentId);
        verifyNoInteractions(paymentGateway);
        verifyNoInteractions(bookingClient);
    }

    @Test
    void processPayment_newRequest_chargesGatewayCalculatesFeeAndConfirmsBooking() {
        UUID studentId = UUID.randomUUID();
        UUID tutorId = UUID.randomUUID();
        UUID bookingId = UUID.randomUUID();

        InitiatePaymentRequest req = new InitiatePaymentRequest();
        req.setBookingId(bookingId);
        req.setIdempotencyKey("idem-456");

        when(paymentRepository.findByIdempotencyKey("idem-456")).thenReturn(Optional.empty());
        when(bookingClient.getBooking(bookingId)).thenReturn(
                new BookingClient.BookingSummary(bookingId, studentId, tutorId, new BigDecimal("100.00"), "PENDING_PAYMENT"));
        when(paymentRepository.existsByBookingIdAndStatus(bookingId, PaymentStatus.COMPLETED)).thenReturn(false);
        when(paymentGateway.charge(new BigDecimal("100.00"), "USD", "idem-456"))
                .thenReturn(new PaymentGateway.PaymentGatewayResult(true, "MOCK-TXN-1", "Approved"));
        when(paymentGateway.providerName()).thenReturn("MOCK_GATEWAY");
        when(paymentRepository.save(any(PaymentEntity.class))).thenAnswer(inv -> {
            PaymentEntity p = inv.getArgument(0);
            p.setId(UUID.randomUUID());
            return p;
        });

        PaymentResponse res = paymentService.processPayment(studentId, req);

        assertThat(res.getStatus()).isEqualTo(PaymentStatus.COMPLETED);
        assertThat(res.getPlatformFee()).isEqualByComparingTo("10.00");
        assertThat(res.getTutorEarnings()).isEqualByComparingTo("90.00");
        verify(bookingClient).confirmBooking(bookingId);
    }
}
