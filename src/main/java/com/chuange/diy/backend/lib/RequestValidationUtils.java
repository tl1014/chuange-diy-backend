package com.chuange.diy.backend.lib;

import com.chuange.diy.backend.model.exception.ServiceExceptionResponse;

import static com.chuange.diy.backend.model.exception.AppError.ERROR101;

public class RequestValidationUtils {
    private static final String NOT_POSITIVE = " is not positive";

    public static void validateString(String input, boolean nullable, int max, String inputName) {
        if (!nullable) {
            checkNonBlank(input, inputName);
        }
        if (ComparisonUtils.isStringLongerThan(input, max)) {
            throw new ServiceExceptionResponse(ERROR101, 400, inputName + " is longer than " + max);
        }
    }

    public static void validateString(String input, boolean nullable, String regex, String inputName) {
        if (!nullable) {
            checkNonBlank(input, inputName);
        } else if (input == null || input.isBlank()) {
            return;
        }
        if (!input.matches(regex)) {
            throw new ServiceExceptionResponse(ERROR101, 400, inputName + " does not match required format");
        }
    }

    public static void checkNonNull(Object o, String inputName) {
        if (o == null) {
            throw new ServiceExceptionResponse(ERROR101, 400, inputName + " is required");
        }
    }

    public static void checkNonBlank(String input, String inputName) {
        if (input == null || input.isBlank()) {
            throw new ServiceExceptionResponse(ERROR101, 400, inputName + " is required");
        }
    }

    public static void checkPositive(Long i, String inputName) {
        if (i == null || i <= 0) {
            throw new ServiceExceptionResponse(ERROR101, 400, inputName + NOT_POSITIVE);
        }
    }

    public static void checkPositive(Integer i, String inputName) {
        if (i == null || i <= 0) {
            throw new ServiceExceptionResponse(ERROR101, 400, inputName + NOT_POSITIVE);
        }
    }

    private RequestValidationUtils() {
    }
}
