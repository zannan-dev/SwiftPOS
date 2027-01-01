package com.example.swiftpos;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

/** Small pure functions shared by the checkout UI; money represented in integer paise. */
public final class CheckoutRules {
    private CheckoutRules() {}

    public static int adjustQuantity(int current, int delta) {
        return (int) Math.max(0L, Math.min(9999L, (long) current + delta));
    }

    public static long parsePaise(String raw) {
        if (raw == null || raw.trim().isEmpty()) return -1;
        try {
            BigDecimal rupees = new BigDecimal(raw.trim());
            if (rupees.signum() < 0 || rupees.scale() > 2 || rupees.compareTo(new BigDecimal("100000000")) > 0)
                return -1;
            return rupees.movePointRight(2).setScale(0, RoundingMode.UNNECESSARY).longValueExact();
        } catch (RuntimeException invalid) { return -1; }
    }

    public static boolean isExactSku(String input) {
        return input != null && "TEA-001".equalsIgnoreCase(input.trim());
    }

    public static boolean matchesTea(String input, String category) {
        if (!("All items".equals(category) || "Beverages".equals(category) || "Favorites".equals(category))) return false;
        String query = input == null ? "" : input.trim().toLowerCase(Locale.ROOT);
        return query.isEmpty() || "black tea".contains(query) || "tea-001".contains(query)
                || "കട്ടൻ ചായ".contains(query);
    }
}
