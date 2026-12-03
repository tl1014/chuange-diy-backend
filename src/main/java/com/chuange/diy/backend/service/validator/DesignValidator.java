package com.chuange.diy.backend.service.validator;

import com.chuange.diy.backend.model.dto.DesignItemDto;
import com.chuange.diy.backend.model.dto.DesignRequest;
import com.chuange.diy.backend.model.exception.ServiceExceptionResponse;

import java.util.List;

import static com.chuange.diy.backend.model.exception.AppError.ERROR1001;
import static com.chuange.diy.backend.model.exception.AppError.ERROR1401;

public class DesignValidator {

    public static void validateSave(DesignRequest request) {
        if (request == null || request.userId == null) {
            throw new ServiceExceptionResponse(ERROR1001, 400, "User id is required");
        }
        if (request.items == null || request.items.isEmpty()) {
            throw new ServiceExceptionResponse(ERROR1401, 400);
        }
        validateItems(request.items);
    }

    public static void validateItems(List<DesignItemDto> items) {
        for (DesignItemDto item : items) {
            if (item == null || item.productId == null) {
                throw new ServiceExceptionResponse(ERROR1001, 400, "Design item productId is required");
            }
            int quantity = item.quantity == null ? 1 : item.quantity;
            if (quantity < 1 || quantity > 999) {
                throw new ServiceExceptionResponse(ERROR1001, 400, "Item quantity must be between 1 and 999");
            }
        }
    }

    private DesignValidator() {
    }
}
