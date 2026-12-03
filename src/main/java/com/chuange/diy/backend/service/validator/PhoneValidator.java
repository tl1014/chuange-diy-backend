package com.chuange.diy.backend.service.validator;

import com.chuange.diy.backend.model.db.embeddable.PhoneNumber;

import java.util.regex.Pattern;

public class PhoneValidator {

    private static final Pattern DIAL_CODE_PATTERN = Pattern.compile("^[1-9]\\d{0,3}$");
    private static final Pattern CN_PHONE_PATTERN = Pattern.compile(
            "^1[3-9]\\d{9}$|^(0\\d{2,3}-?)?[1-9]\\d{6,7}(-\\d{1,6})?$"
    );
    private static final Pattern INTL_LOCAL_PHONE_PATTERN = Pattern.compile("^[0-9][0-9\\s-]{5,14}$");

    public static boolean isValidDialCode(String dialCode, boolean skipMandatory) {
        if (dialCode == null || dialCode.isBlank()) {
            return skipMandatory;
        }
        return DIAL_CODE_PATTERN.matcher(dialCode.trim()).matches();
    }

    public static boolean isValidPhone(PhoneNumber phone, boolean skipMandatory) {
        if (phone == null || phone.isEmpty()) {
            return skipMandatory;
        }
        String trimmedNumber = phone.getNumber().trim();
        if (trimmedNumber.length() > 30) {
            return false;
        }
        String countryCode = phone.getCountryCode();
        if (countryCode == null || countryCode.isBlank() || !AddressValidator.isISO2Country(countryCode.trim())) {
            return false;
        }
        String dialCode = phone.getDialCode();
        if (dialCode == null || dialCode.isBlank() || !DIAL_CODE_PATTERN.matcher(dialCode.trim()).matches()) {
            return false;
        }
        if ("86".equals(dialCode.trim())) {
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
