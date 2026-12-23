package com.example.swiftpos;

/**
 * Pure Java POS calculation engine (zero Android dependencies) so all billing,
 * discount, tax, split-payment, loyalty, and shift-reconciliation math can be
 * verified directly with JVM unit tests.
 */
public final class PosEngine {

    private PosEngine() {}

    public static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    public static double computeDiscount(double subtotal, boolean isPercent, double value) {
        if (subtotal <= 0 || value <= 0) return 0.0;
        double raw = isPercent ? subtotal * (value / 100.0) : value;
        return round2(Math.min(raw, subtotal));
    }

    public static double computeTax(double taxableAmountAfterDiscount, double taxRatePercent, boolean taxInclusive) {
        if (taxableAmountAfterDiscount <= 0 || taxRatePercent <= 0) return 0.0;
        if (taxInclusive) {
            return round2(taxableAmountAfterDiscount - (taxableAmountAfterDiscount / (1.0 + taxRatePercent / 100.0)));
        }
        return round2(taxableAmountAfterDiscount * (taxRatePercent / 100.0));
    }

    public static double computeGrandTotal(double subtotal, double discountAmount, double taxRatePercent, boolean taxInclusive) {
        double afterDisc = Math.max(0.0, subtotal - discountAmount);
        if (taxInclusive) return round2(afterDisc);
        double tax = computeTax(afterDisc, taxRatePercent, false);
        return round2(afterDisc + tax);
    }

    public static double computeChange(double grandTotal, double cashTendered) {
        double diff = cashTendered - grandTotal;
        return diff > 0.004 ? round2(diff) : 0.0;
    }

    public static boolean isSplitBalanced(double grandTotal, double cashPaid, double cardPaid, double upiPaid) {
        if (cashPaid < -0.001 || cardPaid < -0.001 || upiPaid < -0.001) return false;
        double sum = cashPaid + cardPaid + upiPaid;
        return Math.abs(sum - grandTotal) <= 0.05;
    }

    public static int computePointsEarned(double total, double spendPerPoint) {
        if (total <= 0 || spendPerPoint <= 0) return 0;
        return Math.max(0, (int) Math.floor(total / spendPerPoint));
    }

    public static double computeExpectedCash(double openingCash, double cashSales, double cashRefunds,
                                             double payIns, double payOuts) {
        return round2(openingCash + cashSales - cashRefunds + payIns - payOuts);
    }

    public static double computeShiftDiscrepancy(double expectedCash, double actualCash) {
        return round2(actualCash - expectedCash);
    }

    public static double computeMarginPercent(double sellingPrice, double costPrice) {
        if (sellingPrice <= 0) return 0.0;
        return round2(((sellingPrice - costPrice) / sellingPrice) * 100.0);
    }

    public static String escapeCsv(String value) {
        if (value == null) return "";
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
