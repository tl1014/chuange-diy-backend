package com.chuange.diy.backend.service;

import com.chuange.diy.backend.model.db.ShopOrder;
import com.chuange.diy.backend.model.db.ShopOrderItem;
import com.chuange.diy.backend.model.db.ShopUser;
import com.chuange.diy.backend.model.dto.OrderResponse;
import com.chuange.diy.backend.model.exception.ServiceExceptionResponse;
import com.chuange.diy.backend.payment.LianLianPaymentGateway;
import com.chuange.diy.backend.payment.MockPaymentGateway;
import com.chuange.diy.backend.payment.PaymentGateway;
import com.chuange.diy.backend.payment.PaymentProperties;
import com.chuange.diy.backend.repository.ShopOrderItemRepository;
import com.chuange.diy.backend.repository.ShopOrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.chuange.diy.backend.model.exception.AppError.ERROR1501;
import static com.chuange.diy.backend.model.exception.AppError.ERROR1502;
import static com.chuange.diy.backend.model.exception.AppError.ERROR1503;
import static com.chuange.diy.backend.model.exception.AppError.ERROR1507;
import static com.chuange.diy.backend.model.exception.AppError.ERROR1508;

@Service
public class PaymentService {

    private static final Logger logger = LoggerFactory.getLogger(PaymentService.class);

    private final Map<String, PaymentGateway> gateways;
    private final PaymentProperties properties;
    private final OrderService orderService;
    private final ShopOrderRepository orderRepository;
    private final ShopOrderItemRepository orderItemRepository;

    public PaymentService(List<PaymentGateway> gatewayList,
                          PaymentProperties properties,
                          OrderService orderService,
                          ShopOrderRepository orderRepository,
                          ShopOrderItemRepository orderItemRepository) {
        this.gateways = gatewayList.stream()
                .collect(Collectors.toMap(
                        g -> g.providerCode().toUpperCase(Locale.ROOT),
                        Function.identity()
                ));
        this.properties = properties;
        this.orderService = orderService;
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
    }

    @Transactional
    public Map<String, Object> createIframeToken(Long orderId, ShopUser principal) {
        ShopOrder order = orderService.getAuthorizedOrderEntity(orderId, principal);
        if ("PAID".equals(order.status)) {
            throw new ServiceExceptionResponse(ERROR1502, 400);
        }
        if (!"PENDING".equals(order.status)) {
            throw new ServiceExceptionResponse(ERROR1503, 400);
        }

        PaymentGateway gateway = resolveActiveGateway();
        PaymentGateway.IframeTokenResult tokenResult = gateway.createIframeToken(order);

        order.paymentProvider = tokenResult.provider();
        order.paymentMethod = "EMBEDDED_IFRAME";
        orderRepository.save(order);

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("orderId", order.id);
        res.put("orderNo", order.orderNo);
        res.put("provider", tokenResult.provider());
        res.put("env", tokenResult.env());
        res.put("sdkUrl", tokenResult.sdkUrl());
        res.put("iframeToken", tokenResult.iframeToken());
        res.put("amount", order.totalPrice);
        res.put("currency", order.currency);
        res.put("status", order.status);
        return res;
    }

    @Transactional
    public Map<String, Object> submitIframePayment(Long orderId,
                                                   String cardToken,
                                                   String paymentMethod,
                                                   ShopUser principal) {
        ShopOrder order = orderService.getAuthorizedOrderEntity(orderId, principal);
        if ("PAID".equals(order.status)) {
            throw new ServiceExceptionResponse(ERROR1502, 400);
        }
        if (!"PENDING".equals(order.status)) {
            throw new ServiceExceptionResponse(ERROR1503, 400);
        }

        PaymentGateway gateway = resolveActiveGateway();
        List<ShopOrderItem> items = orderItemRepository.findByOrder_Id(order.id);
        PaymentGateway.IframePaymentResult payRes = gateway.submitIframePayment(order, items, cardToken, paymentMethod);

        order.paymentProvider = gateway.providerCode();
        order.paymentMethod = "EMBEDDED_IFRAME";
        if (payRes.providerTransactionId() != null) {
            order.providerTransactionId = payRes.providerTransactionId();
        }
        if (payRes.redirectUrl() != null) {
            order.checkoutUrl = payRes.redirectUrl();
        }
        orderRepository.save(order);

        if (payRes.paid()) {
            order = orderService.markOrderPaid(order, gateway.providerCode(), "EMBEDDED_IFRAME", payRes.providerTransactionId());
        }

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("orderId", order.id);
        res.put("orderNo", order.orderNo);
        res.put("status", order.status);
        res.put("paid", "PAID".equals(order.status));
        res.put("requires3ds", payRes.requires3ds());
        res.put("redirectUrl", payRes.redirectUrl());
        res.put("rawStatus", payRes.rawStatus());
        return res;
    }

    @Transactional
    public OrderResponse syncPaymentStatus(Long orderId, ShopUser principal) {
        ShopOrder order = orderService.getAuthorizedOrderEntity(orderId, principal);
        if ("PENDING".equals(order.status) && order.paymentProvider != null) {
            PaymentGateway gateway = gateways.get(order.paymentProvider.toUpperCase(Locale.ROOT));
            if (gateway != null && !MockPaymentGateway.CODE.equals(gateway.providerCode())) {
                PaymentGateway.PaymentQueryResult query = gateway.queryPayment(order);
                if (query.paid()) {
                    order = orderService.markOrderPaid(
                            order,
                            gateway.providerCode(),
                            "EMBEDDED_IFRAME",
                            query.providerTransactionId()
                    );
                }
            }
        }
        return orderService.toResponse(order);
    }

    @Transactional
    public Map<String, Object> handleLianLianWebhook(String rawBody, Map<String, String> headers) {
        PaymentGateway gateway = gateways.get(LianLianPaymentGateway.CODE);
        if (gateway == null) {
            throw new ServiceExceptionResponse(ERROR1508, 500, "LianLian gateway not registered");
        }
        PaymentGateway.WebhookVerificationResult verification = gateway.parseAndVerifyWebhook(rawBody, headers);
        if (!verification.verified()) {
            logger.warn("Rejected LianLian webhook: status={}", verification.rawStatus());
            throw new ServiceExceptionResponse(ERROR1507, 400);
        }
        if (verification.orderNo() == null || verification.orderNo().isBlank()) {
            throw new ServiceExceptionResponse(ERROR1501, 400, "Missing merchant_transaction_id in webhook");
        }

        ShopOrder order = orderRepository.findByOrderNo(verification.orderNo())
                .orElseThrow(() -> new ServiceExceptionResponse(ERROR1501, 404));

        if (verification.paid()) {
            orderService.markOrderPaid(
                    order,
                    LianLianPaymentGateway.CODE,
                    "EMBEDDED_IFRAME",
                    verification.providerTransactionId()
            );
        } else {
            logger.info("LianLian webhook received non-paid status={} for orderNo={}", verification.rawStatus(), order.orderNo);
        }

        return Map.of("return_code", "SUCCESS", "return_message", "OK");
    }

    private PaymentGateway resolveActiveGateway() {
        String code = properties.getProvider() == null
                ? MockPaymentGateway.CODE
                : properties.getProvider().trim().toUpperCase(Locale.ROOT);
        PaymentGateway gateway = gateways.get(code);
        if (gateway == null) {
            throw new ServiceExceptionResponse(ERROR1508, 500, "Unsupported payment provider: " + code);
        }
        return gateway;
    }
}
