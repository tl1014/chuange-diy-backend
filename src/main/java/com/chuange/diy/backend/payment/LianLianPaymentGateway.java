package com.chuange.diy.backend.payment;

import com.chuange.diy.backend.model.db.ShopOrder;
import com.chuange.diy.backend.model.db.ShopOrderItem;
import com.chuange.diy.backend.model.exception.ServiceExceptionResponse;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.math.RoundingMode;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.chuange.diy.backend.model.exception.AppError.ERROR1505;
import static com.chuange.diy.backend.model.exception.AppError.ERROR1506;

/**
 * LianLian Global Embedded iFrame (v3) gateway implementation.
 * Uses RSA signature (Signature-Type: RSA) for iframe token generation, payment submission, query, and webhook verification.
 */
@Component
public class LianLianPaymentGateway implements PaymentGateway {

    public static final String CODE = "LIANLIAN";

    private static final Logger logger = LoggerFactory.getLogger(LianLianPaymentGateway.class);
    private static final DateTimeFormatter LL_TIME_FMT =
            DateTimeFormatter.ofPattern("yyyyMMddHHmmss").withZone(ZoneOffset.UTC);

    private final PaymentProperties properties;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;

    public LianLianPaymentGateway(PaymentProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.restClient = RestClient.builder().build();
    }

    @Override
    public String providerCode() {
        return CODE;
    }

    @Override
    public IframeTokenResult createIframeToken(ShopOrder order) {
        PaymentProperties.LianLian cfg = requireConfigured();
        try {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("merchant_id", cfg.getMerchantId());
            if (cfg.getSubMerchantId() != null && !cfg.getSubMerchantId().isBlank()) {
                payload.put("sub_merchant_id", cfg.getSubMerchantId());
            }
            payload.put("merchant_transaction_id", order.orderNo);

            String requestBody = objectMapper.writeValueAsString(payload);
            String signature = LianLianRsaTool.sign(requestBody, cfg.getMerchantPrivateKey());
            String endpoint = cfg.getBaseUrl().replaceAll("/+$", "")
                    + "/v3/merchants/" + cfg.getMerchantId() + "/tokens";

            String rawResponse = restClient.post()
                    .uri(endpoint)
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Signature-Type", "RSA")
                    .header("Signature", signature)
                    .body(requestBody)
                    .retrieve()
                    .body(String.class);

            Map<String, Object> resMap = objectMapper.readValue(rawResponse, new TypeReference<>() {});
            String returnCode = String.valueOf(resMap.getOrDefault("return_code", ""));
            if (!"SUCCESS".equalsIgnoreCase(returnCode)) {
                String returnMsg = String.valueOf(resMap.getOrDefault("return_message", "Failed to get LianLian iframe token"));
                logger.warn("LianLian iframe token failed for orderNo={}: {} - {}", order.orderNo, returnCode, returnMsg);
                throw new ServiceExceptionResponse(ERROR1506, 502, returnMsg);
            }

            Map<String, Object> orderData = extractNestedMap(resMap.get("order"));
            String token = firstNonBlank(
                    asString(resMap.get("token")),
                    asString(resMap.get("iframe_token")),
                    asString(orderData.get("token"))
            );
            if (token == null || token.isBlank()) {
                throw new ServiceExceptionResponse(ERROR1506, 502, "LianLian token response did not contain token");
            }

            return new IframeTokenResult(CODE, cfg.getEnv(), cfg.getSdkUrl(), token);
        } catch (ServiceExceptionResponse e) {
            throw e;
        } catch (Exception e) {
            logger.error("Failed to obtain LianLian iframe token for orderNo={}", order.orderNo, e);
            throw new ServiceExceptionResponse(ERROR1506, 502, "Failed to communicate with LianLian Pay");
        }
    }

    @Override
    public IframePaymentResult submitIframePayment(ShopOrder order,
                                                   List<ShopOrderItem> items,
                                                   String cardToken,
                                                   String paymentMethod) {
        PaymentProperties.LianLian cfg = requireConfigured();
        if (cardToken == null || cardToken.isBlank()) {
            throw new ServiceExceptionResponse(ERROR1506, 400, "Card token is required");
        }

        String frontendBase = properties.getFrontendBaseUrl().replaceAll("/+$", "");
        String backendBase = properties.getBackendBaseUrl().replaceAll("/+$", "");
        String currency = (order.currency == null || order.currency.isBlank())
                ? properties.getCurrency()
                : order.currency;
        String resolvedMethod = (paymentMethod == null || paymentMethod.isBlank())
                ? "inter_credit_card"
                : paymentMethod.trim();

        List<Map<String, Object>> products = new ArrayList<>();
        for (ShopOrderItem item : items) {
            Map<String, Object> p = new LinkedHashMap<>();
            p.put("product_id", String.valueOf(item.productId));
            p.put("name", item.productName);
            p.put("price", item.unitPrice.setScale(2, RoundingMode.HALF_UP).toPlainString());
            p.put("quantity", item.quantity);
            products.add(p);
        }

        Map<String, Object> orderBlock = new LinkedHashMap<>();
        orderBlock.put("order_amount", order.totalPrice.setScale(2, RoundingMode.HALF_UP).toPlainString());
        orderBlock.put("order_currency_code", currency);
        orderBlock.put("order_description", "MOTIF Order " + order.orderNo);
        orderBlock.put("products", products);

        Map<String, Object> paymentDataBlock = new LinkedHashMap<>();
        paymentDataBlock.put("card_token", cardToken.trim());

        Map<String, Object> customerBlock = new LinkedHashMap<>();
        customerBlock.put("customer_type", "I");
        if (order.user != null && order.user.email != null && !order.user.email.isBlank()) {
            customerBlock.put("email", order.user.email);
        }
        if (order.recipientName != null && !order.recipientName.isBlank()) {
            customerBlock.put("full_name", order.recipientName);
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("merchant_id", cfg.getMerchantId());
        if (cfg.getSubMerchantId() != null && !cfg.getSubMerchantId().isBlank()) {
            payload.put("sub_merchant_id", cfg.getSubMerchantId());
        }
        payload.put("merchant_transaction_id", order.orderNo);
        payload.put("payment_method", resolvedMethod);
        payload.put("payment_data", paymentDataBlock);
        payload.put("redirect_url", frontendBase + "/payment/result?orderId=" + order.id + "&orderNo=" + order.orderNo);
        payload.put("notification_url", backendBase + "/api/payments/webhook/lianlian");
        payload.put("transaction_time", LL_TIME_FMT.format(java.time.Instant.now()));
        payload.put("merchant_order", orderBlock);
        payload.put("customer", customerBlock);

        try {
            String requestBody = objectMapper.writeValueAsString(payload);
            String signature = LianLianRsaTool.sign(requestBody, cfg.getMerchantPrivateKey());
            String endpoint = cfg.getBaseUrl().replaceAll("/+$", "")
                    + "/v3/merchants/" + cfg.getMerchantId() + "/payments";

            String rawResponse = restClient.post()
                    .uri(endpoint)
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Signature-Type", "RSA")
                    .header("Signature", signature)
                    .body(requestBody)
                    .retrieve()
                    .body(String.class);

            Map<String, Object> resMap = objectMapper.readValue(rawResponse, new TypeReference<>() {});
            String returnCode = String.valueOf(resMap.getOrDefault("return_code", ""));
            if (!"SUCCESS".equalsIgnoreCase(returnCode)) {
                String returnMsg = String.valueOf(resMap.getOrDefault("return_message", "LianLian payment failed"));
                logger.warn("LianLian iframe payment failed for orderNo={}: {} - {}", order.orderNo, returnCode, returnMsg);
                throw new ServiceExceptionResponse(ERROR1506, 502, returnMsg);
            }

            Map<String, Object> orderData = extractNestedMap(resMap.get("order"));
            Map<String, Object> paymentData = extractNestedMap(orderData.get("payment_data"));

            String paymentStatus = firstNonBlank(
                    asString(paymentData.get("payment_status")),
                    asString(orderData.get("payment_status")),
                    asString(resMap.get("payment_status")),
                    "PENDING"
            );
            String redirectUrl = firstNonBlank(
                    asString(resMap.get("payment_url")),
                    asString(orderData.get("payment_url")),
                    asString(paymentData.get("payment_url")),
                    asString(paymentData.get("acs_url"))
            );
            String llTxId = firstNonBlank(
                    asString(resMap.get("ll_transaction_id")),
                    asString(orderData.get("ll_transaction_id")),
                    order.orderNo
            );
            boolean paid = isPaidStatus(paymentStatus);
            boolean requires3ds = !paid && redirectUrl != null && !redirectUrl.isBlank();
            return new IframePaymentResult(paid, requires3ds, redirectUrl, llTxId, paymentStatus);
        } catch (ServiceExceptionResponse e) {
            throw e;
        } catch (Exception e) {
            logger.error("Failed to submit LianLian iframe payment for orderNo={}", order.orderNo, e);
            throw new ServiceExceptionResponse(ERROR1506, 502, "Failed to communicate with LianLian Pay");
        }
    }

    @Override
    public PaymentQueryResult queryPayment(ShopOrder order) {
        PaymentProperties.LianLian cfg = requireConfigured();
        try {
            String endpoint = cfg.getBaseUrl().replaceAll("/+$", "")
                    + "/v3/merchants/" + cfg.getMerchantId() + "/payments/" + order.orderNo;
            String signature = LianLianRsaTool.sign(order.orderNo, cfg.getMerchantPrivateKey());

            String rawResponse = restClient.get()
                    .uri(endpoint)
                    .header("Signature-Type", "RSA")
                    .header("Signature", signature)
                    .retrieve()
                    .body(String.class);

            Map<String, Object> resMap = objectMapper.readValue(rawResponse, new TypeReference<>() {});
            Map<String, Object> orderData = extractNestedMap(resMap.get("order"));
            Map<String, Object> paymentData = extractNestedMap(orderData.get("payment_data"));

            String paymentStatus = firstNonBlank(
                    asString(paymentData.get("payment_status")),
                    asString(orderData.get("payment_status")),
                    asString(resMap.get("payment_status")),
                    "PENDING"
            );
            String llTxId = firstNonBlank(
                    asString(orderData.get("ll_transaction_id")),
                    asString(resMap.get("ll_transaction_id")),
                    order.providerTransactionId
            );
            boolean paid = isPaidStatus(paymentStatus);
            return new PaymentQueryResult(paid, llTxId, paymentStatus);
        } catch (Exception e) {
            logger.warn("Failed to query LianLian payment status for orderNo={}: {}", order.orderNo, e.getMessage());
            return new PaymentQueryResult(false, order.providerTransactionId, "QUERY_ERROR");
        }
    }

    @Override
    public WebhookVerificationResult parseAndVerifyWebhook(String rawBody, Map<String, String> headers) {
        PaymentProperties.LianLian cfg = properties.getLianlian();
        if (cfg.getLianlianPublicKey() == null || cfg.getLianlianPublicKey().isBlank()) {
            logger.error("LianLian public key is not configured; rejecting webhook");
            return new WebhookVerificationResult(false, null, null, false, "MISSING_PUBLIC_KEY");
        }

        String headerSig = findHeaderIgnoreCase(headers, "Signature");
        try {
            Map<String, Object> bodyMap = objectMapper.readValue(rawBody, new TypeReference<>() {});
            String bodySig = asString(bodyMap.get("sign"));

            boolean verified = false;
            if (headerSig != null && !headerSig.isBlank()) {
                verified = LianLianRsaTool.verify(rawBody, headerSig, cfg.getLianlianPublicKey());
            } else if (bodySig != null && !bodySig.isBlank()) {
                String canonical = LianLianRsaTool.buildCanonicalQuery(bodyMap);
                verified = LianLianRsaTool.verify(canonical, bodySig, cfg.getLianlianPublicKey());
            }

            if (!verified) {
                return new WebhookVerificationResult(false, null, null, false, "INVALID_SIGNATURE");
            }

            Map<String, Object> orderData = extractNestedMap(bodyMap.get("order"));
            Map<String, Object> paymentData = extractNestedMap(orderData.get("payment_data"));

            String orderNo = firstNonBlank(
                    asString(bodyMap.get("merchant_transaction_id")),
                    asString(orderData.get("merchant_transaction_id"))
            );
            String llTxId = firstNonBlank(
                    asString(bodyMap.get("ll_transaction_id")),
                    asString(orderData.get("ll_transaction_id"))
            );
            String status = firstNonBlank(
                    asString(paymentData.get("payment_status")),
                    asString(orderData.get("payment_status")),
                    asString(bodyMap.get("payment_status")),
                    "UNKNOWN"
            );

            return new WebhookVerificationResult(true, orderNo, llTxId, isPaidStatus(status), status);
        } catch (Exception e) {
            logger.warn("Failed to parse LianLian webhook body: {}", e.getMessage());
            return new WebhookVerificationResult(false, null, null, false, "PARSE_ERROR");
        }
    }

    private PaymentProperties.LianLian requireConfigured() {
        PaymentProperties.LianLian cfg = properties.getLianlian();
        if (cfg.getMerchantId() == null || cfg.getMerchantId().isBlank()
                || cfg.getMerchantPrivateKey() == null || cfg.getMerchantPrivateKey().isBlank()) {
            throw new ServiceExceptionResponse(ERROR1505, 500, "LianLian merchantId or merchantPrivateKey is not configured");
        }
        return cfg;
    }

    private static boolean isPaidStatus(String status) {
        return "PS".equalsIgnoreCase(status)
                || "PAID".equalsIgnoreCase(status)
                || "SUCCESS".equalsIgnoreCase(status);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> extractNestedMap(Object obj) {
        if (obj instanceof Map<?, ?> map) {
            return (Map<String, Object>) map;
        }
        return Map.of();
    }

    private static String asString(Object obj) {
        return obj == null ? null : String.valueOf(obj);
    }

    private static String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) {
                return v.trim();
            }
        }
        return null;
    }

    private static String findHeaderIgnoreCase(Map<String, String> headers, String target) {
        if (headers == null) return null;
        for (Map.Entry<String, String> entry : headers.entrySet()) {
            if (entry.getKey() != null && entry.getKey().equalsIgnoreCase(target)) {
                return entry.getValue();
            }
        }
        return null;
    }
}
