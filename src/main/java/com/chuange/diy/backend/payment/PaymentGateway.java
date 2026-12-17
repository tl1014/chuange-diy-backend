package com.chuange.diy.backend.payment;

import com.chuange.diy.backend.model.db.ShopOrder;
import com.chuange.diy.backend.model.db.ShopOrderItem;

import java.util.List;
import java.util.Map;

public interface PaymentGateway {

    String providerCode();

    IframeTokenResult createIframeToken(ShopOrder order);

    IframePaymentResult submitIframePayment(ShopOrder order,
                                            List<ShopOrderItem> items,
                                            String cardToken,
                                            String paymentMethod);

    PaymentQueryResult queryPayment(ShopOrder order);

    WebhookVerificationResult parseAndVerifyWebhook(String rawBody, Map<String, String> headers);

    record IframeTokenResult(
            String provider,
            String env,
            String sdkUrl,
            String iframeToken
    ) {}

    record IframePaymentResult(
            boolean paid,
            boolean requires3ds,
            String redirectUrl,
            String providerTransactionId,
            String rawStatus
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
