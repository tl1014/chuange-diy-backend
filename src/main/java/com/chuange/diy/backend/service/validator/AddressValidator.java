package com.chuange.diy.backend.service.validator;

import com.chuange.diy.backend.lib.ComparisonUtils;
import com.chuange.diy.backend.model.db.embeddable.Address;
import com.chuange.diy.backend.model.exception.ServiceExceptionResponse;

import java.util.Locale;
import java.util.MissingResourceException;
import java.util.regex.Pattern;

import static com.chuange.diy.backend.model.exception.AppError.ERROR1010;

public class AddressValidator {

    private static final Pattern PROVINCE_PATTERN = Pattern.compile("^[A-Za-z0-9\\u4e00-\\u9fa5 -]{1,20}$");

    public static void validate(Address address, boolean isOptional) {
        if (address == null) {
            if (!isOptional) {
                throw new ServiceExceptionResponse(ERROR1010, 400, "Address is mandatory");
            }
            return;
        }
        if (address.getAddressLine1() == null || address.getAddressLine1().isBlank()
                || ComparisonUtils.isStringLongerThan(address.getAddressLine1().trim(), 120)) {
            throw new ServiceExceptionResponse(ERROR1010, 400, "Invalid addressLine1");
        }
        if (ComparisonUtils.isStringLongerThan(address.getAddressLine2(), 120)) {
            throw new ServiceExceptionResponse(ERROR1010, 400, "Invalid addressLine2");
        }
        if (!isOptional && (address.getCity() == null || address.getCity().isBlank())) {
            throw new ServiceExceptionResponse(ERROR1010, 400, "City is required");
        }
        if (ComparisonUtils.isStringLongerThan(address.getCity(), 50)) {
            throw new ServiceExceptionResponse(ERROR1010, 400, "Invalid city");
        }
        if (!isOptional && (address.getProvinceCode() == null || address.getProvinceCode().isBlank())) {
            throw new ServiceExceptionResponse(ERROR1010, 400, "Province/State is required");
        }
        if (address.getProvinceCode() != null && !address.getProvinceCode().isBlank()
                && !PROVINCE_PATTERN.matcher(address.getProvinceCode().trim()).matches()) {
            throw new ServiceExceptionResponse(ERROR1010, 400, "Invalid provinceCode");
        }
        if (!isOptional && (address.getPostalCode() == null || address.getPostalCode().isBlank())) {
            throw new ServiceExceptionResponse(ERROR1010, 400, "Postal code is required");
        }
        if (ComparisonUtils.isStringLongerThan(address.getPostalCode(), 20)) {
            throw new ServiceExceptionResponse(ERROR1010, 400, "Invalid postalCode");
        }
        if (!isOptional && (address.getCountryCode() == null || address.getCountryCode().isBlank())) {
            throw new ServiceExceptionResponse(ERROR1010, 400, "Country/region code is required");
        }
        if (address.getCountryCode() != null && !address.getCountryCode().isBlank()
                && !isISO2Country(address.getCountryCode().trim())) {
            throw new ServiceExceptionResponse(ERROR1010, 400, "Invalid countryCode");
        }
    }

    public static boolean isISO2Country(String country) {
        if (country == null || country.length() != 2) {
            return false;
        }
        Locale locale = new Locale.Builder().setRegion(country.toUpperCase(Locale.ROOT)).build();
        try {
            return !locale.getISO3Country().isEmpty();
        } catch (MissingResourceException e) {
            return false;
        }
    }

    private AddressValidator() {
    }
}
