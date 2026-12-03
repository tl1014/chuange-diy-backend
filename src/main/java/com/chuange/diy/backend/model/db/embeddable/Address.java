package com.chuange.diy.backend.model.db.embeddable;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public class Address {

    @Column(length = 120)
    private String addressLine1;

    @Column(length = 120)
    private String addressLine2;

    @Column(length = 50)
    private String city;

    @Column(length = 20)
    private String provinceCode;

    @Column(length = 20)
    private String postalCode;

    @Column(length = 3)
    private String countryCode;

    @JsonIgnore
    public String getFullAddress() {
        if (addressLine1 == null || addressLine1.isBlank()) {
            return "";
        }
        StringBuilder sb = new StringBuilder(addressLine1.trim());
        if (addressLine2 != null && !addressLine2.isBlank()) {
            sb.append(" ").append(addressLine2.trim());
        }
        if (city != null && !city.isBlank()) {
            sb.append(", ").append(city.trim());
        }
        if (provinceCode != null && !provinceCode.isBlank()) {
            sb.append(", ").append(provinceCode.trim());
        }
        if (postalCode != null && !postalCode.isBlank()) {
            sb.append(", ").append(postalCode.trim());
        }
        if (countryCode != null && !countryCode.isBlank()) {
            sb.append(", ").append(countryCode.trim());
        }
        return sb.toString();
    }

    public String getAddressLine1() {
        return addressLine1;
    }

    public void setAddressLine1(String addressLine1) {
        this.addressLine1 = addressLine1;
    }

    public String getAddressLine2() {
        return addressLine2;
    }

    public void setAddressLine2(String addressLine2) {
        this.addressLine2 = addressLine2;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getProvinceCode() {
        return provinceCode;
    }

    public void setProvinceCode(String provinceCode) {
        this.provinceCode = provinceCode;
    }

    public String getPostalCode() {
        return postalCode;
    }

    public void setPostalCode(String postalCode) {
        this.postalCode = postalCode;
    }

    public String getCountryCode() {
        return countryCode;
    }

    public void setCountryCode(String countryCode) {
        this.countryCode = countryCode;
    }
}
