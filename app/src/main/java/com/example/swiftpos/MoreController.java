package com.example.swiftpos;

import android.app.Dialog;
import android.content.Context;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class MoreController {
    private final MainActivity activity;
    private final PosRepository repo;

    public MoreController(MainActivity activity, PosRepository repo) {
        this.activity = activity;
        this.repo = repo;
    }

    public View buildView() {
        Context ctx = activity;
        LinearLayout root = UiHelper.vBox(ctx);
        root.setBackgroundColor(UiHelper.col(ctx, R.color.bg_page));

        LinearLayout header = UiHelper.vBox(ctx);
        header.setBackgroundColor(UiHelper.col(ctx, R.color.bg_surface));
        header.setPadding(UiHelper.dp(ctx, 16), UiHelper.dp(ctx, 14), UiHelper.dp(ctx, 16), UiHelper.dp(ctx, 12));
        header.addView(UiHelper.label(ctx, "Customers & Settings", 22, R.color.text_primary, true));
        header.addView(UiHelper.label(ctx, "Loyalty CRM, tax, currency & store options", 12, R.color.text_secondary, false));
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

        // 1. Customers & Loyalty Section
        LinearLayout cHeader = UiHelper.hBox(ctx);
        cHeader.addView(UiHelper.label(ctx, "Customers & Loyalty (" + repo.customers.size() + ")", 15.5f, R.color.text_primary, true),
                UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        TextView addCust = UiHelper.pillButton(ctx, "+ Add", true);
        addCust.setPadding(UiHelper.dp(ctx, 12), UiHelper.dp(ctx, 6), UiHelper.dp(ctx, 12), UiHelper.dp(ctx, 6));
        addCust.setOnClickListener(v -> showCustomerDialog(null));
        cHeader.addView(addCust);
        body.addView(cHeader, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 2, 0, 2, 8));

        if (repo.customers.isEmpty()) {
            body.addView(UiHelper.label(ctx, "No customers added yet.", 13, R.color.text_muted, false));
        } else {
            for (Models.Customer c : repo.customers) {
                LinearLayout card = UiHelper.hBox(ctx);
                card.setBackground(UiHelper.rippleCard(ctx, UiHelper.col(ctx, R.color.bg_surface), UiHelper.col(ctx, R.color.border_subtle), 14));
                card.setPadding(UiHelper.dp(ctx, 14), UiHelper.dp(ctx, 12), UiHelper.dp(ctx, 14), UiHelper.dp(ctx, 12));

                LinearLayout info = UiHelper.vBox(ctx);
                info.addView(UiHelper.label(ctx, c.name, 14.5f, R.color.text_primary, true));
                String contact = c.phone.isEmpty() ? c.email : c.phone;
                if (!contact.isEmpty()) info.addView(UiHelper.label(ctx, contact, 12, R.color.text_secondary, false));
                info.addView(UiHelper.label(ctx, c.visits + " visits · Spent " + repo.money(c.totalSpent), 11.5f, R.color.text_muted, false));
                card.addView(info, UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

                card.addView(UiHelper.badge(ctx, c.points + " pts", UiHelper.col(ctx, R.color.amber), UiHelper.col(ctx, R.color.amber_soft)));
                card.setOnClickListener(v -> showCustomerDialog(c));
                body.addView(card, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 8));
            }
        }

        // 2. Store Settings Card
        body.addView(UiHelper.label(ctx, "Store Settings", 15.5f, R.color.text_primary, true),
                UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 2, 14, 0, 8));

        LinearLayout sCard = UiHelper.vBox(ctx);
        sCard.setBackground(UiHelper.cardBg(ctx, 16));
        sCard.setPadding(UiHelper.dp(ctx, 14), UiHelper.dp(ctx, 14), UiHelper.dp(ctx, 14), UiHelper.dp(ctx, 14));

        sCard.addView(UiHelper.label(ctx, "Store name", 12, R.color.text_secondary, true));
        EditText etStore = UiHelper.input(ctx, "Store name", repo.settings.storeName, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        sCard.addView(etStore, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 4, 0, 10));

        // Currency presets
        sCard.addView(UiHelper.label(ctx, "Currency symbol", 12, R.color.text_secondary, true));
        final String[] currencies = { "₹", "$", "€", "£", "AED" };
        final String[] selCur = { repo.settings.currencySymbol };
        LinearLayout curRow = UiHelper.hBox(ctx);
        final TextView[] curBtns = new TextView[currencies.length];
        Runnable refCur = () -> {
            for (int i = 0; i < currencies.length; i++) {
                boolean act = currencies[i].equals(selCur[0]);
                curBtns[i].setTextColor(act ? UiHelper.col(ctx, R.color.on_accent) : UiHelper.col(ctx, R.color.text_secondary));
                curBtns[i].setBackground(act
                        ? UiHelper.roundRect(UiHelper.col(ctx, R.color.accent), 8, ctx)
                        : UiHelper.borderedRect(ctx, UiHelper.col(ctx, R.color.bg_surface_alt), UiHelper.col(ctx, R.color.border_subtle), 8));
            }
        };
        for (int i = 0; i < currencies.length; i++) {
            final String sym = currencies[i];
            TextView b = UiHelper.label(ctx, sym, 12.5f, R.color.text_secondary, true);
            b.setGravity(Gravity.CENTER);
            b.setPadding(0, UiHelper.dp(ctx, 8), 0, UiHelper.dp(ctx, 8));
            b.setOnClickListener(v -> { selCur[0] = sym; refCur.run(); });
            curBtns[i] = b;
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
            if (i > 0) p.leftMargin = UiHelper.dp(ctx, 6);
            curRow.addView(b, p);
        }
        refCur.run();
        sCard.addView(curRow, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 4, 0, 10));

        // Tax config
        sCard.addView(UiHelper.label(ctx, "Tax name & rate (%)", 12, R.color.text_secondary, true));
        LinearLayout taxRow = UiHelper.hBox(ctx);
        EditText etTaxName = UiHelper.input(ctx, "GST / Tax", repo.settings.taxName, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
        EditText etTaxRate = UiHelper.input(ctx, "Rate %", String.valueOf(repo.settings.taxRatePercent), InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        taxRow.addView(etTaxName, UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        taxRow.addView(UiHelper.hSpacer(ctx, 8));
        taxRow.addView(etTaxRate, UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        sCard.addView(taxRow, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 4, 0, 8));

        CheckBox cbInclusive = new CheckBox(ctx);
        cbInclusive.setText("Tax included in item prices");
        cbInclusive.setTextColor(UiHelper.col(ctx, R.color.text_primary));
        cbInclusive.setChecked(repo.settings.taxInclusive);
        sCard.addView(cbInclusive);

        CheckBox cbOpenTickets = new CheckBox(ctx);
        cbOpenTickets.setText("Enable Open Tickets (saved table orders)");
        cbOpenTickets.setTextColor(UiHelper.col(ctx, R.color.text_primary));
        cbOpenTickets.setChecked(repo.settings.openTicketsEnabled);
        sCard.addView(cbOpenTickets);

        sCard.addView(UiHelper.label(ctx, "Loyalty: spend amount per 1 point", 12, R.color.text_secondary, true),
                UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 8, 0, 0));
        EditText etLoyalty = UiHelper.input(ctx, "e.g. 100", String.valueOf(repo.settings.spendPerPoint), InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        sCard.addView(etLoyalty, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 4, 0, 10));

        sCard.addView(UiHelper.label(ctx, "Receipt footer message", 12, R.color.text_secondary, true));
        EditText etFooter = UiHelper.input(ctx, "Thank you!", repo.settings.receiptFooter, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        sCard.addView(etFooter, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 4, 0, 14));

        TextView saveSettings = UiHelper.pillButton(ctx, "Save Settings", true);
        saveSettings.setOnClickListener(v -> {
            String sn = etStore.getText().toString().trim();
            repo.settings.storeName = sn.isEmpty() ? "SwiftPOS Store" : sn;
            repo.settings.currencySymbol = selCur[0];
            repo.settings.taxName = etTaxName.getText().toString().trim();
            repo.settings.taxRatePercent = Math.max(0, UiHelper.parseDouble(etTaxRate.getText().toString(), 0));
            repo.settings.taxInclusive = cbInclusive.isChecked();
            repo.settings.openTicketsEnabled = cbOpenTickets.isChecked();
            repo.settings.spendPerPoint = Math.max(1, UiHelper.parseDouble(etLoyalty.getText().toString(), 100));
            repo.settings.receiptFooter = etFooter.getText().toString().trim();
            repo.save();
            UiHelper.toast(ctx, "Settings saved");
            activity.refreshActiveTab();
        });
        sCard.addView(saveSettings, UiHelper.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        body.addView(sCard);

        // Reset Demo Data button
        TextView resetBtn = UiHelper.pillButton(ctx, "Reset Demo Data", false);
        resetBtn.setTextColor(UiHelper.col(ctx, R.color.danger));
        resetBtn.setOnClickListener(v -> UiHelper.confirm(
                ctx,
                "Reset all store data?",
                "This restores the sample cafe catalog, receipts, customers, and open shift.",
                "Reset",
                () -> {
                    repo.resetDemoData();
                    UiHelper.toast(ctx, "Demo data restored");
                    activity.refreshActiveTab();
                }
        ));
        body.addView(resetBtn, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 14, 0, 4));

        // About note
        body.addView(UiHelper.label(ctx, "SwiftPOS v1.0 · Original offline-first POS register", 11.5f, R.color.text_muted, false),
                UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 4, 8, 4, 0));

        return root;
    }

    private void showCustomerDialog(Models.Customer existing) {
        Context ctx = activity;
        LinearLayout shell = UiHelper.dialogShell(ctx, existing != null ? "Edit Customer" : "New Customer");
        final Dialog dialog = UiHelper.makeDialog(ctx, shell);

        EditText etName = UiHelper.input(ctx, "Full name", existing != null ? existing.name : "", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        EditText etPhone = UiHelper.input(ctx, "Phone", existing != null ? existing.phone : "", InputType.TYPE_CLASS_PHONE);
        EditText etEmail = UiHelper.input(ctx, "Email", existing != null ? existing.email : "", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        EditText etNote = UiHelper.input(ctx, "Preferences / notes", existing != null ? existing.note : "", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        shell.addView(etName, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 8));
        shell.addView(etPhone, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 8));
        shell.addView(etEmail, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 8));
        shell.addView(etNote, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 14));

        LinearLayout row = UiHelper.hBox(ctx);
        if (existing != null) {
            TextView del = UiHelper.pillButton(ctx, "Delete", false);
            del.setTextColor(UiHelper.col(ctx, R.color.danger));
            del.setOnClickListener(v -> {
                repo.customers.remove(existing);
                repo.save();
                dialog.dismiss();
                activity.refreshActiveTab();
            });
            row.addView(del, UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.9f));
            row.addView(UiHelper.hSpacer(ctx, 8));
        }
        TextView cancel = UiHelper.pillButton(ctx, "Cancel", false);
        cancel.setOnClickListener(v -> dialog.dismiss());
        row.addView(cancel, UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        row.addView(UiHelper.hSpacer(ctx, 8));
        TextView save = UiHelper.pillButton(ctx, "Save", true);
        save.setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            if (name.isEmpty()) { UiHelper.toast(ctx, "Enter customer name"); return; }
            if (existing != null) {
                existing.name = name;
                existing.phone = etPhone.getText().toString().trim();
                existing.email = etEmail.getText().toString().trim();
                existing.note = etNote.getText().toString().trim();
            } else {
                repo.customers.add(new Models.Customer(Models.newId(), name,
                        etPhone.getText().toString().trim(),
                        etEmail.getText().toString().trim(),
                        etNote.getText().toString().trim(), 0, 0, 0));
            }
            repo.save();
            dialog.dismiss();
            activity.refreshActiveTab();
        });
        row.addView(save, UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        shell.addView(row);
        dialog.show();
    }
}
