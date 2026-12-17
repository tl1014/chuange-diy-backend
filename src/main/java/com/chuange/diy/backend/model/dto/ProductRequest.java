package com.chuange.diy.backend.model.dto;

import com.chuange.diy.backend.model.db.ElementType;
import com.chuange.diy.backend.model.db.ProductType;

import java.math.BigDecimal;

public class ProductRequest {
    public Long categoryId;
    public ProductType productType;
    public String name;
    public String nameEn;
    public String sku;
    public String groupCode;
    public String academyCode;
    public String imageUrl;
    public BigDecimal diameterMm;
    public BigDecimal price;
    public BigDecimal weight;
    public ElementType elementType;
    public String description;
    public Integer stock;
    public Boolean enabled;
    public String diyType;
    public BigDecimal widthMm;
    public BigDecimal heightMm;
}