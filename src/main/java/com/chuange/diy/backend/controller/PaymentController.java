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

    public record IframeSubmitRequest(String cardToken, String paymentMethod) {}

    @PostMapping("/iframe/{orderId}/token")
    public Map<String, Object> createIframeToken(@PathVariable Long orderId, Authentication authentication) {
        LogHelper.logRequest(logger, Map.of("orderId", orderId), "create embedded iframe token");
        ShopUser user = (authentication != null && authentication.getPrincipal() instanceof ShopUser u) ? u : null;
        Map<String, Object> res = paymentService.createIframeToken(orderId, user);
        LogHelper.logResponse(logger, Map.of("orderId", orderId, "provider", res.get("provider")));
        return res;
    }

    @PostMapping("/iframe/{orderId}/submit")
    public Map<String, Object> submitIframePayment(@PathVariable Long orderId,
                                                   @RequestBody IframeSubmitRequest req,
                                                   Authentication authentication) {
        LogHelper.logRequest(logger, Map.of("orderId", orderId, "paymentMethod", req != null ? req.paymentMethod() : null), "submit embedded iframe payment");
        ShopUser user = (authentication != null && authentication.getPrincipal() instanceof ShopUser u) ? u : null;
        Map<String, Object> res = paymentService.submitIframePayment(
                orderId,
                req != null ? req.cardToken() : null,
                req != null ? req.paymentMethod() : null,
                user
        );
        LogHelper.logResponse(logger, Map.of("orderId", orderId, "status", res.get("status"), "requires3ds", res.get("requires3ds")));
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

    @PostMapping("/webhook/lianlian")
    public Map<String, Object> lianlianWebhook(@RequestBody String rawBody,
                                               @RequestHeader Map<String, String> headers) {
        LogHelper.logRequest(logger, "receive LianLian payment webhook");
        Map<String, Object> res = paymentService.handleLianLianWebhook(rawBody, headers);
        LogHelper.logResponse(logger, res);
        return res;
    }
}
