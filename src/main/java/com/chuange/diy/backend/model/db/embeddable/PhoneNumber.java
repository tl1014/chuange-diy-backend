package com.chuange.diy.backend.model.db.embeddable;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.util.Locale;

@Embeddable
public class PhoneNumber {

    @Column(name = "phone_country_code", length = 2)
    private String countryCode;

    @Column(name = "phone_dial_code", length = 5)
    private String dialCode;

    @Column(name = "phone_number", length = 30)
    private String number;

    public PhoneNumber() {
    }

    public PhoneNumber(String countryCode, String dialCode, String number) {
        this.countryCode = countryCode;
        this.dialCode = dialCode;
        this.number = number;
    }

    @JsonIgnore
    public boolean isEmpty() {
        return number == null || number.isBlank();
    }

    @JsonIgnore
    public String getFormatted() {
        if (isEmpty()) {
            return "";
        }
        String cleanNumber = number.trim();
        if (dialCode != null && !dialCode.isBlank()) {
            return "+" + dialCode.trim() + " " + cleanNumber;
        }
        return cleanNumber;
    }

    public PhoneNumber normalized() {
        if (isEmpty()) {
            return null;
        }
        String cleanCountry = (countryCode == null || countryCode.isBlank())
                ? "CN"
                : countryCode.trim().toUpperCase(Locale.ROOT);
        String cleanDial = (dialCode == null || dialCode.isBlank())
                ? "86"
                : dialCode.trim().replaceFirst("^\\+", "");
        return new PhoneNumber(cleanCountry, cleanDial, number.trim());
    }

    public String getCountryCode() {
        return countryCode;
    }

    public void setCountryCode(String countryCode) {
        this.countryCode = countryCode;
    }

    public String getDialCode() {
        return dialCode;
    }

    public void setDialCode(String dialCode) {
        this.dialCode = dialCode;
    }

    public String getNumber() {
        return number;
    }

    public void setNumber(String number) {
        this.number = number;
    }
}
