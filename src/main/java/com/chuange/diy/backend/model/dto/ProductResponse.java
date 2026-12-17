package com.chuange.diy.backend.model.dto;

import com.chuange.diy.backend.model.db.ElementType;
import com.chuange.diy.backend.model.db.ProductType;

import java.math.BigDecimal;
import java.util.List;

public class ProductResponse {
    public Long id;
    public Long categoryId;
    public String categoryName;
    public String categoryNameEn;
    public String categoryCode;
    public ProductType productType;
    public String name;
    public String nameEn;
    public String sku;
    public String groupCode;
    public String academyCode;
    public String imageUrl;
    public BigDecimal diameterMm;
    public String diyType;
    public BigDecimal widthMm;
    public BigDecimal heightMm;
    public BigDecimal price;
    public BigDecimal weight;
    public ElementType elementType;
    public String description;
    public Integer stock;
    public Boolean enabled;
    public List<ProductResponse> variants;
}