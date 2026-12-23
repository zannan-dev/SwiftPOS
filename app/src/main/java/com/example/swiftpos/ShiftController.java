package com.example.swiftpos;

import android.app.Dialog;
import android.content.Context;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ShiftController {
    private final MainActivity activity;
    private final PosRepository repo;
    private int periodDays = 1; // 1 = Today, 7 = 7 Days, 30 = 30 Days

    private final SimpleDateFormat df = new SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault());

    public ShiftController(MainActivity activity, PosRepository repo) {
        this.activity = activity;
        this.repo = repo;
    }

    public View buildView() {
        Context ctx = activity;
        LinearLayout root = UiHelper.vBox(ctx);
        root.setBackgroundColor(UiHelper.col(ctx, R.color.bg_page));

        // Header
        LinearLayout header = UiHelper.hBox(ctx);
        header.setBackgroundColor(UiHelper.col(ctx, R.color.bg_surface));
        header.setPadding(UiHelper.dp(ctx, 16), UiHelper.dp(ctx, 14), UiHelper.dp(ctx, 16), UiHelper.dp(ctx, 12));
        LinearLayout tc = UiHelper.vBox(ctx);
        tc.addView(UiHelper.label(ctx, "Shift & Reports", 22, R.color.text_primary, true));
        tc.addView(UiHelper.label(ctx, "Cash drawer, sales KPIs & CSV export", 12, R.color.text_secondary, false));
        header.addView(tc, UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        TextView csvBtn = UiHelper.pillButton(ctx, "Export CSV", false);
        csvBtn.setPadding(UiHelper.dp(ctx, 12), UiHelper.dp(ctx, 7), UiHelper.dp(ctx, 12), UiHelper.dp(ctx, 7));
        csvBtn.setOnClickListener(v -> {
            String csv = repo.buildSalesCsv(periodStartMillis());
            UiHelper.shareText(ctx, "SwiftPOS Sales Report CSV", csv);
        });
        header.addView(csvBtn);
        root.addView(header);

        View div = new View(ctx);
        div.setBackgroundColor(UiHelper.col(ctx, R.color.border_subtle));
        root.addView(div, UiHelper.lp(ViewGroup.LayoutParams.MATCH_PARENT, 1));

        ScrollView scroll = new ScrollView(ctx);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout body = UiHelper.vBox(ctx);
        body.setPadding(UiHelper.dp(ctx, 12), UiHelper.dp(ctx, 12), UiHelper.dp(ctx, 12), UiHelper.dp(ctx, 24));
        scroll.addView(body);
        root.addView(scroll, UiHelper.lp(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        // 1. Shift Management Card
        body.addView(buildShiftCard(ctx), UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 14));

        // 2. Period selector
        LinearLayout pRow = UiHelper.hBox(ctx);
        pRow.addView(UiHelper.label(ctx, "Sales Analytics", 16, R.color.text_primary, true), UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        int[] days = { 1, 7, 30 };
        String[] labels = { "Today", "7D", "30D" };
        for (int i = 0; i < 3; i++) {
            final int d = days[i];
            boolean act = periodDays == d;
            TextView pill = UiHelper.label(ctx, labels[i], 12, act ? R.color.on_accent : R.color.text_secondary, true);
            pill.setPadding(UiHelper.dp(ctx, 11), UiHelper.dp(ctx, 5), UiHelper.dp(ctx, 11), UiHelper.dp(ctx, 5));
            pill.setBackground(act
                    ? UiHelper.roundRect(UiHelper.col(ctx, R.color.accent), 99, ctx)
                    : UiHelper.borderedRect(ctx, UiHelper.col(ctx, R.color.bg_surface), UiHelper.col(ctx, R.color.border_subtle), 99));
            pill.setOnClickListener(v -> {
                periodDays = d;
                activity.refreshActiveTab();
            });
            pRow.addView(pill, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 6, 0, 0, 0));
        }
        body.addView(pRow, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 2, 0, 2, 10));

        // 3. Analytics KPIs & Bars
        buildAnalytics(ctx, body);

        // 4. Closed Shifts History
        if (!repo.closedShifts.isEmpty()) {
            body.addView(UiHelper.label(ctx, "Closed Shift History", 15, R.color.text_primary, true),
                    UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 2, 14, 0, 8));
            for (Models.Shift s : repo.closedShifts) {
                LinearLayout sc = UiHelper.vBox(ctx);
                sc.setBackground(UiHelper.cardBg(ctx, 12));
                sc.setPadding(UiHelper.dp(ctx, 14), UiHelper.dp(ctx, 11), UiHelper.dp(ctx, 14), UiHelper.dp(ctx, 11));
                sc.addView(UiHelper.label(ctx, df.format(new Date(s.openedAt)) + " → " + df.format(new Date(s.closedAt)), 12.5f, R.color.text_primary, true));
                double diff = s.actualCash - s.expectedCash();
                String detail = "Expected " + repo.moneyExact(s.expectedCash()) + " · Actual " + repo.moneyExact(s.actualCash)
                        + " · Diff " + (diff >= 0 ? "+" : "") + repo.moneyExact(diff);
                sc.addView(UiHelper.label(ctx, detail, 11.5f, Math.abs(diff) > 0.05 ? R.color.danger : R.color.green, false));
                body.addView(sc, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 8));
            }
        }

        return root;
    }

    private View buildShiftCard(Context ctx) {
        LinearLayout card = UiHelper.vBox(ctx);
        card.setBackground(UiHelper.cardBg(ctx, 16));
        card.setPadding(UiHelper.dp(ctx, 16), UiHelper.dp(ctx, 14), UiHelper.dp(ctx, 16), UiHelper.dp(ctx, 14));

        Models.Shift s = repo.currentShift;
        if (s == null || !s.isOpen) {
            card.addView(UiHelper.label(ctx, "No active shift", 16, R.color.text_primary, true));
            card.addView(UiHelper.label(ctx, "Open a shift to track opening cash, pay ins/outs, and drawer reconciliation.", 12.5f, R.color.text_secondary, false),
                    UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 4, 0, 12));
            TextView openBtn = UiHelper.pillButton(ctx, "Open Shift", true);
            openBtn.setOnClickListener(v -> showOpenShiftDialog());
            card.addView(openBtn, UiHelper.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            return card;
        }

        LinearLayout top = UiHelper.hBox(ctx);
        top.addView(UiHelper.label(ctx, "Active Shift", 16, R.color.text_primary, true), UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        top.addView(UiHelper.badge(ctx, "OPEN", UiHelper.col(ctx, R.color.green), UiHelper.col(ctx, R.color.green_soft)));
        card.addView(top);
        card.addView(UiHelper.label(ctx, "Started " + df.format(new Date(s.openedAt)), 11.5f, R.color.text_secondary, false),
                UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 2, 0, 10));

        addRow(card, "Opening cash", repo.moneyExact(s.openingCash), R.color.text_secondary, false);
        addRow(card, "Cash sales", repo.moneyExact(s.cashSales), R.color.text_secondary, false);
        if (s.cashRefunds > 0.005) addRow(card, "Cash refunds", "-" + repo.moneyExact(s.cashRefunds), R.color.danger, false);
        addRow(card, "Pay ins / Pay outs", "+" + repo.money(s.totalPayIns()) + " / -" + repo.money(s.totalPayOuts()), R.color.text_secondary, false);
        addRow(card, "Card + UPI sales", repo.moneyExact(s.cardSales + s.upiSales), R.color.text_secondary, false);

        View line = new View(ctx);
        line.setBackgroundColor(UiHelper.col(ctx, R.color.border_subtle));
        card.addView(line, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, 1, 0, 8, 0, 8));
        addRow(card, "Expected cash in drawer", repo.moneyExact(s.expectedCash()), R.color.accent, true);

        LinearLayout actions = UiHelper.hBox(ctx);
        TextView payIn = UiHelper.pillButton(ctx, "Pay In", false);
        payIn.setOnClickListener(v -> showCashMoveDialog(true));
        TextView payOut = UiHelper.pillButton(ctx, "Pay Out", false);
        payOut.setOnClickListener(v -> showCashMoveDialog(false));
        TextView close = UiHelper.pillButton(ctx, "Close Shift", true);
        close.setOnClickListener(v -> showCloseShiftDialog());

        actions.addView(payIn, UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        actions.addView(UiHelper.hSpacer(ctx, 6));
        actions.addView(payOut, UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        actions.addView(UiHelper.hSpacer(ctx, 6));
        actions.addView(close, UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.2f));
        card.addView(actions, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 12, 0, 0));

        return card;
    }

    private void buildAnalytics(Context ctx, LinearLayout body) {
        long since = periodStartMillis();
        double gross = 0, refunds = 0, tax = 0, cost = 0, discounts = 0;
        int saleCount = 0;

        Map<String, Double> payMap = new HashMap<>();
        Map<String, Double> itemRev = new HashMap<>();
        Map<String, Integer> itemQty = new HashMap<>();
        Map<String, Double> catRev = new HashMap<>();

        for (Models.Receipt r : repo.receipts) {
            if (r.timestamp < since) continue;
            if (r.refunded) {
                refunds += r.total;
                continue;
            }
            saleCount++;
            gross += r.total;
            tax += r.taxAmount;
            discounts += r.discountAmount;
            cost += r.totalCost();

            payMap.put("Cash", payMap.getOrDefault("Cash", 0.0) + r.cashPaid);
            payMap.put("Card", payMap.getOrDefault("Card", 0.0) + r.cardPaid);
            payMap.put("UPI", payMap.getOrDefault("UPI", 0.0) + r.upiPaid);

            for (Models.CartLine l : r.lines) {
                itemRev.put(l.name, itemRev.getOrDefault(l.name, 0.0) + l.lineTotal());
                itemQty.put(l.name, itemQty.getOrDefault(l.name, 0) + l.quantity);
                Models.Category c = repo.findCategory(l.categoryId);
                String cn = c != null ? c.name : "Other";
                catRev.put(cn, catRev.getOrDefault(cn, 0.0) + l.lineTotal());
            }
        }

        double estProfit = gross - tax - cost;
        double avgTicket = saleCount > 0 ? gross / saleCount : 0;

        // 2x2 KPI Grid
        LinearLayout r1 = UiHelper.hBox(ctx);
        r1.addView(kpiCard(ctx, "Net Sales", repo.moneyExact(gross), saleCount + " receipts", R.color.accent), UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        r1.addView(UiHelper.hSpacer(ctx, 8));
        r1.addView(kpiCard(ctx, "Est. Profit", repo.moneyExact(estProfit), "After tax & cost", R.color.green), UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        body.addView(r1, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 8));

        LinearLayout r2 = UiHelper.hBox(ctx);
        r2.addView(kpiCard(ctx, "Avg. Ticket", repo.moneyExact(avgTicket), "Discounts: " + repo.money(discounts), R.color.blue), UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        r2.addView(UiHelper.hSpacer(ctx, 8));
        r2.addView(kpiCard(ctx, "Refunds", repo.moneyExact(refunds), "Tax: " + repo.money(tax), R.color.danger), UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        body.addView(r2, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 12));

        // Payment breakdown card
        body.addView(buildBarCard(ctx, "Sales by Payment Type", payMap, null, UiHelper.col(ctx, R.color.accent)),
                UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 10));

        // Top Selling Items card
        body.addView(buildBarCard(ctx, "Top Selling Items", itemRev, itemQty, UiHelper.col(ctx, R.color.blue)),
                UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 10));

        // Sales by Category
        body.addView(buildBarCard(ctx, "Sales by Category", catRev, null, UiHelper.col(ctx, R.color.amber)));
    }

    private View kpiCard(Context ctx, String title, String value, String sub, int accentRes) {
        LinearLayout card = UiHelper.vBox(ctx);
        card.setBackground(UiHelper.cardBg(ctx, 14));
        card.setPadding(UiHelper.dp(ctx, 14), UiHelper.dp(ctx, 12), UiHelper.dp(ctx, 14), UiHelper.dp(ctx, 12));
        card.addView(UiHelper.label(ctx, title, 11.5f, R.color.text_secondary, true));
        card.addView(UiHelper.labelColor(ctx, value, 19, UiHelper.col(ctx, accentRes), true),
                UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 3, 0, 2));
        card.addView(UiHelper.label(ctx, sub, 11, R.color.text_muted, false));
        return card;
    }

    private View buildBarCard(Context ctx, String title, Map<String, Double> data, Map<String, Integer> qtyMap, int barColor) {
        LinearLayout card = UiHelper.vBox(ctx);
        card.setBackground(UiHelper.cardBg(ctx, 14));
        card.setPadding(UiHelper.dp(ctx, 14), UiHelper.dp(ctx, 13), UiHelper.dp(ctx, 14), UiHelper.dp(ctx, 13));
        card.addView(UiHelper.label(ctx, title, 14.5f, R.color.text_primary, true),
                UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 8));

        List<Map.Entry<String, Double>> entries = new ArrayList<>();
        double max = 0;
        for (Map.Entry<String, Double> e : data.entrySet()) {
            if (e.getValue() > 0.005) {
                entries.add(e);
                if (e.getValue() > max) max = e.getValue();
            }
        }
        Collections.sort(entries, (a, b) -> Double.compare(b.getValue(), a.getValue()));

        if (entries.isEmpty()) {
            card.addView(UiHelper.label(ctx, "No sales recorded in this period.", 12.5f, R.color.text_muted, false));
            return card;
        }

        int limit = Math.min(entries.size(), 5);
        for (int i = 0; i < limit; i++) {
            Map.Entry<String, Double> e = entries.get(i);
            String label = e.getKey();
            if (qtyMap != null && qtyMap.containsKey(label)) {
                label += " (×" + qtyMap.get(label) + ")";
            }
            LinearLayout lr = UiHelper.hBox(ctx);
            lr.addView(UiHelper.label(ctx, label, 12.5f, R.color.text_primary, false), UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            lr.addView(UiHelper.label(ctx, repo.moneyExact(e.getValue()), 12.5f, R.color.text_primary, true));
            card.addView(lr, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 3, 0, 3));

            LinearLayout track = UiHelper.hBox(ctx);
            track.setBackground(UiHelper.roundRect(UiHelper.col(ctx, R.color.bg_surface_alt), 6, ctx));
            float ratio = max > 0 ? (float) (e.getValue() / max) : 0f;
            View fill = new View(ctx);
            fill.setBackground(UiHelper.roundRect(barColor, 6, ctx));
            track.addView(fill, new LinearLayout.LayoutParams(0, UiHelper.dp(ctx, 7), Math.max(0.02f, ratio)));
            if (ratio < 0.99f) {
                track.addView(new View(ctx), new LinearLayout.LayoutParams(0, 1, 1f - ratio));
            }
            card.addView(track, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, UiHelper.dp(ctx, 7), 0, 0, 0, 6));
        }
        return card;
    }

    private void showOpenShiftDialog() {
        Context ctx = activity;
        LinearLayout shell = UiHelper.dialogShell(ctx, "Open Shift");
        final Dialog dialog = UiHelper.makeDialog(ctx, shell);
        EditText etFloat = UiHelper.input(ctx, "Opening cash in drawer", "2000", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        shell.addView(etFloat, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 14));
        LinearLayout row = UiHelper.hBox(ctx);
        TextView cancel = UiHelper.pillButton(ctx, "Cancel", false);
        cancel.setOnClickListener(v -> dialog.dismiss());
        row.addView(cancel, UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        row.addView(UiHelper.hSpacer(ctx, 8));
        TextView ok = UiHelper.pillButton(ctx, "Open", true);
        ok.setOnClickListener(v -> {
            Models.Shift s = new Models.Shift();
            s.id = Models.newId();
            s.openedAt = System.currentTimeMillis();
            s.isOpen = true;
            s.openingCash = Math.max(0, UiHelper.parseDouble(etFloat.getText().toString(), 0));
            repo.currentShift = s;
            repo.save();
            dialog.dismiss();
            activity.refreshActiveTab();
        });
        row.addView(ok, UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        shell.addView(row);
        dialog.show();
    }

    private void showCashMoveDialog(boolean isPayIn) {
        Context ctx = activity;
        LinearLayout shell = UiHelper.dialogShell(ctx, isPayIn ? "Pay In (Add Cash)" : "Pay Out (Expense)");
        final Dialog dialog = UiHelper.makeDialog(ctx, shell);
        EditText etAmt = UiHelper.input(ctx, "Amount", "", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        EditText etNote = UiHelper.input(ctx, isPayIn ? "Reason (e.g. Change float)" : "Reason (e.g. Supplies)", "", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        shell.addView(etAmt, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 8));
        shell.addView(etNote, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 14));
        LinearLayout row = UiHelper.hBox(ctx);
        TextView cancel = UiHelper.pillButton(ctx, "Cancel", false);
        cancel.setOnClickListener(v -> dialog.dismiss());
        row.addView(cancel, UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        row.addView(UiHelper.hSpacer(ctx, 8));
        TextView ok = UiHelper.pillButton(ctx, isPayIn ? "Add Cash" : "Record Payout", true);
        ok.setOnClickListener(v -> {
            double amt = UiHelper.parseDouble(etAmt.getText().toString(), 0);
            if (amt <= 0) { UiHelper.toast(ctx, "Enter valid amount"); return; }
            if (repo.currentShift != null && repo.currentShift.isOpen) {
                repo.currentShift.movements.add(new Models.CashMovement(System.currentTimeMillis(), isPayIn, amt, etNote.getText().toString().trim()));
                repo.save();
            }
            dialog.dismiss();
            activity.refreshActiveTab();
        });
        row.addView(ok, UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        shell.addView(row);
        dialog.show();
    }

    private void showCloseShiftDialog() {
        Context ctx = activity;
        Models.Shift s = repo.currentShift;
        if (s == null) return;
        LinearLayout shell = UiHelper.dialogShell(ctx, "Close Shift");
        final Dialog dialog = UiHelper.makeDialog(ctx, shell);

        double expected = s.expectedCash();
        shell.addView(UiHelper.label(ctx, "Expected cash: " + repo.moneyExact(expected), 14, R.color.accent, true),
                UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 10));
        EditText etActual = UiHelper.input(ctx, "Actual counted cash", String.format(Locale.US, "%.2f", expected),
                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        shell.addView(etActual, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 14));

        LinearLayout row = UiHelper.hBox(ctx);
        TextView cancel = UiHelper.pillButton(ctx, "Cancel", false);
        cancel.setOnClickListener(v -> dialog.dismiss());
        row.addView(cancel, UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        row.addView(UiHelper.hSpacer(ctx, 8));
        TextView close = UiHelper.pillButton(ctx, "Close Shift", true);
        close.setOnClickListener(v -> {
            s.actualCash = UiHelper.parseDouble(etActual.getText().toString(), expected);
            s.closedAt = System.currentTimeMillis();
            s.isOpen = false;
            repo.closedShifts.add(0, s);
            repo.currentShift = null;
            repo.save();
            dialog.dismiss();
            activity.refreshActiveTab();
            UiHelper.toast(ctx, "Shift closed & archived");
        });
        row.addView(close, UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        shell.addView(row);
        dialog.show();
    }

    private void addRow(LinearLayout parent, String left, String right, int colorRes, boolean bold) {
        LinearLayout row = UiHelper.hBox(activity);
        row.addView(UiHelper.label(activity, left, bold ? 14.5f : 12.5f, colorRes, bold), UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        row.addView(UiHelper.label(activity, right, bold ? 14.5f : 12.5f, colorRes, bold));
        parent.addView(row, UiHelper.lpMargins(activity, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 2, 0, 2));
    }

    private long periodStartMillis() {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        if (periodDays > 1) cal.add(Calendar.DAY_OF_YEAR, -(periodDays - 1));
        return cal.getTimeInMillis();
    }
}
