package com.chuange.diy.backend.service.validator;

import com.chuange.diy.backend.model.db.ProductType;
import com.chuange.diy.backend.model.dto.ProductRequest;
import com.chuange.diy.backend.model.exception.ServiceExceptionResponse;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.Set;

import static com.chuange.diy.backend.model.exception.AppError.ERROR1001;

public class ProductValidator {

    private static final Set<String> VALID_DIY_TYPES = Set.of("BEAD", "DIRECTIONAL", "PENDANT");

    public static void validate(ProductRequest form) {
        if (form == null) {
            throw new ServiceExceptionResponse(ERROR1001, 400, "Product request cannot be null");
        }
        if (form.name == null || form.name.isBlank()) {
            throw new ServiceExceptionResponse(ERROR1001, 400, "Product name is required");
        }
        if (form.categoryId == null) {
            throw new ServiceExceptionResponse(ERROR1001, 400, "Category id is required");
        }
        if (form.price == null || form.price.compareTo(BigDecimal.ZERO) < 0) {
            throw new ServiceExceptionResponse(ERROR1001, 400, "Product price must be non-negative");
        }
        if (form.stock != null && form.stock < 0) {
            throw new ServiceExceptionResponse(ERROR1001, 400, "Product stock must be non-negative");
        }
        ProductType type = form.productType == null ? ProductType.DIY_MATERIAL : form.productType;
        if (type == ProductType.DIY_MATERIAL) {
            normalizeDiyType(form.diyType);
        }
    }

    public static String normalizeDiyType(String rawDiyType) {
        String diyType = (rawDiyType == null || rawDiyType.isBlank())
                ? "BEAD"
                : rawDiyType.trim().toUpperCase(Locale.ROOT);
        if (!VALID_DIY_TYPES.contains(diyType)) {
            throw new ServiceExceptionResponse(ERROR1001, 400, "Invalid diyType: " + rawDiyType);
        }
        return diyType;
    }

    private ProductValidator() {
    }
}
