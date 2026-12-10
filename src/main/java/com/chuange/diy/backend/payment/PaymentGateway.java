package com.chuange.diy.backend.payment;

import com.chuange.diy.backend.model.db.ShopOrder;
import com.chuange.diy.backend.model.db.ShopOrderItem;

import java.util.List;
import java.util.Map;

public interface PaymentGateway {

    String providerCode();

    CheckoutSessionResult createCheckoutSession(ShopOrder order, List<ShopOrderItem> items);

    PaymentQueryResult queryPayment(ShopOrder order);

    WebhookVerificationResult parseAndVerifyWebhook(String rawBody, Map<String, String> headers);

    record CheckoutSessionResult(
            String provider,
            String providerTransactionId,
            String checkoutUrl,
            String status
    ) {}

    record PaymentQueryResult(
            boolean paid,
            String providerTransactionId,
            String rawStatus
    ) {}

    record WebhookVerificationResult(
            boolean verified,
            String orderNo,
            String providerTransactionId,
            boolean paid,
            String rawStatus
    ) {}
}
