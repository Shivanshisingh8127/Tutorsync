package com.tutorsync.payment.gateway;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Clearly marked development mock payment provider.
 */
@Slf4j
@Component
public class MockPaymentGateway implements PaymentGateway {

    @Override
    public PaymentGatewayResult charge(BigDecimal amount, String currency, String idempotencyKey) {
        String ref = "MOCK-TXN-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase();
        log.info("[MOCK PAYMENT] Charged {} {} (idempotencyKey={}, ref={})", amount, currency, idempotencyKey, ref);
        return new PaymentGatewayResult(true, ref, "Mock payment approved");
    }

    @Override
    public boolean refund(String providerReference, BigDecimal amount) {
        log.info("[MOCK PAYMENT] Refunded {} for ref={}", amount, providerReference);
        return true;
    }

    @Override
    public String providerName() {
        return "MOCK_GATEWAY";
    }
}
