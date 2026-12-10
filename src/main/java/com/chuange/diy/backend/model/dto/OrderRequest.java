package com.chuange.diy.backend.model.dto;

import com.chuange.diy.backend.model.db.embeddable.Address;
import com.chuange.diy.backend.model.db.embeddable.PhoneNumber;

import java.math.BigDecimal;
import java.util.List;

public class OrderRequest {
    public Long userId;
    public String name;
    public String phone;
    public PhoneNumber phoneDetail;
    public String address;
    public Address shippingAddress;
    public Long designId;
    public List<OrderItemRequest> items;
    public BigDecimal wristCm;
    public List<DesignItemDto> designItems;
    public String designImageUrl;
}