package com.chuange.diy.backend.service.validator;

import java.util.regex.Pattern;

public class PhoneValidator {

    private static final Pattern COUNTRY_CODE_PATTERN = Pattern.compile("^\\+[1-9]\\d{0,3}$");
    private static final Pattern CN_PHONE_PATTERN = Pattern.compile(
            "^1[3-9]\\d{9}$|^(0\\d{2,3}-?)?[1-9]\\d{6,7}(-\\d{1,6})?$"
    );
    private static final Pattern INTL_LOCAL_PHONE_PATTERN = Pattern.compile("^[0-9][0-9\\s-]{5,14}$");

    public static boolean isValidCountryCode(String countryCode, boolean skipMandatory) {
        if (countryCode == null || countryCode.isBlank()) {
            return skipMandatory;
        }
        return COUNTRY_CODE_PATTERN.matcher(countryCode.trim()).matches();
    }

    public static boolean isValidPhone(String countryCode, String number, boolean skipMandatory) {
        if (number == null || number.isBlank()) {
            return skipMandatory;
        }
        String trimmedNumber = number.trim();
        if (trimmedNumber.length() > 30) {
            return false;
        }
        String normalizedCode = (countryCode == null || countryCode.isBlank()) ? "+86" : countryCode.trim();
        if (!COUNTRY_CODE_PATTERN.matcher(normalizedCode).matches()) {
            return false;
        }
        if ("+86".equals(normalizedCode)) {
            return CN_PHONE_PATTERN.matcher(trimmedNumber).matches();
        }
        String digits = trimmedNumber.replaceAll("\\D", "");
        return INTL_LOCAL_PHONE_PATTERN.matcher(trimmedNumber).matches()
                && digits.length() >= 6
                && digits.length() <= 15;
    }

    private PhoneValidator() {
    }
}
