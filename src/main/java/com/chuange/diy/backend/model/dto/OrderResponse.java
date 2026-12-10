package com.chuange.diy.backend.model.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class OrderResponse {
    public Long id;
    public String orderNo;
    public Long userId;
    public String name;
    public String phone;
    public String address;
    public BigDecimal totalPrice;
    public String currency;
    public String status;
    public String paymentMethod;
    public String paymentProvider;
    public String providerTransactionId;
    public String checkoutUrl;
    public LocalDateTime paidAt;
    public LocalDateTime createdAt;
    public BigDecimal wristCm;
    public String designImageUrl;
    public List<OrderItemResponse> items;
}