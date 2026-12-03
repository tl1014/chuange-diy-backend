package com.chuange.diy.backend.service.validator;

import com.chuange.diy.backend.model.dto.DesignItemDto;
import com.chuange.diy.backend.model.dto.DesignRequest;
import com.chuange.diy.backend.model.exception.ServiceExceptionResponse;

import java.math.BigDecimal;
import java.util.List;

import static com.chuange.diy.backend.model.exception.AppError.ERROR1001;
import static com.chuange.diy.backend.model.exception.AppError.ERROR1401;
import static com.chuange.diy.backend.model.exception.AppError.ERROR1403;
import static com.chuange.diy.backend.model.exception.AppError.ERROR1404;

public class DesignValidator {

    public static void validateSave(DesignRequest request,
                                    BigDecimal minWristCm,
                                    BigDecimal maxWristCm,
                                    int maxItemsPerDesign) {
        if (request == null) {
            throw new ServiceExceptionResponse(ERROR1001, 400, "Design request cannot be null");
        }
        if (request.title != null && request.title.trim().length() > 100) {
            throw new ServiceExceptionResponse(ERROR1001, 400, "Design title must be at most 100 characters");
        }
        if (request.imageUrl != null && request.imageUrl.length() > 500) {
            throw new ServiceExceptionResponse(ERROR1001, 400, "Design imageUrl exceeds 500 characters");
        }
        BigDecimal wrist = request.wristCm == null ? new BigDecimal("16.0") : request.wristCm;
        if (wrist.compareTo(minWristCm) < 0 || wrist.compareTo(maxWristCm) > 0) {
            throw new ServiceExceptionResponse(
                    ERROR1403,
                    400,
                    "Wrist size must be between " + minWristCm + " and " + maxWristCm + " cm"
            );
        }
        if (request.items == null || request.items.isEmpty()) {
            throw new ServiceExceptionResponse(ERROR1401, 400);
        }
        if (request.items.size() > maxItemsPerDesign) {
            throw new ServiceExceptionResponse(
                    ERROR1404,
                    400,
                    "At most " + maxItemsPerDesign + " items are allowed per design"
            );
        }
        validateItems(request.items);
    }

    public static void validateItems(List<DesignItemDto> items) {
        for (DesignItemDto item : items) {
            if (item == null || item.productId == null) {
                throw new ServiceExceptionResponse(ERROR1001, 400, "Design item productId is required");
            }
            if (item.quantity != null && (item.quantity < 1 || item.quantity > 999)) {
                throw new ServiceExceptionResponse(ERROR1001, 400, "Item quantity must be between 1 and 999");
            }
        }
    }

    private DesignValidator() {
    }
}
