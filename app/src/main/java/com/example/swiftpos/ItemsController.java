package com.example.swiftpos;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class ItemsController {
    private static final int SUB_ITEMS = 0;
    private static final int SUB_CATEGORIES = 1;
    private static final int SUB_DISCOUNTS = 2;

    private final MainActivity activity;
    private final PosRepository repo;
    private int subTab = SUB_ITEMS;
    private boolean lowStockOnly = false;

    private LinearLayout contentHost;
    private TextView[] subBtns;
    private TextView btnAdd;

    public ItemsController(MainActivity activity, PosRepository repo) {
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
        tc.addView(UiHelper.label(ctx, "Catalog", 22, R.color.text_primary, true));
        int low = repo.lowStockCount();
        String subText = repo.items.size() + " items · " + repo.categories.size() + " categories"
                + (low > 0 ? " · " + low + " low stock" : "");
        tc.addView(UiHelper.label(ctx, subText, 12, low > 0 ? R.color.danger : R.color.text_secondary, low > 0));
        header.addView(tc, UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        btnAdd = UiHelper.pillButton(ctx, "+ Add", true);
        btnAdd.setPadding(UiHelper.dp(ctx, 14), UiHelper.dp(ctx, 8), UiHelper.dp(ctx, 14), UiHelper.dp(ctx, 8));
        btnAdd.setOnClickListener(v -> {
            if (subTab == SUB_ITEMS) showItemDialog(null);
            else if (subTab == SUB_CATEGORIES) showCategoryDialog(null);
            else showDiscountDialog(null);
        });
        header.addView(btnAdd);
        root.addView(header);

        // Sub-tabs
        LinearLayout tabs = UiHelper.hBox(ctx);
        tabs.setBackgroundColor(UiHelper.col(ctx, R.color.bg_surface));
        tabs.setPadding(UiHelper.dp(ctx, 12), 0, UiHelper.dp(ctx, 12), UiHelper.dp(ctx, 10));
        String[] names = { "Items", "Categories", "Discounts" };
        subBtns = new TextView[3];
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            TextView t = UiHelper.label(ctx, names[i], 13, R.color.text_secondary, true);
            t.setGravity(Gravity.CENTER);
            t.setPadding(UiHelper.dp(ctx, 8), UiHelper.dp(ctx, 8), UiHelper.dp(ctx, 8), UiHelper.dp(ctx, 8));
            t.setOnClickListener(v -> {
                subTab = idx;
                refreshSubTabs();
                renderContent();
            });
            subBtns[i] = t;
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
            if (i > 0) p.leftMargin = UiHelper.dp(ctx, 6);
            tabs.addView(t, p);
        }
        root.addView(tabs);

        View div = new View(ctx);
        div.setBackgroundColor(UiHelper.col(ctx, R.color.border_subtle));
        root.addView(div, UiHelper.lp(ViewGroup.LayoutParams.MATCH_PARENT, 1));

        ScrollView scroll = new ScrollView(ctx);
        scroll.setVerticalScrollBarEnabled(false);
        contentHost = UiHelper.vBox(ctx);
        contentHost.setPadding(UiHelper.dp(ctx, 12), UiHelper.dp(ctx, 12), UiHelper.dp(ctx, 12), UiHelper.dp(ctx, 20));
        scroll.addView(contentHost);
        root.addView(scroll, UiHelper.lp(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        refreshSubTabs();
        renderContent();
        return root;
    }

    private void refreshSubTabs() {
        Context ctx = activity;
        for (int i = 0; i < subBtns.length; i++) {
            boolean active = (i == subTab);
            subBtns[i].setTextColor(active ? UiHelper.col(ctx, R.color.on_accent) : UiHelper.col(ctx, R.color.text_secondary));
            subBtns[i].setBackground(active
                    ? UiHelper.roundRect(UiHelper.col(ctx, R.color.accent), 10, ctx)
                    : UiHelper.borderedRect(ctx, UiHelper.col(ctx, R.color.bg_surface_alt), UiHelper.col(ctx, R.color.border_subtle), 10));
        }
    }

    private void renderContent() {
        contentHost.removeAllViews();
        if (subTab == SUB_ITEMS) renderItems();
        else if (subTab == SUB_CATEGORIES) renderCategories();
        else renderDiscounts();
    }

    private void renderItems() {
        Context ctx = activity;
        int lowCount = repo.lowStockCount();
        if (lowCount > 0 || lowStockOnly) {
            TextView filter = UiHelper.label(ctx,
                    lowStockOnly ? "Showing low-stock items only (tap to show all)" : ("⚠ " + lowCount + " low-stock items — tap to filter"),
                    12, lowStockOnly ? R.color.on_accent : R.color.danger, true);
            filter.setGravity(Gravity.CENTER);
            filter.setPadding(UiHelper.dp(ctx, 12), UiHelper.dp(ctx, 8), UiHelper.dp(ctx, 12), UiHelper.dp(ctx, 8));
            filter.setBackground(UiHelper.roundRect(lowStockOnly ? UiHelper.col(ctx, R.color.danger) : UiHelper.col(ctx, R.color.danger_soft), 10, ctx));
            filter.setOnClickListener(v -> {
                lowStockOnly = !lowStockOnly;
                renderItems();
            });
            contentHost.addView(filter, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 10));
        }

        for (Models.Item item : repo.items) {
            if (lowStockOnly && !item.isLowStock()) continue;
            LinearLayout card = UiHelper.hBox(ctx);
            card.setBackground(UiHelper.rippleCard(ctx, UiHelper.col(ctx, R.color.bg_surface), UiHelper.col(ctx, R.color.border_subtle), 14));
            card.setPadding(UiHelper.dp(ctx, 12), UiHelper.dp(ctx, 12), UiHelper.dp(ctx, 12), UiHelper.dp(ctx, 12));

            View swatch = new View(ctx);
            swatch.setBackground(UiHelper.roundRect(UiHelper.parseColor(item.colorHex, UiHelper.col(ctx, R.color.accent)), 10, ctx));
            card.addView(swatch, UiHelper.lpMargins(ctx, UiHelper.dp(ctx, 12), UiHelper.dp(ctx, 42), 0, 0, 12, 0));

            LinearLayout info = UiHelper.vBox(ctx);
            info.addView(UiHelper.label(ctx, item.name, 14.5f, R.color.text_primary, true));
            Models.Category cat = repo.findCategory(item.categoryId);
            String catName = cat != null ? cat.name : "Uncategorized";
            String sub = catName + (item.sku.isEmpty() ? "" : " · " + item.sku);
            info.addView(UiHelper.label(ctx, sub, 11.5f, R.color.text_secondary, false));
            if (item.trackStock) {
                TextView st = UiHelper.badge(ctx,
                        (item.isLowStock() ? "Low: " : "Stock: ") + item.stock,
                        item.isLowStock() ? UiHelper.col(ctx, R.color.danger) : UiHelper.col(ctx, R.color.text_secondary),
                        item.isLowStock() ? UiHelper.col(ctx, R.color.danger_soft) : UiHelper.col(ctx, R.color.bg_surface_alt));
                info.addView(st, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 5, 0, 0));
            }
            card.addView(info, UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

            LinearLayout right = UiHelper.vBox(ctx);
            right.setGravity(Gravity.END);
            right.addView(UiHelper.labelColor(ctx, repo.money(item.price), 15, UiHelper.col(ctx, R.color.accent), true));
            if (item.cost > 0) {
                double margin = item.price > 0 ? ((item.price - item.cost) / item.price) * 100 : 0;
                right.addView(UiHelper.label(ctx, String.format("%.0f%% margin", margin), 11, R.color.text_muted, false));
            }
            card.addView(right);

            card.setOnClickListener(v -> showItemDialog(item));
            contentHost.addView(card, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 8));
        }
    }

    private void renderCategories() {
        Context ctx = activity;
        for (Models.Category c : repo.categories) {
            int count = 0;
            for (Models.Item i : repo.items) if (c.id.equals(i.categoryId)) count++;
            LinearLayout card = UiHelper.hBox(ctx);
            card.setBackground(UiHelper.rippleCard(ctx, UiHelper.col(ctx, R.color.bg_surface), UiHelper.col(ctx, R.color.border_subtle), 14));
            card.setPadding(UiHelper.dp(ctx, 14), UiHelper.dp(ctx, 14), UiHelper.dp(ctx, 14), UiHelper.dp(ctx, 14));

            View dot = new View(ctx);
            dot.setBackground(UiHelper.roundRect(UiHelper.parseColor(c.colorHex, UiHelper.col(ctx, R.color.accent)), 99, ctx));
            card.addView(dot, UiHelper.lpMargins(ctx, UiHelper.dp(ctx, 16), UiHelper.dp(ctx, 16), 0, 0, 12, 0));
            card.addView(UiHelper.label(ctx, c.name, 15, R.color.text_primary, true), UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            card.addView(UiHelper.label(ctx, count + (count == 1 ? " item" : " items"), 12.5f, R.color.text_secondary, false));
            card.setOnClickListener(v -> showCategoryDialog(c));
            contentHost.addView(card, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 8));
        }
    }

    private void renderDiscounts() {
        Context ctx = activity;
        for (Models.Discount d : repo.discounts) {
            LinearLayout card = UiHelper.hBox(ctx);
            card.setBackground(UiHelper.rippleCard(ctx, UiHelper.col(ctx, R.color.bg_surface), UiHelper.col(ctx, R.color.border_subtle), 14));
            card.setPadding(UiHelper.dp(ctx, 14), UiHelper.dp(ctx, 14), UiHelper.dp(ctx, 14), UiHelper.dp(ctx, 14));
            card.addView(UiHelper.label(ctx, d.name, 15, R.color.text_primary, true), UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            String val = d.isPercent ? (d.value + "% off") : (repo.money(d.value) + " off");
            card.addView(UiHelper.badge(ctx, val, UiHelper.col(ctx, R.color.accent), UiHelper.col(ctx, R.color.accent_soft)));
            card.setOnClickListener(v -> showDiscountDialog(d));
            contentHost.addView(card, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 8));
        }
    }

    private void showItemDialog(Models.Item existing) {
        Context ctx = activity;
        LinearLayout shell = UiHelper.dialogShell(ctx, existing != null ? "Edit Item" : "New Item");
        ScrollView sv = new ScrollView(ctx);
        sv.addView(shell);
        final Dialog dialog = UiHelper.makeDialog(ctx, sv);

        EditText etName = UiHelper.input(ctx, "Item name", existing != null ? existing.name : "", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        EditText etSku = UiHelper.input(ctx, "SKU / barcode (optional)", existing != null ? existing.sku : "", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
        EditText etPrice = UiHelper.input(ctx, "Selling price", existing != null ? String.valueOf(existing.price) : "", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        EditText etCost = UiHelper.input(ctx, "Cost price (for profit)", existing != null ? String.valueOf(existing.cost) : "", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);

        shell.addView(etName, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 8));
        shell.addView(etSku, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 8));

        LinearLayout priceRow = UiHelper.hBox(ctx);
        priceRow.addView(etPrice, UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        priceRow.addView(UiHelper.hSpacer(ctx, 8));
        priceRow.addView(etCost, UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        shell.addView(priceRow, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 10));

        // Category selector pills
        final String[] selCat = { existing != null ? existing.categoryId : (repo.categories.isEmpty() ? "" : repo.categories.get(0).id) };
        shell.addView(UiHelper.label(ctx, "Category", 12, R.color.text_secondary, true));
        LinearLayout catGrid = UiHelper.vBox(ctx);
        if (!repo.categories.isEmpty()) {
            LinearLayout row = null;
            final TextView[] cBtns = new TextView[repo.categories.size()];
            Runnable refreshCats = () -> {
                for (int i = 0; i < repo.categories.size(); i++) {
                    boolean act = repo.categories.get(i).id.equals(selCat[0]);
                    cBtns[i].setTextColor(act ? UiHelper.col(ctx, R.color.on_accent) : UiHelper.col(ctx, R.color.text_secondary));
                    cBtns[i].setBackground(act
                            ? UiHelper.roundRect(UiHelper.col(ctx, R.color.accent), 8, ctx)
                            : UiHelper.borderedRect(ctx, UiHelper.col(ctx, R.color.bg_surface_alt), UiHelper.col(ctx, R.color.border_subtle), 8));
                }
            };
            for (int i = 0; i < repo.categories.size(); i++) {
                if (i % 3 == 0) {
                    row = UiHelper.hBox(ctx);
                    catGrid.addView(row, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 4, 0, 0));
                }
                final Models.Category c = repo.categories.get(i);
                TextView cb = UiHelper.label(ctx, c.name, 11.5f, R.color.text_secondary, true);
                cb.setGravity(Gravity.CENTER);
                cb.setMaxLines(1);
                cb.setPadding(UiHelper.dp(ctx, 6), UiHelper.dp(ctx, 7), UiHelper.dp(ctx, 6), UiHelper.dp(ctx, 7));
                cb.setOnClickListener(v -> { selCat[0] = c.id; refreshCats.run(); });
                cBtns[i] = cb;
                LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
                if (i % 3 != 0) p.leftMargin = UiHelper.dp(ctx, 6);
                row.addView(cb, p);
            }
            refreshCats.run();
        }
        shell.addView(catGrid, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 2, 0, 10));

        // Track stock
        CheckBox cbTrack = new CheckBox(ctx);
        cbTrack.setText("Track inventory stock");
        cbTrack.setTextColor(UiHelper.col(ctx, R.color.text_primary));
        cbTrack.setChecked(existing == null || existing.trackStock);
        shell.addView(cbTrack);

        LinearLayout stockRow = UiHelper.hBox(ctx);
        EditText etStock = UiHelper.input(ctx, "Stock qty", existing != null ? String.valueOf(existing.stock) : "20", InputType.TYPE_CLASS_NUMBER);
        EditText etLow = UiHelper.input(ctx, "Low alert at", existing != null ? String.valueOf(existing.lowStockThreshold) : "5", InputType.TYPE_CLASS_NUMBER);
        stockRow.addView(etStock, UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        stockRow.addView(UiHelper.hSpacer(ctx, 8));
        stockRow.addView(etLow, UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        stockRow.setVisibility(cbTrack.isChecked() ? View.VISIBLE : View.GONE);
        cbTrack.setOnCheckedChangeListener((b, ch) -> stockRow.setVisibility(ch ? View.VISIBLE : View.GONE));
        shell.addView(stockRow, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 4, 0, 10));

        // Color swatches
        final String[] selColor = { existing != null ? existing.colorHex : UiHelper.SWATCH_COLORS[0] };
        shell.addView(UiHelper.label(ctx, "Tile color", 12, R.color.text_secondary, true));
        LinearLayout swRow = UiHelper.hBox(ctx);
        final View[] swViews = new View[UiHelper.SWATCH_COLORS.length];
        Runnable refreshSw = () -> {
            for (int i = 0; i < swViews.length; i++) {
                int c = Color.parseColor(UiHelper.SWATCH_COLORS[i]);
                boolean act = UiHelper.SWATCH_COLORS[i].equalsIgnoreCase(selColor[0]);
                swViews[i].setBackground(UiHelper.borderedRect(ctx, c, act ? UiHelper.col(ctx, R.color.text_primary) : Color.TRANSPARENT, 99));
                swViews[i].setScaleX(act ? 1.15f : 1f);
                swViews[i].setScaleY(act ? 1.15f : 1f);
            }
        };
        for (int i = 0; i < UiHelper.SWATCH_COLORS.length; i++) {
            final String hex = UiHelper.SWATCH_COLORS[i];
            View v = new View(ctx);
            v.setOnClickListener(x -> { selColor[0] = hex; refreshSw.run(); });
            swViews[i] = v;
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(UiHelper.dp(ctx, 28), UiHelper.dp(ctx, 28));
            if (i > 0) p.leftMargin = UiHelper.dp(ctx, 8);
            swRow.addView(v, p);
        }
        refreshSw.run();
        shell.addView(swRow, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 6, 0, 16));

        LinearLayout btnRow = UiHelper.hBox(ctx);
        if (existing != null) {
            TextView del = UiHelper.pillButton(ctx, "Delete", false);
            del.setTextColor(UiHelper.col(ctx, R.color.danger));
            del.setOnClickListener(v -> UiHelper.confirm(ctx, "Delete item?", "Remove " + existing.name + " from catalog?", "Delete", () -> {
                repo.items.remove(existing);
                repo.save();
                dialog.dismiss();
                activity.refreshActiveTab();
            }));
            btnRow.addView(del, UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.9f));
            btnRow.addView(UiHelper.hSpacer(ctx, 8));
        }
        TextView cancel = UiHelper.pillButton(ctx, "Cancel", false);
        cancel.setOnClickListener(v -> dialog.dismiss());
        btnRow.addView(cancel, UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        btnRow.addView(UiHelper.hSpacer(ctx, 8));

        TextView save = UiHelper.pillButton(ctx, "Save", true);
        save.setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            if (name.isEmpty()) { UiHelper.toast(ctx, "Enter item name"); return; }
            double price = UiHelper.parseDouble(etPrice.getText().toString(), 0);
            double cost = UiHelper.parseDouble(etCost.getText().toString(), 0);
            boolean track = cbTrack.isChecked();
            int stock = UiHelper.parseInt(etStock.getText().toString(), 0);
            int low = UiHelper.parseInt(etLow.getText().toString(), 5);
            if (existing != null) {
                existing.name = name;
                existing.sku = etSku.getText().toString().trim();
                existing.categoryId = selCat[0];
                existing.price = price;
                existing.cost = cost;
                existing.trackStock = track;
                existing.stock = stock;
                existing.lowStockThreshold = low;
                existing.colorHex = selColor[0];
            } else {
                repo.items.add(new Models.Item(Models.newId(), name, etSku.getText().toString().trim(),
                        selCat[0], price, cost, track, stock, low, selColor[0]));
            }
            repo.save();
            dialog.dismiss();
            activity.refreshActiveTab();
        });
        btnRow.addView(save, UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        shell.addView(btnRow);
        dialog.show();
    }

    private void showCategoryDialog(Models.Category existing) {
        Context ctx = activity;
        LinearLayout shell = UiHelper.dialogShell(ctx, existing != null ? "Edit Category" : "New Category");
        final Dialog dialog = UiHelper.makeDialog(ctx, shell);

        EditText etName = UiHelper.input(ctx, "Category name", existing != null ? existing.name : "", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        shell.addView(etName, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 14));

        LinearLayout row = UiHelper.hBox(ctx);
        if (existing != null) {
            TextView del = UiHelper.pillButton(ctx, "Delete", false);
            del.setTextColor(UiHelper.col(ctx, R.color.danger));
            del.setOnClickListener(v -> {
                repo.categories.remove(existing);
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
            String n = etName.getText().toString().trim();
            if (n.isEmpty()) { UiHelper.toast(ctx, "Enter category name"); return; }
            if (existing != null) existing.name = n;
            else repo.categories.add(new Models.Category(Models.newId(), n, UiHelper.SWATCH_COLORS[repo.categories.size() % UiHelper.SWATCH_COLORS.length]));
            repo.save();
            dialog.dismiss();
            activity.refreshActiveTab();
        });
        row.addView(save, UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        shell.addView(row);
        dialog.show();
    }

    private void showDiscountDialog(Models.Discount existing) {
        Context ctx = activity;
        LinearLayout shell = UiHelper.dialogShell(ctx, existing != null ? "Edit Discount" : "New Discount");
        final Dialog dialog = UiHelper.makeDialog(ctx, shell);

        EditText etName = UiHelper.input(ctx, "Discount name", existing != null ? existing.name : "", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        EditText etVal = UiHelper.input(ctx, "Value", existing != null ? String.valueOf(existing.value) : "", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        shell.addView(etName, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 8));
        shell.addView(etVal, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 10));

        final boolean[] isPct = { existing == null || existing.isPercent };
        LinearLayout typeRow = UiHelper.hBox(ctx);
        TextView btnPct = UiHelper.label(ctx, "Percent (%)", 13, R.color.text_secondary, true);
        TextView btnFix = UiHelper.label(ctx, "Fixed (" + repo.settings.currencySymbol + ")", 13, R.color.text_secondary, true);
        btnPct.setGravity(Gravity.CENTER);
        btnFix.setGravity(Gravity.CENTER);
        btnPct.setPadding(0, UiHelper.dp(ctx, 9), 0, UiHelper.dp(ctx, 9));
        btnFix.setPadding(0, UiHelper.dp(ctx, 9), 0, UiHelper.dp(ctx, 9));
        Runnable refType = () -> {
            btnPct.setTextColor(isPct[0] ? UiHelper.col(ctx, R.color.on_accent) : UiHelper.col(ctx, R.color.text_secondary));
            btnPct.setBackground(isPct[0] ? UiHelper.roundRect(UiHelper.col(ctx, R.color.accent), 10, ctx) : UiHelper.borderedRect(ctx, UiHelper.col(ctx, R.color.bg_surface_alt), UiHelper.col(ctx, R.color.border_subtle), 10));
            btnFix.setTextColor(!isPct[0] ? UiHelper.col(ctx, R.color.on_accent) : UiHelper.col(ctx, R.color.text_secondary));
            btnFix.setBackground(!isPct[0] ? UiHelper.roundRect(UiHelper.col(ctx, R.color.accent), 10, ctx) : UiHelper.borderedRect(ctx, UiHelper.col(ctx, R.color.bg_surface_alt), UiHelper.col(ctx, R.color.border_subtle), 10));
        };
        btnPct.setOnClickListener(v -> { isPct[0] = true; refType.run(); });
        btnFix.setOnClickListener(v -> { isPct[0] = false; refType.run(); });
        refType.run();
        typeRow.addView(btnPct, UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        typeRow.addView(UiHelper.hSpacer(ctx, 8));
        typeRow.addView(btnFix, UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        shell.addView(typeRow, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 14));

        LinearLayout row = UiHelper.hBox(ctx);
        if (existing != null) {
            TextView del = UiHelper.pillButton(ctx, "Delete", false);
            del.setTextColor(UiHelper.col(ctx, R.color.danger));
            del.setOnClickListener(v -> {
                repo.discounts.remove(existing);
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
            String n = etName.getText().toString().trim();
            double val = UiHelper.parseDouble(etVal.getText().toString(), 0);
            if (n.isEmpty() || val <= 0) { UiHelper.toast(ctx, "Enter valid name & value"); return; }
            if (existing != null) {
                existing.name = n;
                existing.isPercent = isPct[0];
                existing.value = val;
            } else {
                repo.discounts.add(new Models.Discount(Models.newId(), n, isPct[0], val));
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
