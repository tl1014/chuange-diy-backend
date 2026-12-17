package com.chuange.diy.backend.payment;

import com.chuange.diy.backend.model.db.ShopOrder;
import com.chuange.diy.backend.model.db.ShopOrderItem;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class MockPaymentGateway implements PaymentGateway {

    public static final String CODE = "MOCK";

    @Override
    public String providerCode() {
        return CODE;
    }

    @Override
    public IframeTokenResult createIframeToken(ShopOrder order) {
        return new IframeTokenResult(CODE, "sandbox", "", "MOCK-IFRAME-TOKEN-" + order.orderNo);
    }

    @Override
    public IframePaymentResult submitIframePayment(ShopOrder order,
                                                   List<ShopOrderItem> items,
                                                   String cardToken,
                                                   String paymentMethod) {
        return new IframePaymentResult(true, false, null, "MOCK-" + order.orderNo, "PAID");
    }

    @Override
    public PaymentQueryResult queryPayment(ShopOrder order) {
        boolean paid = "PAID".equalsIgnoreCase(order.status);
        return new PaymentQueryResult(paid, order.providerTransactionId, order.status);
    }

    @Override
    public WebhookVerificationResult parseAndVerifyWebhook(String rawBody, Map<String, String> headers) {
        return new WebhookVerificationResult(false, null, null, false, "UNSUPPORTED");
    }
}
