package com.chuange.diy.backend.service.validator;

import com.chuange.diy.backend.controller.CategoryController.CategoryForm;
import com.chuange.diy.backend.model.exception.ServiceExceptionResponse;

import java.util.regex.Pattern;

import static com.chuange.diy.backend.model.exception.AppError.ERROR1001;

public class CategoryValidator {

    private static final Pattern CODE_PATTERN = Pattern.compile("[A-Za-z0-9_-]{2,60}");

    public static void validateForm(CategoryForm form) {
        if (form == null || form.name() == null || form.name().isBlank()) {
            throw new ServiceExceptionResponse(ERROR1001, 400, "Category name is required");
        }
        if (form.name().trim().length() > 60) {
            throw new ServiceExceptionResponse(ERROR1001, 400, "Category name must be at most 60 characters");
        }
        if (form.code() == null || !CODE_PATTERN.matcher(form.code().trim()).matches()) {
            throw new ServiceExceptionResponse(ERROR1001, 400, "Category code must be 2-60 letters, digits, '_' or '-'");
        }
    }

    private CategoryValidator() {
    }
}
