package com.chuange.diy.backend.service.validator;

import com.chuange.diy.backend.lib.ComparisonUtils;
import com.chuange.diy.backend.model.exception.ServiceExceptionResponse;

import static com.chuange.diy.backend.model.exception.AppError.ERROR1001;
import static com.chuange.diy.backend.model.exception.AppError.ERROR1603;
import static com.chuange.diy.backend.model.exception.AppError.ERROR1604;

public class CommunityValidator {

    public static void validateCreatePost(Long designId, String title, String caption) {
        if (designId == null) {
            throw new ServiceExceptionResponse(ERROR1001, 400, "Design ID is required");
        }
        if (ComparisonUtils.isStringLongerThan(title, 100)) {
            throw new ServiceExceptionResponse(ERROR1603, 400, "Post title must be at most 100 characters");
        }
        if (ComparisonUtils.isStringLongerThan(caption, 500)) {
            throw new ServiceExceptionResponse(ERROR1603, 400, "Post caption must be at most 500 characters");
        }
    }

    public static void validateComment(String content) {
        if (content == null || content.isBlank() || ComparisonUtils.isStringLongerThan(content.trim(), 500)) {
            throw new ServiceExceptionResponse(ERROR1604, 400);
        }
    }

    private CommunityValidator() {
    }
}
