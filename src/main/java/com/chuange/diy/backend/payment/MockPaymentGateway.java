package com.chuange.diy.backend.payment;

import com.chuange.diy.backend.model.db.ShopOrder;
import com.chuange.diy.backend.model.db.ShopOrderItem;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class MockPaymentGateway implements PaymentGateway {

    public static final String CODE = "MOCK";

    private final PaymentProperties properties;

    public MockPaymentGateway(PaymentProperties properties) {
        this.properties = properties;
    }

    @Override
    public String providerCode() {
        return CODE;
    }

    @Override
    public CheckoutSessionResult createCheckoutSession(ShopOrder order, List<ShopOrderItem> items) {
        String frontendBase = properties.getFrontendBaseUrl().replaceAll("/+$", "");
        String txId = "MOCK-" + order.orderNo;
        String checkoutUrl = frontendBase + "/payment/result?orderId=" + order.id
                + "&orderNo=" + order.orderNo
                + "&provider=MOCK&mockCheckout=1";
        return new CheckoutSessionResult(CODE, txId, checkoutUrl, "PENDING");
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
