package com.tdb.meals.util;

public final class PhoneNumberNormalizer {

    public static final String INDIAN_MOBILE_PATTERN =
            "^\\s*(?:\\+91[\\s().-]*)?[6-9](?:[\\s().-]*\\d){9}\\s*$";

    private PhoneNumberNormalizer() {
    }

    public static String normalize(String phone) {
        String normalized = phone.replaceAll("[\\s().-]", "");
        return normalized.startsWith("+91") ? normalized : "+91" + normalized;
    }
}