package com.chuange.diy.backend.service.validator;

import com.chuange.diy.backend.lib.ComparisonUtils;
import com.chuange.diy.backend.model.db.embeddable.PhoneNumber;
import com.chuange.diy.backend.model.exception.ServiceExceptionResponse;

import java.util.regex.Pattern;

import static com.chuange.diy.backend.model.exception.AppError.ERROR1006;
import static com.chuange.diy.backend.model.exception.AppError.ERROR1007;
import static com.chuange.diy.backend.model.exception.AppError.ERROR1008;
import static com.chuange.diy.backend.model.exception.AppError.ERROR1009;
import static com.chuange.diy.backend.model.exception.AppError.ERROR101;
import static com.chuange.diy.backend.model.exception.AppError.ERROR106;

public class UserValidator {

    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[a-zA-Z0-9_-]{3,30}$");
    private static final Pattern PASSWORD_PATTERN = Pattern.compile("^(?=.*[a-z])(?=.*[A-Z])(?=.*[0-9]).{8,128}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[-!#$%&'*+/0-9=?A-Z^_a-z{|}~](\\.?[-!#$%&'*+/0-9=?A-Z^_a-z`{|}~])*@[a-zA-Z0-9](-?\\.?[a-zA-Z0-9])*\\.[a-zA-Z](-?[a-zA-Z0-9])+$"
    );

    public static void validateRegister(String username,
                                        String email,
                                        String password,
                                        String name,
                                        PhoneNumber phone) {
        if (!isValidUsername(username)) {
            throw new ServiceExceptionResponse(ERROR106, 400, "Username must be 3-30 letters, digits, '_' or '-'");
        }
        if (!isValidEmail(email, false)) {
            throw new ServiceExceptionResponse(ERROR1008, 400);
        }
        if (!isValidPassword(password, false)) {
            throw new ServiceExceptionResponse(ERROR1007, 400);
        }
        if (!isValidName(name, true)) {
            throw new ServiceExceptionResponse(ERROR1009, 400, "Name must be at most 80 characters");
        }
        if (!PhoneValidator.isValidPhone(phone, true)) {
            throw new ServiceExceptionResponse(ERROR1006, 400);
        }
    }

    public static void validateLogin(String account, String password) {
        if (account == null || account.isBlank() || password == null || password.isBlank()) {
            throw new ServiceExceptionResponse(ERROR101, 400, "Account and password are required");
        }
        if (ComparisonUtils.isStringLongerThan(account.trim(), 120) || ComparisonUtils.isStringLongerThan(password, 128)) {
            throw new ServiceExceptionResponse(ERROR101, 400, "Account or password exceeds maximum length");
        }
    }

    public static void validateProfileUpdate(String name, PhoneNumber phone) {
        if (!isValidName(name, true)) {
            throw new ServiceExceptionResponse(ERROR1009, 400, "Name must be at most 80 characters");
        }
        if (!PhoneValidator.isValidPhone(phone, true)) {
            throw new ServiceExceptionResponse(ERROR1006, 400);
        }
    }

    public static void validatePasswordChange(String currentPassword, String newPassword) {
        if (currentPassword == null || currentPassword.isBlank()
                || ComparisonUtils.isStringLongerThan(currentPassword, 128)) {
            throw new ServiceExceptionResponse(ERROR101, 400, "Current password is required");
        }
        if (!isValidPassword(newPassword, false)) {
            throw new ServiceExceptionResponse(ERROR1007, 400);
        }
    }

    public static boolean isValidUsername(String username) {
        if (username == null || username.isBlank()) {
            return false;
        }
        return USERNAME_PATTERN.matcher(username.trim()).matches();
    }

    public static boolean isValidPassword(String password, boolean skipMandatory) {
        if (password == null || password.isEmpty()) {
            return skipMandatory;
        }
        return PASSWORD_PATTERN.matcher(password).matches();
    }

    public static boolean isValidEmail(String email, boolean skipMandatory) {
        if (email == null || email.isBlank()) {
            return skipMandatory;
        }
        String trimmed = email.trim();
        if (trimmed.length() > 120) {
            return false;
        }
        if (!EMAIL_PATTERN.matcher(trimmed).matches()) {
            return false;
        }
        String[] parts = trimmed.split("@");
        if (parts.length != 2 || parts[0].length() > 64) {
            return false;
        }
        String[] domainParts = parts[1].split("\\.");
        for (String domainPart : domainParts) {
            if (domainPart.length() > 64) {
                return false;
            }
        }
        return true;
    }

    public static boolean isValidName(String name, boolean skipMandatory) {
        if (name == null || name.isBlank()) {
            return skipMandatory;
        }
        return !ComparisonUtils.isStringLongerThan(name.trim(), 80);
    }

    private UserValidator() {
    }
}
