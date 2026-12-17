package com.chuange.diy.backend.controller;

import com.chuange.diy.backend.lib.LogHelper;
import com.chuange.diy.backend.service.CategoryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private static final Logger logger = LoggerFactory.getLogger(CategoryController.class);
    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    public List<CategoryView> allEnabled() {
        LogHelper.logRequest(logger, "list enabled categories");
        List<CategoryView> res = categoryService.listEnabled();
        LogHelper.logResponse(logger, Map.of("count", res.size()));
        return res;
    }

    @GetMapping("/admin")
    public List<CategoryView> allForAdmin() {
        LogHelper.logRequest(logger, "list all categories for admin");
        List<CategoryView> res = categoryService.listAllForAdmin();
        LogHelper.logResponse(logger, Map.of("count", res.size()));
        return res;
    }

    @PostMapping
    public CategoryView create(@RequestBody CategoryForm form) {
        LogHelper.logRequest(logger, form, "create category");
        CategoryView res = categoryService.create(form);
        LogHelper.logResponse(logger, res);
        return res;
    }

    @PutMapping("/{id}")
    public CategoryView update(@PathVariable Long id, @RequestBody CategoryForm form) {
        LogHelper.logRequest(logger, form, "update category id=" + id);
        CategoryView res = categoryService.update(id, form);
        LogHelper.logResponse(logger, res);
        return res;
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        LogHelper.logRequest(logger, "delete category id=" + id);
        categoryService.delete(id);
        LogHelper.logResponse(logger);
    }

    public record CategoryForm(String name, String nameEn, String code, Integer sortNo, Boolean enabled, Long parentId) {}

    public record CategoryView(Long id, String name, String nameEn, String code, Integer sortNo,
                               Boolean enabled, Long parentId) {}
}