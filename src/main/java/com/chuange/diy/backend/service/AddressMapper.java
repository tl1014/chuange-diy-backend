package com.chuange.diy.backend.service;

import com.chuange.diy.backend.model.db.embeddable.Address;

public class AddressMapper {

    /**
     * Updates target address with non-null values from source.
     */
    public static void map(Address target, Address source) {
        if (target == null || source == null) {
            return;
        }
        if (source.getAddressLine1() != null) {
            target.setAddressLine1(source.getAddressLine1().trim());
        }
        if (source.getAddressLine2() != null) {
            target.setAddressLine2(source.getAddressLine2().trim());
        }
        if (source.getCountryCode() != null) {
            target.setCountryCode(source.getCountryCode().trim());
        }
        if (source.getProvinceCode() != null) {
            target.setProvinceCode(source.getProvinceCode().trim());
        }
        if (source.getCity() != null) {
            target.setCity(source.getCity().trim());
        }
        if (source.getPostalCode() != null) {
            target.setPostalCode(source.getPostalCode().trim());
        }
    }

    private AddressMapper() {
    }
}
