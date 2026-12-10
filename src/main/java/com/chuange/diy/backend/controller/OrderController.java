package com.chuange.diy.backend.controller;

import com.chuange.diy.backend.lib.LogHelper;
import com.chuange.diy.backend.model.db.ShopUser;
import com.chuange.diy.backend.model.dto.OrderRequest;
import com.chuange.diy.backend.model.dto.OrderResponse;
import com.chuange.diy.backend.service.OrderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class OrderController {

    private static final Logger logger = LoggerFactory.getLogger(OrderController.class);
    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping("/orders")
    public OrderResponse create(@RequestBody OrderRequest request, Authentication authentication) {
        LogHelper.logRequest(logger, request, "create order");
        ShopUser user = (authentication != null && authentication.getPrincipal() instanceof ShopUser u) ? u : null;
        OrderResponse res = orderService.createOrder(request, user);
        LogHelper.logResponse(logger, Map.of("orderId", res.id, "orderNo", res.orderNo, "totalPrice", res.totalPrice));
        return res;
    }

    @GetMapping("/orders/mine")
    public List<OrderResponse> mine(Authentication authentication) {
        LogHelper.logRequest(logger, "list current user orders");
        ShopUser user = (authentication != null && authentication.getPrincipal() instanceof ShopUser u) ? u : null;
        List<OrderResponse> res = orderService.listMine(user);
        LogHelper.logResponse(logger, Map.of("count", res.size()));
        return res;
    }

    @GetMapping("/orders/{id}")
    public OrderResponse detail(@PathVariable Long id, Authentication authentication) {
        LogHelper.logRequest(logger, "get order detail id=" + id);
        ShopUser user = (authentication != null && authentication.getPrincipal() instanceof ShopUser u) ? u : null;
        OrderResponse res = orderService.getOrder(id, user);
        LogHelper.logResponse(logger, res);
        return res;
    }

    @GetMapping("/admin/orders")
    public List<OrderResponse> allForAdmin() {
        LogHelper.logRequest(logger, "list all orders for admin");
        List<OrderResponse> res = orderService.listAllForAdmin();
        LogHelper.logResponse(logger, Map.of("count", res.size()));
        return res;
    }

    @PostMapping("/orders/{id}/pay")
    public OrderResponse pay(@PathVariable Long id, Authentication authentication) {
        LogHelper.logRequest(logger, "pay order id=" + id);
        ShopUser user = (authentication != null && authentication.getPrincipal() instanceof ShopUser u) ? u : null;
        OrderResponse res = orderService.payOrder(id, user);
        LogHelper.logResponse(logger, Map.of("orderId", res.id, "status", res.status));
        return res;
    }

    @PostMapping("/admin/orders/{id}/cancel")
    public OrderResponse cancel(@PathVariable Long id) {
        LogHelper.logRequest(logger, "cancel order id=" + id);
        OrderResponse res = orderService.cancelOrder(id);
        LogHelper.logResponse(logger, Map.of("orderId", res.id, "status", res.status));
        return res;
    }
}