package com.chuange.diy.backend.controller;

import com.chuange.diy.backend.lib.LogHelper;
import com.chuange.diy.backend.model.db.ShopUser;
import com.chuange.diy.backend.model.dto.OrderResponse;
import com.chuange.diy.backend.service.PaymentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private static final Logger logger = LoggerFactory.getLogger(PaymentController.class);
    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/checkout/{orderId}")
    public Map<String, Object> createCheckout(@PathVariable Long orderId, Authentication authentication) {
        LogHelper.logRequest(logger, Map.of("orderId", orderId), "create hosted checkout session");
        ShopUser user = (authentication != null && authentication.getPrincipal() instanceof ShopUser u) ? u : null;
        Map<String, Object> res = paymentService.createCheckoutSession(orderId, user);
        LogHelper.logResponse(logger, Map.of("orderId", orderId, "provider", res.get("provider")));
        return res;
    }

    @GetMapping("/status/{orderId}")
    public OrderResponse syncStatus(@PathVariable Long orderId, Authentication authentication) {
        LogHelper.logRequest(logger, Map.of("orderId", orderId), "sync order payment status");
        ShopUser user = (authentication != null && authentication.getPrincipal() instanceof ShopUser u) ? u : null;
        OrderResponse res = paymentService.syncPaymentStatus(orderId, user);
        LogHelper.logResponse(logger, Map.of("orderId", res.id, "status", res.status));
        return res;
    }

    @PostMapping("/mock/{orderId}/complete")
    public OrderResponse completeMock(@PathVariable Long orderId, Authentication authentication) {
        LogHelper.logRequest(logger, Map.of("orderId", orderId), "complete mock hosted checkout");
        ShopUser user = (authentication != null && authentication.getPrincipal() instanceof ShopUser u) ? u : null;
        OrderResponse res = paymentService.completeMockCheckout(orderId, user);
        LogHelper.logResponse(logger, Map.of("orderId", res.id, "status", res.status));
        return res;
    }

    @PostMapping("/webhook/lianlian")
    public Map<String, Object> lianlianWebhook(@RequestBody String rawBody,
                                               @RequestHeader Map<String, String> headers) {
        LogHelper.logRequest(logger, "receive LianLian payment webhook");
        Map<String, Object> res = paymentService.handleLianLianWebhook(rawBody, headers);
        LogHelper.logResponse(logger, res);
        return res;
    }
}
