package com.chuange.diy.backend.service;

import com.chuange.diy.backend.model.db.Category;
import com.chuange.diy.backend.model.db.ElementType;
import com.chuange.diy.backend.model.db.Product;
import com.chuange.diy.backend.model.db.ProductType;
import com.chuange.diy.backend.model.dto.ProductPageResponse;
import com.chuange.diy.backend.model.dto.ProductRequest;
import com.chuange.diy.backend.model.dto.ProductResponse;
import com.chuange.diy.backend.model.exception.ServiceExceptionResponse;
import com.chuange.diy.backend.repository.CategoryRepository;
import com.chuange.diy.backend.repository.ProductRepository;
import com.chuange.diy.backend.service.validator.ProductValidator;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static com.chuange.diy.backend.model.exception.AppError.ERROR1201;
import static com.chuange.diy.backend.model.exception.AppError.ERROR1301;

@Service
public class ProductService {

    private static final int DEFAULT_PAGE_SIZE = 12;
    private static final int MAX_PAGE_SIZE = 100;

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final CategoryService categoryService;

    public ProductService(ProductRepository productRepository,
                          CategoryRepository categoryRepository,
                          CategoryService categoryService) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.categoryService = categoryService;
    }

    @Transactional(readOnly = true)
    public ProductPageResponse searchEnabledPaged(Long categoryId,
                                                  String keyword,
                                                  List<String> elementTypes,
                                                  ProductType productType,
                                                  String academyCode,
                                                  boolean grouped,
                                                  Integer page,
                                                  Integer size) {
        int safePage = (page == null || page < 0) ? 0 : page;
        int safeSize = (size == null || size < 1) ? DEFAULT_PAGE_SIZE : Math.min(size, MAX_PAGE_SIZE);

        List<Long> categoryIds = null;
        if (categoryId != null) {
            categoryIds = categoryService.getCategoryTreeIds(categoryId);
            if (categoryIds.isEmpty()) {
                return emptyPage(safePage, safeSize);
            }
        }

        Set<ElementType> parsedElements = EnumSet.noneOf(ElementType.class);
        boolean hasElementFilter = false;
        if (elementTypes != null) {
            for (String raw : elementTypes) {
                if (raw == null) {
                    continue;
                }
                for (String token : raw.split(",")) {
                    String trimmed = token.trim();
                    if (trimmed.isEmpty()) {
                        continue;
                    }
                    hasElementFilter = true;
                    try {
                        parsedElements.add(ElementType.valueOf(trimmed.toUpperCase(Locale.ROOT)));
                    } catch (IllegalArgumentException ignored) {
                        // 忽略无效枚举值，若全部无效则返回空页
                    }
                }
            }
        }
        if (hasElementFilter && parsedElements.isEmpty()) {
            return emptyPage(safePage, safeSize);
        }

        String q = keyword == null ? "" : keyword.trim();
        String normalizedAcademy = academyCode == null ? "" : academyCode.trim().toLowerCase(Locale.ROOT);
        final List<Long> finalCategoryIds = categoryIds;
        final Set<ElementType> finalElements = parsedElements;

        Specification<Product> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.isTrue(root.get("enabled")));
            if (productType == ProductType.DIY_MATERIAL) {
                predicates.add(cb.or(
                        cb.equal(root.get("productType"), ProductType.DIY_MATERIAL),
                        cb.isNull(root.get("productType"))
                ));
            } else if (productType == ProductType.FINISHED_PRODUCT) {
                predicates.add(cb.equal(root.get("productType"), ProductType.FINISHED_PRODUCT));
            }
            if (!normalizedAcademy.isEmpty()) {
                predicates.add(cb.equal(cb.lower(root.get("academyCode")), normalizedAcademy));
            }
            if (finalCategoryIds != null) {
                predicates.add(root.get("category").get("id").in(finalCategoryIds));
            }
            if (!q.isEmpty()) {
                String pattern = "%" + q.toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), pattern),
                        cb.like(cb.lower(root.get("nameEn")), pattern)
                ));
            }
            if (!finalElements.isEmpty()) {
                predicates.add(root.get("elementType").in(finalElements));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        if (grouped) {
            List<Product> allMatched = productRepository.findAll(spec, Sort.by(Sort.Direction.ASC, "id"));
            Map<String, List<Product>> groups = new LinkedHashMap<>();
            for (Product p : allMatched) {
                String key = (p.groupCode != null && !p.groupCode.isBlank())
                        ? p.groupCode.trim()
                        : ("ID_" + p.id);
                groups.computeIfAbsent(key, k -> new ArrayList<>()).add(p);
            }

            List<ProductResponse> groupedAll = new ArrayList<>(groups.size());
            Comparator<Product> sizeOrder = Comparator
                    .comparing((Product p) -> p.diameterMm == null ? BigDecimal.ZERO : p.diameterMm)
                    .thenComparing(p -> p.widthMm == null ? BigDecimal.ZERO : p.widthMm)
                    .thenComparing(p -> p.id == null ? 0L : p.id);

            for (List<Product> members : groups.values()) {
                members.sort(sizeOrder);
                Product primary = members.get(0);
                for (Product m : members) {
                    if (m.stock != null && m.stock > 0) {
                        primary = m;
                        break;
                    }
                }
                ProductResponse rep = toResponse(primary);
                List<ProductResponse> variants = new ArrayList<>(members.size());
                for (Product m : members) {
                    variants.add(toResponse(m));
                }
                rep.variants = variants;
                groupedAll.add(rep);
            }

            int total = groupedAll.size();
            int totalPages = total == 0 ? 0 : (int) Math.ceil((double) total / safeSize);
            int from = Math.min(safePage * safeSize, total);
            int to = Math.min(from + safeSize, total);

            ProductPageResponse pageResponse = new ProductPageResponse();
            pageResponse.content = new ArrayList<>(groupedAll.subList(from, to));
            pageResponse.page = safePage;
            pageResponse.size = safeSize;
            pageResponse.totalElements = (long) total;
            pageResponse.totalPages = totalPages;
            return pageResponse;
        }

        PageRequest pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.ASC, "id"));
        Page<Product> pageResult = productRepository.findAll(spec, pageable);

        List<ProductResponse> content = new ArrayList<>(pageResult.getNumberOfElements());
        for (Product p : pageResult.getContent()) {
            content.add(toResponse(p));
        }

        ProductPageResponse pageResponse = new ProductPageResponse();
        pageResponse.content = content;
        pageResponse.page = pageResult.getNumber();
        pageResponse.size = pageResult.getSize();
        pageResponse.totalElements = pageResult.getTotalElements();
        pageResponse.totalPages = pageResult.getTotalPages();
        return pageResponse;
    }

    private ProductPageResponse emptyPage(int page, int size) {
        ProductPageResponse res = new ProductPageResponse();
        res.content = new ArrayList<>();
        res.page = page;
        res.size = size;
        res.totalElements = 0L;
        res.totalPages = 0;
        return res;
    }

    @Transactional(readOnly = true)
    public ProductResponse getById(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ServiceExceptionResponse(ERROR1301, 404));
        return toResponse(product);
    }

    @Transactional
    public ProductResponse create(ProductRequest form) {
        ProductValidator.validate(form);
        Product product = new Product();
        applyForm(product, form);
        return toResponse(productRepository.save(product));
    }

    @Transactional
    public ProductResponse update(Long id, ProductRequest form) {
        ProductValidator.validate(form);
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ServiceExceptionResponse(ERROR1301, 404));
        applyForm(product, form);
        return toResponse(productRepository.save(product));
    }

    @Transactional
    public void delete(Long id) {
        if (!productRepository.existsById(id)) {
            throw new ServiceExceptionResponse(ERROR1301, 404);
        }
        productRepository.deleteById(id);
    }

    private void applyForm(Product product, ProductRequest form) {
        Category category = categoryRepository.findById(form.categoryId)
                .orElseThrow(() -> new ServiceExceptionResponse(ERROR1201, 400));

        ProductType type = form.productType == null ? ProductType.DIY_MATERIAL : form.productType;

        product.category = category;
        product.productType = type;
        product.name = form.name.trim();
        product.nameEn = form.nameEn == null || form.nameEn.isBlank() ? null : form.nameEn.trim();
        product.sku = form.sku == null ? null : form.sku.trim();
        product.groupCode = form.groupCode == null || form.groupCode.isBlank() ? null : form.groupCode.trim();
        product.academyCode = form.academyCode == null || form.academyCode.isBlank() ? null : form.academyCode.trim().toLowerCase(Locale.ROOT);
        product.imageUrl = form.imageUrl;
        product.price = form.price;
        product.weight = form.weight;
        product.description = form.description;
        product.stock = form.stock == null ? 0 : form.stock;
        product.enabled = form.enabled == null ? Boolean.TRUE : form.enabled;

        if (type == ProductType.FINISHED_PRODUCT) {
            product.diameterMm = form.diameterMm;
            product.diyType = null;
            product.widthMm = form.widthMm;
            product.heightMm = form.heightMm;
            product.elementType = form.elementType;
        } else {
            String diyType = ProductValidator.normalizeDiyType(form.diyType);
            product.diameterMm = form.diameterMm;
            product.diyType = diyType;
            product.widthMm = "BEAD".equals(diyType) ? form.diameterMm : form.widthMm;
            product.heightMm = "BEAD".equals(diyType) ? form.diameterMm : form.heightMm;
            product.elementType = form.elementType == null ? ElementType.GOLD : form.elementType;
        }
    }

    private ProductResponse toResponse(Product p) {
        ProductResponse res = new ProductResponse();
        res.id = p.id;
        if (p.category != null) {
            res.categoryId = p.category.id;
            res.categoryName = p.category.name;
            res.categoryNameEn = p.category.nameEn;
            res.categoryCode = p.category.code;
        }
        res.productType = p.productType == null ? ProductType.DIY_MATERIAL : p.productType;
        res.name = p.name;
        res.nameEn = p.nameEn;
        res.sku = p.sku;
        res.groupCode = p.groupCode;
        res.academyCode = p.academyCode;
        res.imageUrl = p.imageUrl;
        res.diameterMm = p.diameterMm;
        res.diyType = p.diyType;
        res.widthMm = p.widthMm;
        res.heightMm = p.heightMm;
        res.price = p.price;
        res.weight = p.weight;
        res.elementType = p.elementType;
        res.description = p.description;
        res.stock = p.stock;
        res.enabled = p.enabled;
        return res;
    }
}