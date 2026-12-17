package com.chuange.diy.backend.service;

import com.chuange.diy.backend.controller.CategoryController.CategoryForm;
import com.chuange.diy.backend.controller.CategoryController.CategoryView;
import com.chuange.diy.backend.model.db.Category;
import com.chuange.diy.backend.model.exception.ServiceExceptionResponse;
import com.chuange.diy.backend.repository.CategoryRepository;
import com.chuange.diy.backend.repository.ProductRepository;
import com.chuange.diy.backend.service.validator.CategoryValidator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import static com.chuange.diy.backend.model.exception.AppError.ERROR1201;
import static com.chuange.diy.backend.model.exception.AppError.ERROR1202;
import static com.chuange.diy.backend.model.exception.AppError.ERROR1203;
import static com.chuange.diy.backend.model.exception.AppError.ERROR1204;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;

    public CategoryService(CategoryRepository categoryRepository,
                           ProductRepository productRepository) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
    }

    @Transactional(readOnly = true)
    public List<CategoryView> listEnabled() {
        return categoryRepository.findAllByOrderBySortNoAscIdAsc().stream()
                .filter(c -> Boolean.TRUE.equals(c.enabled))
                .map(this::toView)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CategoryView> listAllForAdmin() {
        return categoryRepository.findAllByOrderBySortNoAscIdAsc().stream()
                .map(this::toView)
                .toList();
    }

    @Transactional
    public CategoryView create(CategoryForm form) {
        validate(form, null);
        Category category = new Category();
        applyForm(category, form);
        return toView(categoryRepository.save(category));
    }

    @Transactional
    public CategoryView update(Long id, CategoryForm form) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ServiceExceptionResponse(ERROR1201, 404));
        validate(form, id);
        applyForm(category, form);
        return toView(categoryRepository.save(category));
    }

    @Transactional
    public void delete(Long id) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ServiceExceptionResponse(ERROR1201, 404));

        boolean hasChildren = categoryRepository.findAll().stream()
                .anyMatch(item -> item.parent != null && Objects.equals(item.parent.id, id));
        if (hasChildren) {
            throw new ServiceExceptionResponse(ERROR1203, 409, "Category still has subcategories");
        }
        if (productRepository.existsByCategory_Id(id)) {
            throw new ServiceExceptionResponse(ERROR1203, 409, "Category still has products");
        }
        categoryRepository.delete(category);
    }

    @Transactional(readOnly = true)
    public List<Long> getCategoryTreeIds(Long rootId) {
        if (rootId == null || !categoryRepository.existsById(rootId)) {
            return List.of();
        }
        List<Category> allCategories = categoryRepository.findAll();
        Set<Long> result = new LinkedHashSet<>();
        result.add(rootId);

        boolean changed;
        do {
            changed = false;
            for (Category category : allCategories) {
                if (category.parent != null
                        && result.contains(category.parent.id)
                        && result.add(category.id)) {
                    changed = true;
                }
            }
        } while (changed);

        return new ArrayList<>(result);
    }

    private void validate(CategoryForm form, Long currentId) {
        CategoryValidator.validateForm(form);

        String normalizedCode = form.code().trim();
        boolean duplicate = categoryRepository.findAll().stream().anyMatch(item ->
                item.code != null
                        && item.code.equalsIgnoreCase(normalizedCode)
                        && !Objects.equals(item.id, currentId));
        if (duplicate) {
            throw new ServiceExceptionResponse(ERROR1202, 409);
        }

        if (form.parentId() != null) {
            if (Objects.equals(form.parentId(), currentId)) {
                throw new ServiceExceptionResponse(ERROR1204, 400, "Category cannot be its own parent");
            }
            Category parent = categoryRepository.findById(form.parentId())
                    .orElseThrow(() -> new ServiceExceptionResponse(ERROR1201, 400, "Parent category not found"));

            Set<Long> visited = new HashSet<>();
            Category cursor = parent;
            while (cursor != null) {
                if (!visited.add(cursor.id)) {
                    throw new ServiceExceptionResponse(ERROR1204, 400, "Existing category hierarchy contains a cycle");
                }
                if (Objects.equals(cursor.id, currentId)) {
                    throw new ServiceExceptionResponse(ERROR1204, 400, "Cannot set a descendant category as parent");
                }
                cursor = cursor.parent;
            }
        }
    }

    private void applyForm(Category category, CategoryForm form) {
        category.name = form.name().trim();
        category.nameEn = form.nameEn() == null || form.nameEn().isBlank() ? null : form.nameEn().trim();
        category.code = form.code().trim();
        category.sortNo = form.sortNo() == null ? 0 : form.sortNo();
        category.enabled = form.enabled() == null ? Boolean.TRUE : form.enabled();
        category.parent = form.parentId() == null
                ? null
                : categoryRepository.findById(form.parentId())
                .orElseThrow(() -> new ServiceExceptionResponse(ERROR1201, 400, "Parent category not found"));
    }

    private CategoryView toView(Category category) {
        return new CategoryView(
                category.id,
                category.name,
                category.nameEn,
                category.code,
                category.sortNo == null ? 0 : category.sortNo,
                category.enabled == null || category.enabled,
                category.parent == null ? null : category.parent.id
        );
    }
}