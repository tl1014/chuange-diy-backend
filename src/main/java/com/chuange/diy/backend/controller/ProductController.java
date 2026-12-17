package com.chuange.diy.backend.controller;

import com.chuange.diy.backend.lib.LogHelper;
import com.chuange.diy.backend.model.db.ProductType;
import com.chuange.diy.backend.model.dto.ProductPageResponse;
import com.chuange.diy.backend.model.dto.ProductRequest;
import com.chuange.diy.backend.model.dto.ProductResponse;
import com.chuange.diy.backend.service.ProductService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private static final Logger logger = LoggerFactory.getLogger(ProductController.class);
    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    public ProductPageResponse all(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) List<String> elementTypes,
            @RequestParam(required = false) ProductType productType,
            @RequestParam(required = false) String academyCode,
            @RequestParam(required = false, defaultValue = "false") Boolean grouped,
            @RequestParam(required = false, defaultValue = "0") Integer page,
            @RequestParam(required = false, defaultValue = "12") Integer size) {
        LogHelper.logRequest(logger, "list products (categoryId=" + categoryId + ", keyword=" + keyword
                + ", elementTypes=" + elementTypes + ", productType=" + productType
                + ", academyCode=" + academyCode + ", grouped=" + grouped + ", page=" + page + ", size=" + size + ")");
        ProductPageResponse res = productService.searchEnabledPaged(
                categoryId, keyword, elementTypes, productType, academyCode, Boolean.TRUE.equals(grouped), page, size);
        LogHelper.logResponse(logger, Map.of("page", res.page, "size", res.size, "totalElements", res.totalElements));
        return res;
    }

    @GetMapping("/{id}")
    public ProductResponse one(@PathVariable Long id) {
        LogHelper.logRequest(logger, "get product id=" + id);
        ProductResponse res = productService.getById(id);
        LogHelper.logResponse(logger, res);
        return res;
    }

    @PostMapping
    public ProductResponse create(@RequestBody ProductRequest form) {
        LogHelper.logRequest(logger, form, "create product");
        ProductResponse res = productService.create(form);
        LogHelper.logResponse(logger, res);
        return res;
    }

    @PutMapping("/{id}")
    public ProductResponse update(@PathVariable Long id, @RequestBody ProductRequest form) {
        LogHelper.logRequest(logger, form, "update product id=" + id);
        ProductResponse res = productService.update(id, form);
        LogHelper.logResponse(logger, res);
        return res;
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        LogHelper.logRequest(logger, "delete product id=" + id);
        productService.delete(id);
        LogHelper.logResponse(logger);
    }
}