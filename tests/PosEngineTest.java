package com.example.swiftpos;

public class PosEngineTest {
    private static int passed = 0;
    private static int failed = 0;

    private static void assertEq(String name, double expected, double actual, double eps) {
        if (Math.abs(expected - actual) <= eps) {
            passed++;
            System.out.println("[PASS] " + name + " -> " + actual);
        } else {
            failed++;
            System.err.println("[FAIL] " + name + ": expected=" + expected + " actual=" + actual);
        }
    }

    private static void assertBool(String name, boolean expected, boolean actual) {
        if (expected == actual) {
            passed++;
            System.out.println("[PASS] " + name + " -> " + actual);
        } else {
            failed++;
            System.err.println("[FAIL] " + name + ": expected=" + expected + " actual=" + actual);
        }
    }

    private static void assertStr(String name, String expected, String actual) {
        if (expected.equals(actual)) {
            passed++;
            System.out.println("[PASS] " + name);
        } else {
            failed++;
            System.err.println("[FAIL] " + name + ": expected=" + expected + " actual=" + actual);
        }
    }

    public static void main(String[] args) {
        // Discounts
        assertEq("Percent discount 10% on 400", 40.0, PosEngine.computeDiscount(400, true, 10), 0.001);
        assertEq("Fixed discount 50 on 300", 50.0, PosEngine.computeDiscount(300, false, 50), 0.001);
        assertEq("Fixed discount capped at subtotal", 120.0, PosEngine.computeDiscount(120, false, 500), 0.001);
        assertEq("Percent discount >100% capped at subtotal", 200.0, PosEngine.computeDiscount(200, true, 150), 0.001);
        assertEq("Negative discount ignored", 0.0, PosEngine.computeDiscount(200, true, -10), 0.001);

        // Taxes & Grand Totals
        assertEq("Tax exclusive 5% on 297", 14.85, PosEngine.computeTax(297, 5, false), 0.001);
        assertEq("Grand total exclusive (330 - 33 + 5% GST)", 311.85, PosEngine.computeGrandTotal(330, 33, 5, false), 0.001);
        assertEq("Tax inclusive 5% inside 105", 5.0, PosEngine.computeTax(105, 5, true), 0.001);
        assertEq("Grand total inclusive stays 105", 105.0, PosEngine.computeGrandTotal(105, 0, 5, true), 0.001);
        assertEq("Zero tax", 0.0, PosEngine.computeTax(500, 0, false), 0.001);

        // Change due & Split payment validation
        assertEq("Change due 500 - 420", 80.0, PosEngine.computeChange(420, 500), 0.001);
        assertEq("Change due exact payment", 0.0, PosEngine.computeChange(420, 420), 0.001);
        assertEq("Change due short payment", 0.0, PosEngine.computeChange(420, 300), 0.001);
        assertBool("Split balanced Cash+Card+UPI", true, PosEngine.isSplitBalanced(300, 100, 150, 50));
        assertBool("Split unbalanced short", false, PosEngine.isSplitBalanced(300, 100, 100, 50));
        assertBool("Split rejects negative leg", false, PosEngine.isSplitBalanced(300, -50, 350, 0));

        // Loyalty points
        assertEq("Loyalty points earned (420 / 100)", 4, PosEngine.computePointsEarned(420, 100), 0.001);
        assertEq("Loyalty points earned (99 / 100)", 0, PosEngine.computePointsEarned(99, 100), 0.001);
        assertEq("Loyalty points disabled (spend=0)", 0, PosEngine.computePointsEarned(500, 0), 0.001);

        // Shift cash reconciliation
        double expected = PosEngine.computeExpectedCash(2000, 420, 50, 300, 150);
        assertEq("Expected drawer cash", 2520.0, expected, 0.001);
        assertEq("Shift overage discrepancy", 20.0, PosEngine.computeShiftDiscrepancy(2520, 2540), 0.001);
        assertEq("Shift shortage discrepancy", -15.5, PosEngine.computeShiftDiscrepancy(2520, 2504.5), 0.001);

        // Profit margin & CSV escaping
        assertEq("Profit margin 140 sell / 42 cost", 70.0, PosEngine.computeMarginPercent(140, 42), 0.001);
        assertEq("Profit margin zero sell price", 0.0, PosEngine.computeMarginPercent(0, 50), 0.001);
        assertStr("CSV escapes quotes & commas", "\"Cafe \"\"Prime\"\", BLR\"", PosEngine.escapeCsv("Cafe \"Prime\", BLR"));

        System.out.println("\nSUMMARY: " + passed + " passed, " + failed + " failed");
        if (failed > 0) System.exit(1);
    }
}
