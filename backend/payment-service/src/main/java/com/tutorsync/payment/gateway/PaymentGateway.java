package com.tutorsync.payment.gateway;

import java.math.BigDecimal;

/**
 * Payment gateway abstraction allowing seamless replacement of the development
 * MockPaymentGateway with Stripe, Razorpay, or PayPal in production.
 */
public interface PaymentGateway {
    PaymentGatewayResult charge(BigDecimal amount, String currency, String idempotencyKey);
    boolean refund(String providerReference, BigDecimal amount);
    String providerName();

    record PaymentGatewayResult(boolean success, String providerReference, String message) {
    }
}
