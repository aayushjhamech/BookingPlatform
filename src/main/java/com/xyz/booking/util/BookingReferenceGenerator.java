package com.xyz.booking.util;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.util.Locale;

public final class BookingReferenceGenerator {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String ALPHANUMERIC = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private BookingReferenceGenerator() {
    }

    public static String generate() {
        StringBuilder sb = new StringBuilder("BKG-");
        LocalDate today = LocalDate.now();
        sb.append(today.getYear())
                .append(String.format(Locale.ROOT, "%02d", today.getMonthValue()))
                .append(String.format(Locale.ROOT, "%02d", today.getDayOfMonth()))
                .append("-");

        for (int i = 0; i < 8; i++) {
            sb.append(ALPHANUMERIC.charAt(RANDOM.nextInt(ALPHANUMERIC.length())));
        }
        return sb.toString();
    }
}