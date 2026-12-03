package com.chuange.diy.backend.lib;

public class ComparisonUtils {

    /**
     * Only returns true if string length is greater than max length.
     */
    public static boolean isStringLongerThan(String s, int length) {
        if (s == null) {
            return false;
        }
        return s.length() > length;
    }

    private ComparisonUtils() {
    }
}
