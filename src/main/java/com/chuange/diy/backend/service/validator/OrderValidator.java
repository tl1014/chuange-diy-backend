package com.chuange.diy.backend.service.validator;

import com.chuange.diy.backend.model.dto.OrderItemRequest;
import com.chuange.diy.backend.model.dto.OrderRequest;
import com.chuange.diy.backend.model.exception.ServiceExceptionResponse;

import java.util.LinkedHashMap;
import java.util.Map;

import static com.chuange.diy.backend.model.exception.AppError.ERROR1001;

public class OrderValidator {

    public static Map<Long, Integer> validateAndGroupItems(OrderRequest request) {
        if (request == null || isBlank(request.name) || isBlank(request.phone) || isBlank(request.address)) {
            throw new ServiceExceptionResponse(ERROR1001, 400, "Recipient name, phone, and shipping address are required");
        }
        if (request.items == null || request.items.isEmpty()) {
            throw new ServiceExceptionResponse(ERROR1001, 400, "Order items cannot be empty");
        }

        Map<Long, Integer> grouped = new LinkedHashMap<>();
        for (OrderItemRequest line : request.items) {
            if (line == null || line.productId == null || line.quantity == null
                    || line.quantity < 1 || line.quantity > 999) {
                throw new ServiceExceptionResponse(ERROR1001, 400, "Order item quantity must be between 1 and 999");
            }
            int qty = grouped.getOrDefault(line.productId, 0) + line.quantity;
            if (qty > 999) {
                throw new ServiceExceptionResponse(ERROR1001, 400, "Single product quantity cannot exceed 999");
            }
            grouped.put(line.productId, qty);
        }
        return grouped;
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    private OrderValidator() {
    }
}
