package com.example.swiftpos;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class ReceiptsController {
    private final MainActivity activity;
    private final PosRepository repo;
    private String searchQuery = "";
    private LinearLayout listHost;
    private TextView tvSummary;

    private final SimpleDateFormat fullDate = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault());
    private final SimpleDateFormat timeFmt = new SimpleDateFormat("dd MMM · hh:mm a", Locale.getDefault());

    public ReceiptsController(MainActivity activity, PosRepository repo) {
        this.activity = activity;
        this.repo = repo;
    }

    public View buildView() {
        Context ctx = activity;
        LinearLayout root = UiHelper.vBox(ctx);
        root.setBackgroundColor(UiHelper.col(ctx, R.color.bg_page));

        // Header
        LinearLayout header = UiHelper.vBox(ctx);
        header.setBackgroundColor(UiHelper.col(ctx, R.color.bg_surface));
        header.setPadding(UiHelper.dp(ctx, 16), UiHelper.dp(ctx, 14), UiHelper.dp(ctx, 16), UiHelper.dp(ctx, 12));
        header.addView(UiHelper.label(ctx, "Receipts", 22, R.color.text_primary, true));
        tvSummary = UiHelper.label(ctx, "", 12.5f, R.color.text_secondary, false);
        header.addView(tvSummary, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 2, 0, 0));
        root.addView(header);

        View div = new View(ctx);
        div.setBackgroundColor(UiHelper.col(ctx, R.color.border_subtle));
        root.addView(div, UiHelper.lp(ViewGroup.LayoutParams.MATCH_PARENT, 1));

        // Search
        LinearLayout searchWrap = UiHelper.hBox(ctx);
        searchWrap.setBackground(UiHelper.borderedRect(ctx, UiHelper.col(ctx, R.color.bg_surface), UiHelper.col(ctx, R.color.border_subtle), 12));
        searchWrap.setPadding(UiHelper.dp(ctx, 12), 0, UiHelper.dp(ctx, 10), 0);
        ImageView icSearch = new ImageView(ctx);
        icSearch.setImageResource(R.drawable.ic_search);
        searchWrap.addView(icSearch, UiHelper.lp(UiHelper.dp(ctx, 18), UiHelper.dp(ctx, 18)));
        EditText etSearch = new EditText(ctx);
        etSearch.setHint("Search receipt #, customer, or method…");
        etSearch.setText(searchQuery);
        etSearch.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        etSearch.setTextColor(UiHelper.col(ctx, R.color.text_primary));
        etSearch.setHintTextColor(UiHelper.col(ctx, R.color.text_muted));
        etSearch.setBackgroundColor(Color.TRANSPARENT);
        etSearch.setSingleLine(true);
        etSearch.setPadding(UiHelper.dp(ctx, 8), UiHelper.dp(ctx, 10), UiHelper.dp(ctx, 4), UiHelper.dp(ctx, 10));
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s != null ? s.toString().trim().toLowerCase(Locale.getDefault()) : "";
                renderList();
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        searchWrap.addView(etSearch, UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        root.addView(searchWrap, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 12, 10, 12, 8));

        ScrollView scroll = new ScrollView(ctx);
        scroll.setVerticalScrollBarEnabled(false);
        listHost = UiHelper.vBox(ctx);
        listHost.setPadding(UiHelper.dp(ctx, 12), UiHelper.dp(ctx, 2), UiHelper.dp(ctx, 12), UiHelper.dp(ctx, 20));
        scroll.addView(listHost);
        root.addView(scroll, UiHelper.lp(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        renderList();
        return root;
    }

    private void renderList() {
        Context ctx = activity;
        listHost.removeAllViews();

        long todayStart = startOfToday();
        double todayNet = 0;
        int todayCount = 0;
        int shown = 0;

        for (Models.Receipt r : repo.receipts) {
            if (r.timestamp >= todayStart && !r.refunded) {
                todayNet += r.total;
                todayCount++;
            }
            if (!searchQuery.isEmpty()) {
                boolean mNum = r.receiptNumber.toLowerCase(Locale.getDefault()).contains(searchQuery);
                boolean mCust = r.customerName != null && r.customerName.toLowerCase(Locale.getDefault()).contains(searchQuery);
                boolean mPay = r.paymentMethod != null && r.paymentMethod.toLowerCase(Locale.getDefault()).contains(searchQuery);
                if (!mNum && !mCust && !mPay) continue;
            }
            shown++;
            listHost.addView(buildReceiptRow(r), UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 8));
        }

        tvSummary.setText("Today: " + todayCount + (todayCount == 1 ? " sale · " : " sales · ") + repo.moneyExact(todayNet));

        if (shown == 0) {
            TextView empty = UiHelper.label(ctx, "No receipts found.", 14, R.color.text_secondary, false);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, UiHelper.dp(ctx, 48), 0, 0);
            listHost.addView(empty, UiHelper.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
    }

    private View buildReceiptRow(Models.Receipt r) {
        Context ctx = activity;
        LinearLayout card = UiHelper.hBox(ctx);
        card.setBackground(UiHelper.rippleCard(ctx, UiHelper.col(ctx, R.color.bg_surface), UiHelper.col(ctx, R.color.border_subtle), 14));
        card.setPadding(UiHelper.dp(ctx, 14), UiHelper.dp(ctx, 12), UiHelper.dp(ctx, 14), UiHelper.dp(ctx, 12));

        LinearLayout left = UiHelper.vBox(ctx);
        LinearLayout top = UiHelper.hBox(ctx);
        top.addView(UiHelper.label(ctx, r.receiptNumber, 15, R.color.text_primary, true));
        top.addView(UiHelper.hSpacer(ctx, 8));
        if (r.refunded) {
            top.addView(UiHelper.badge(ctx, "REFUNDED", UiHelper.col(ctx, R.color.danger), UiHelper.col(ctx, R.color.danger_soft)));
        } else {
            top.addView(UiHelper.badge(ctx, r.paymentMethod, UiHelper.col(ctx, R.color.accent), UiHelper.col(ctx, R.color.accent_soft)));
        }
        left.addView(top);

        String sub = timeFmt.format(new Date(r.timestamp));
        if (r.customerName != null && !r.customerName.isEmpty()) sub += " · " + r.customerName;
        else if (r.ticketName != null && !r.ticketName.isEmpty()) sub += " · " + r.ticketName;
        left.addView(UiHelper.label(ctx, sub, 12, R.color.text_secondary, false),
                UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 4, 0, 0));

        card.addView(left, UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        TextView amt = UiHelper.labelColor(ctx, repo.moneyExact(r.total), 15.5f,
                r.refunded ? UiHelper.col(ctx, R.color.text_muted) : UiHelper.col(ctx, R.color.text_primary), true);
        card.addView(amt);

        card.setOnClickListener(v -> showDetailDialog(r));
        return card;
    }

    private void showDetailDialog(Models.Receipt r) {
        Context ctx = activity;
        LinearLayout shell = UiHelper.dialogShell(ctx, "Receipt " + r.receiptNumber);
        ScrollView sv = new ScrollView(ctx);
        sv.addView(shell);
        final Dialog dialog = UiHelper.makeDialog(ctx, sv);

        shell.addView(UiHelper.label(ctx, fullDate.format(new Date(r.timestamp)), 12.5f, R.color.text_secondary, false));
        if (r.customerName != null && !r.customerName.isEmpty()) {
            shell.addView(UiHelper.label(ctx, "Customer: " + r.customerName, 12.5f, R.color.text_secondary, false));
        }
        if (r.ticketName != null && !r.ticketName.isEmpty()) {
            shell.addView(UiHelper.label(ctx, "Order: " + r.ticketName, 12.5f, R.color.text_secondary, false));
        }
        if (r.refunded) {
            TextView b = UiHelper.badge(ctx, "REFUNDED", UiHelper.col(ctx, R.color.danger), UiHelper.col(ctx, R.color.danger_soft));
            shell.addView(b, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 8, 0, 0));
        }

        shell.addView(UiHelper.spacer(ctx, 12));
        for (Models.CartLine l : r.lines) {
            LinearLayout lr = UiHelper.hBox(ctx);
            lr.addView(UiHelper.label(ctx, l.name + "  ×" + l.quantity, 13.5f, R.color.text_primary, false), UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            lr.addView(UiHelper.label(ctx, repo.moneyExact(l.lineTotal()), 13.5f, R.color.text_primary, true));
            shell.addView(lr, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 3, 0, 3));
        }

        View line = new View(ctx);
        line.setBackgroundColor(UiHelper.col(ctx, R.color.border_subtle));
        shell.addView(line, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, 1, 0, 10, 0, 10));

        addRow(shell, "Subtotal", repo.moneyExact(r.subtotal), R.color.text_secondary, false);
        if (r.discountAmount > 0.005) {
            addRow(shell, "Discount (" + r.discountLabel + ")", "-" + repo.moneyExact(r.discountAmount), R.color.danger, false);
        }
        if (r.taxAmount > 0.005) {
            addRow(shell, r.taxLabel + (r.taxInclusive ? " (incl.)" : ""), repo.moneyExact(r.taxAmount), R.color.text_secondary, false);
        }
        addRow(shell, "Total", repo.moneyExact(r.total), R.color.text_primary, true);

        shell.addView(UiHelper.spacer(ctx, 6));
        String payDetail = "Paid via " + r.paymentMethod;
        if ("Cash".equals(r.paymentMethod) && r.cashTendered > 0) {
            payDetail += " · Tendered " + repo.moneyExact(r.cashTendered) + " · Change " + repo.moneyExact(r.changeDue);
        } else if ("Split".equals(r.paymentMethod)) {
            payDetail += " · Cash " + repo.moneyExact(r.cashPaid) + " / Card " + repo.moneyExact(r.cardPaid)
                    + (r.upiPaid > 0 ? " / UPI " + repo.moneyExact(r.upiPaid) : "");
        }
        shell.addView(UiHelper.label(ctx, payDetail, 12, R.color.text_secondary, false));

        shell.addView(UiHelper.spacer(ctx, 16));
        LinearLayout actions = UiHelper.hBox(ctx);
        TextView shareBtn = UiHelper.pillButton(ctx, "Share", false);
        shareBtn.setOnClickListener(v -> UiHelper.shareText(ctx, "Receipt " + r.receiptNumber, repo.buildReceiptText(r)));
        actions.addView(shareBtn, UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        if (!r.refunded) {
            actions.addView(UiHelper.hSpacer(ctx, 8));
            TextView refundBtn = UiHelper.pillButton(ctx, "Refund", false);
            refundBtn.setTextColor(UiHelper.col(ctx, R.color.danger));
            refundBtn.setOnClickListener(v -> UiHelper.confirm(
                    ctx,
                    "Issue full refund?",
                    "Refund " + repo.moneyExact(r.total) + " for " + r.receiptNumber + "? Tracked item stock will be restored.",
                    "Refund",
                    () -> {
                        issueRefund(r);
                        dialog.dismiss();
                        renderList();
                    }
            ));
            actions.addView(refundBtn, UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        }
        shell.addView(actions, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 8));

        TextView close = UiHelper.pillButton(ctx, "Close", true);
        close.setOnClickListener(v -> dialog.dismiss());
        shell.addView(close, UiHelper.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        dialog.show();
    }

    private void issueRefund(Models.Receipt r) {
        r.refunded = true;
        r.refundedAmount = r.total;
        r.refundedAt = System.currentTimeMillis();

        // Restore stock
        for (Models.CartLine l : r.lines) {
            Models.Item item = repo.findItem(l.itemId);
            if (item != null && item.trackStock) {
                item.stock += l.quantity;
            }
        }
        // Adjust active shift drawer cash if refunded during same open shift
        if (repo.currentShift != null && repo.currentShift.isOpen && r.cashPaid > 0) {
            repo.currentShift.cashRefunds += r.cashPaid;
        }
        // Adjust customer stats
        if (r.customerId != null && !r.customerId.isEmpty()) {
            Models.Customer c = repo.findCustomer(r.customerId);
            if (c != null) {
                c.totalSpent = Math.max(0, c.totalSpent - r.total);
                c.points = Math.max(0, c.points - r.pointsEarned);
            }
        }
        repo.save();
        UiHelper.toast(activity, "Refund issued for " + r.receiptNumber);
    }

    private void addRow(LinearLayout parent, String left, String right, int colorRes, boolean bold) {
        LinearLayout row = UiHelper.hBox(activity);
        row.addView(UiHelper.label(activity, left, bold ? 15 : 13, colorRes, bold), UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        row.addView(UiHelper.label(activity, right, bold ? 15 : 13, colorRes, bold));
        parent.addView(row, UiHelper.lpMargins(activity, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 2, 0, 2));
    }

    private long startOfToday() {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTimeInMillis();
    }
}
