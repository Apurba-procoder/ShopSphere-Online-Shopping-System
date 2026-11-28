package com.shopsphere.payment.adapter;

import com.shopsphere.payment.entity.PaymentTransaction;

import java.math.BigDecimal;
import java.util.UUID;

public class MockPaymentGateway {

    public record AuthorizationResponse(
            boolean successful,
            String authorizationReference,
            String failureReason
    ) {}

    // FR-PM-05 & FR-PM-06: Deterministic simulation test control
    public static AuthorizationResponse processAuthorization(
            String idempotencyKey,
            BigDecimal amount,
            PaymentTransaction.MockPaymentMethod method,
            boolean simulateSuccess
    ) {
        if (simulateSuccess) {
            String ref = "TXN-OK-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            return new AuthorizationResponse(true, ref, null);
        } else {
            return new AuthorizationResponse(false, null, "SIMULATED_DECLINED_BY_USER");
        }
    }

    // FR-PM-11: Simulated internal refund
    public static AuthorizationResponse processRefund(String originalAuthRef, BigDecimal amount) {
        String refundRef = "REFUND-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        return new AuthorizationResponse(true, refundRef, null);
    }
}
