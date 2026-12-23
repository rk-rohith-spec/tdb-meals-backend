package com.tdb.meals.util;

public final class PhoneNumberNormalizer {

    private PhoneNumberNormalizer() {
    }

    public static String normalize(String phone) {
        return phone.replaceAll("[\\s().-]", "");
    }
}