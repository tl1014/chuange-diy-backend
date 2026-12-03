package com.chuange.diy.backend.model.dto;

import java.util.List;

public class ProductPageResponse {
    public List<ProductResponse> content;
    public Integer page;
    public Integer size;
    public Long totalElements;
    public Integer totalPages;
}