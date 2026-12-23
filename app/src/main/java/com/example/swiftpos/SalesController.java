package com.example.swiftpos;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class SalesController {
    private final MainActivity activity;
    private final PosRepository repo;

    private String selectedCategoryId = "ALL";
    private String searchQuery = "";
    private boolean gridMode = true;

    // Active cart / ticket state
    private final List<Models.CartLine> cart = new ArrayList<>();
    private String editingTicketId = null;
    private String ticketName = "";
    private String ticketComment = "";
    private String selectedCustomerId = null;
    private String discountLabel = "";
    private boolean discountIsPercent = true;
    private double discountValue = 0;

    // Dynamic UI refs
    private LinearLayout catStrip;
    private LinearLayout catalogHost;
    private TextView tvChargeTitle;
    private TextView tvChargeSub;
    private TextView tvTicketBadge;
    private TextView btnOpenTickets;
    private TextView tvStoreSubtitle;

    public SalesController(MainActivity activity, PosRepository repo) {
        this.activity = activity;
        this.repo = repo;
    }

    public View buildView() {
        Context ctx = activity;
        LinearLayout root = UiHelper.vBox(ctx);
        root.setBackgroundColor(UiHelper.col(ctx, R.color.bg_page));

        // Top Bar
        LinearLayout topBar = UiHelper.hBox(ctx);
        topBar.setBackgroundColor(UiHelper.col(ctx, R.color.bg_surface));
        topBar.setPadding(UiHelper.dp(ctx, 16), UiHelper.dp(ctx, 12), UiHelper.dp(ctx, 12), UiHelper.dp(ctx, 12));

        LinearLayout titleCol = UiHelper.vBox(ctx);
        TextView tvTitle = UiHelper.label(ctx, repo.settings.storeName, 18, R.color.text_primary, true);
        tvTitle.setMaxLines(1);
        tvStoreSubtitle = UiHelper.label(ctx, buildStatusSubtitle(), 11.5f, R.color.text_secondary, false);
        titleCol.addView(tvTitle);
        titleCol.addView(tvStoreSubtitle);
        topBar.addView(titleCol, UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        btnOpenTickets = UiHelper.label(ctx, "Tickets", 12, R.color.text_primary, true);
        btnOpenTickets.setPadding(UiHelper.dp(ctx, 10), UiHelper.dp(ctx, 7), UiHelper.dp(ctx, 10), UiHelper.dp(ctx, 7));
        btnOpenTickets.setBackground(UiHelper.rippleCard(ctx, UiHelper.col(ctx, R.color.bg_surface_alt), UiHelper.col(ctx, R.color.border_subtle), 99));
        btnOpenTickets.setOnClickListener(v -> showOpenTicketsDialog());
        if (repo.settings.openTicketsEnabled) {
            topBar.addView(btnOpenTickets, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 6, 0, 6, 0));
        }

        TextView btnToggleView = UiHelper.label(ctx, gridMode ? "List" : "Grid", 12, R.color.accent, true);
        btnToggleView.setPadding(UiHelper.dp(ctx, 10), UiHelper.dp(ctx, 7), UiHelper.dp(ctx, 10), UiHelper.dp(ctx, 7));
        btnToggleView.setBackground(UiHelper.rippleCard(ctx, UiHelper.col(ctx, R.color.accent_soft), Color.TRANSPARENT, 99));
        btnToggleView.setOnClickListener(v -> {
            gridMode = !gridMode;
            btnToggleView.setText(gridMode ? "List" : "Grid");
            renderCatalog();
        });
        topBar.addView(btnToggleView);

        root.addView(topBar, UiHelper.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        View div = new View(ctx);
        div.setBackgroundColor(UiHelper.col(ctx, R.color.border_subtle));
        root.addView(div, UiHelper.lp(ViewGroup.LayoutParams.MATCH_PARENT, 1));

        // Search row
        LinearLayout searchWrap = UiHelper.hBox(ctx);
        searchWrap.setBackground(UiHelper.borderedRect(ctx, UiHelper.col(ctx, R.color.bg_surface), UiHelper.col(ctx, R.color.border_subtle), 12));
        searchWrap.setPadding(UiHelper.dp(ctx, 12), 0, UiHelper.dp(ctx, 10), 0);
        ImageView icSearch = new ImageView(ctx);
        icSearch.setImageResource(R.drawable.ic_search);
        searchWrap.addView(icSearch, UiHelper.lp(UiHelper.dp(ctx, 18), UiHelper.dp(ctx, 18)));
        EditText etSearch = new EditText(ctx);
        etSearch.setHint("Search items or SKU…");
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
                renderCatalog();
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        searchWrap.addView(etSearch, UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        root.addView(searchWrap, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 12, 10, 12, 8));

        // Category strip
        HorizontalScrollView catScroll = new HorizontalScrollView(ctx);
        catScroll.setHorizontalScrollBarEnabled(false);
        catScroll.setPadding(UiHelper.dp(ctx, 12), 0, UiHelper.dp(ctx, 12), UiHelper.dp(ctx, 8));
        catScroll.setClipToPadding(false);
        catStrip = UiHelper.hBox(ctx);
        catScroll.addView(catStrip);
        root.addView(catScroll, UiHelper.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Catalog Scroll Area
        ScrollView catalogScroll = new ScrollView(ctx);
        catalogScroll.setVerticalScrollBarEnabled(false);
        catalogHost = UiHelper.vBox(ctx);
        catalogHost.setPadding(UiHelper.dp(ctx, 12), UiHelper.dp(ctx, 2), UiHelper.dp(ctx, 12), UiHelper.dp(ctx, 16));
        catalogScroll.addView(catalogHost);
        root.addView(catalogScroll, UiHelper.lp(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        // Sticky Bottom Charge Bar
        LinearLayout chargeBar = UiHelper.hBox(ctx);
        chargeBar.setBackgroundColor(UiHelper.col(ctx, R.color.bg_surface));
        chargeBar.setPadding(UiHelper.dp(ctx, 12), UiHelper.dp(ctx, 10), UiHelper.dp(ctx, 12), UiHelper.dp(ctx, 10));
        chargeBar.setElevation(UiHelper.dp(ctx, 6));

        View topDiv = new View(ctx);
        topDiv.setBackgroundColor(UiHelper.col(ctx, R.color.border_subtle));
        root.addView(topDiv, UiHelper.lp(ViewGroup.LayoutParams.MATCH_PARENT, 1));

        // Ticket summary pill button (opens Cart/Ticket sheet)
        LinearLayout ticketBtn = UiHelper.vBox(ctx);
        ticketBtn.setGravity(Gravity.CENTER);
        ticketBtn.setPadding(UiHelper.dp(ctx, 12), UiHelper.dp(ctx, 8), UiHelper.dp(ctx, 12), UiHelper.dp(ctx, 8));
        ticketBtn.setBackground(UiHelper.rippleCard(ctx, UiHelper.col(ctx, R.color.bg_surface_alt), UiHelper.col(ctx, R.color.border_subtle), 12));
        tvTicketBadge = UiHelper.label(ctx, "Ticket (0)", 13, R.color.text_primary, true);
        ticketBtn.addView(tvTicketBadge);
        ticketBtn.setOnClickListener(v -> showTicketDialog());
        chargeBar.addView(ticketBtn, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.WRAP_CONTENT, UiHelper.dp(ctx, 48), 0, 0, 10, 0));

        // Charge button
        LinearLayout chargeBtn = UiHelper.vBox(ctx);
        chargeBtn.setGravity(Gravity.CENTER);
        chargeBtn.setPadding(UiHelper.dp(ctx, 16), UiHelper.dp(ctx, 6), UiHelper.dp(ctx, 16), UiHelper.dp(ctx, 6));
        chargeBtn.setBackground(UiHelper.rippleSolid(ctx, UiHelper.col(ctx, R.color.accent), 12));
        tvChargeTitle = UiHelper.label(ctx, "CHARGE " + repo.moneyExact(0), 15, R.color.on_accent, true);
        tvChargeSub = UiHelper.label(ctx, "Tap items to start sale", 11, R.color.on_accent, false);
        tvChargeSub.setAlpha(0.88f);
        chargeBtn.addView(tvChargeTitle);
        chargeBtn.addView(tvChargeSub);
        chargeBtn.setOnClickListener(v -> {
            if (cart.isEmpty()) {
                UiHelper.toast(ctx, "Add at least one item to charge");
            } else {
                showPaymentDialog();
            }
        });
        chargeBar.addView(chargeBtn, UiHelper.lp(0, UiHelper.dp(ctx, 48), 1));
        root.addView(chargeBar, UiHelper.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        renderCategories();
        renderCatalog();
        updateCartBar();
        return root;
    }

    private String buildStatusSubtitle() {
        String shiftStr = (repo.currentShift != null && repo.currentShift.isOpen) ? "Shift open" : "Shift closed";
        if (!ticketName.isEmpty()) {
            return shiftStr + " · Order: " + ticketName;
        }
        if (selectedCustomerId != null) {
            Models.Customer c = repo.findCustomer(selectedCustomerId);
            if (c != null) return shiftStr + " · " + c.name;
        }
        return shiftStr + " · Offline-ready";
    }

    private void renderCategories() {
        Context ctx = activity;
        catStrip.removeAllViews();
        addCatChip("ALL", "All (" + repo.items.size() + ")");
        for (Models.Category c : repo.categories) {
            int count = 0;
            for (Models.Item i : repo.items) if (c.id.equals(i.categoryId)) count++;
            addCatChip(c.id, c.name + " (" + count + ")");
        }
    }

    private void addCatChip(String id, String label) {
        Context ctx = activity;
        boolean selected = id.equals(selectedCategoryId);
        TextView chip = UiHelper.label(ctx, label, 12.5f,
                selected ? R.color.on_accent : R.color.text_secondary, true);
        chip.setPadding(UiHelper.dp(ctx, 13), UiHelper.dp(ctx, 7), UiHelper.dp(ctx, 13), UiHelper.dp(ctx, 7));
        chip.setBackground(selected
                ? UiHelper.rippleSolid(ctx, UiHelper.col(ctx, R.color.accent), 99)
                : UiHelper.rippleCard(ctx, UiHelper.col(ctx, R.color.bg_surface), UiHelper.col(ctx, R.color.border_subtle), 99));
        chip.setOnClickListener(v -> {
            selectedCategoryId = id;
            renderCategories();
            renderCatalog();
        });
        catStrip.addView(chip, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 8, 0));
    }

    private int qtyInCart(String itemId) {
        for (Models.CartLine l : cart) {
            if (l.itemId.equals(itemId)) return l.quantity;
        }
        return 0;
    }

    private void renderCatalog() {
        Context ctx = activity;
        catalogHost.removeAllViews();

        List<Models.Item> filtered = new ArrayList<>();
        for (Models.Item item : repo.items) {
            if (!"ALL".equals(selectedCategoryId) && !selectedCategoryId.equals(item.categoryId)) continue;
            if (!searchQuery.isEmpty()) {
                boolean matchName = item.name.toLowerCase(Locale.getDefault()).contains(searchQuery);
                boolean matchSku = item.sku.toLowerCase(Locale.getDefault()).contains(searchQuery);
                if (!matchName && !matchSku) continue;
            }
            filtered.add(item);
        }

        if (filtered.isEmpty()) {
            TextView empty = UiHelper.label(ctx, "No items match your filter.", 14, R.color.text_secondary, false);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, UiHelper.dp(ctx, 48), 0, 0);
            catalogHost.addView(empty, UiHelper.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            return;
        }

        if (gridMode) {
            int cols = 2;
            int rows = (filtered.size() + cols - 1) / cols;
            for (int r = 0; r < rows; r++) {
                LinearLayout row = UiHelper.hBox(ctx);
                row.setGravity(Gravity.TOP);
                for (int c = 0; c < cols; c++) {
                    int idx = r * cols + c;
                    if (idx < filtered.size()) {
                        View tile = buildGridTile(filtered.get(idx));
                        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
                        if (c == 0) p.rightMargin = UiHelper.dp(ctx, 5);
                        else p.leftMargin = UiHelper.dp(ctx, 5);
                        row.addView(tile, p);
                    } else {
                        View emptySlot = new View(ctx);
                        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, 1, 1);
                        p.leftMargin = UiHelper.dp(ctx, 5);
                        row.addView(emptySlot, p);
                    }
                }
                catalogHost.addView(row, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 10));
            }
        } else {
            for (Models.Item item : filtered) {
                catalogHost.addView(buildListRow(item), UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 8));
            }
        }
    }

    private View buildGridTile(Models.Item item) {
        Context ctx = activity;
        int qty = qtyInCart(item.id);
        int swatch = UiHelper.parseColor(item.colorHex, UiHelper.col(ctx, R.color.accent));

        FrameLayout frame = new FrameLayout(ctx);
        LinearLayout card = UiHelper.vBox(ctx);
        card.setBackground(UiHelper.rippleCard(ctx, UiHelper.col(ctx, R.color.bg_surface),
                qty > 0 ? swatch : UiHelper.col(ctx, R.color.border_subtle), 14));
        card.setPadding(UiHelper.dp(ctx, 12), UiHelper.dp(ctx, 12), UiHelper.dp(ctx, 12), UiHelper.dp(ctx, 12));

        // Color top stripe / pill
        View stripe = new View(ctx);
        stripe.setBackground(UiHelper.roundRect(swatch, 6, ctx));
        card.addView(stripe, UiHelper.lpMargins(ctx, UiHelper.dp(ctx, 32), UiHelper.dp(ctx, 5), 0, 0, 0, 10));

        TextView tvName = UiHelper.label(ctx, item.name, 14.5f, R.color.text_primary, true);
        tvName.setMaxLines(2);
        tvName.setMinLines(2);
        card.addView(tvName);

        LinearLayout bottomRow = UiHelper.hBox(ctx);
        TextView tvPrice = UiHelper.labelColor(ctx, repo.money(item.price), 15, UiHelper.col(ctx, R.color.accent), true);
        bottomRow.addView(tvPrice, UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        if (item.trackStock) {
            int stockColor = item.isLowStock() ? UiHelper.col(ctx, R.color.danger) : UiHelper.col(ctx, R.color.text_muted);
            TextView tvStock = UiHelper.labelColor(ctx, item.stock + " left", 10.5f, stockColor, item.isLowStock());
            bottomRow.addView(tvStock);
        }
        card.addView(bottomRow, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 10, 0, 0));

        card.setOnClickListener(v -> addToCart(item));
        card.setOnLongClickListener(v -> {
            removeOneFromCart(item.id);
            return true;
        });

        frame.addView(card, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        if (qty > 0) {
            TextView badge = UiHelper.labelColor(ctx, "x" + qty, 11.5f, Color.WHITE, true);
            badge.setBackground(UiHelper.roundRect(swatch, 99, ctx));
            badge.setPadding(UiHelper.dp(ctx, 8), UiHelper.dp(ctx, 3), UiHelper.dp(ctx, 8), UiHelper.dp(ctx, 3));
            FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            bp.gravity = Gravity.TOP | Gravity.END;
            bp.setMargins(0, UiHelper.dp(ctx, 8), UiHelper.dp(ctx, 8), 0);
            frame.addView(badge, bp);
        }
        return frame;
    }

    private View buildListRow(Models.Item item) {
        Context ctx = activity;
        int qty = qtyInCart(item.id);
        int swatch = UiHelper.parseColor(item.colorHex, UiHelper.col(ctx, R.color.accent));

        LinearLayout row = UiHelper.hBox(ctx);
        row.setBackground(UiHelper.rippleCard(ctx, UiHelper.col(ctx, R.color.bg_surface),
                qty > 0 ? swatch : UiHelper.col(ctx, R.color.border_subtle), 12));
        row.setPadding(UiHelper.dp(ctx, 12), UiHelper.dp(ctx, 11), UiHelper.dp(ctx, 12), UiHelper.dp(ctx, 11));

        View dot = new View(ctx);
        dot.setBackground(UiHelper.roundRect(swatch, 8, ctx));
        row.addView(dot, UiHelper.lpMargins(ctx, UiHelper.dp(ctx, 10), UiHelper.dp(ctx, 36), 0, 0, 12, 0));

        LinearLayout info = UiHelper.vBox(ctx);
        info.addView(UiHelper.label(ctx, item.name, 14.5f, R.color.text_primary, true));
        String meta = item.sku.isEmpty() ? "" : item.sku;
        if (item.trackStock) {
            meta = (meta.isEmpty() ? "" : meta + " · ") + item.stock + " in stock";
        }
        if (!meta.isEmpty()) {
            info.addView(UiHelper.label(ctx, meta, 11.5f, item.isLowStock() ? R.color.danger : R.color.text_secondary, false));
        }
        row.addView(info, UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        if (qty > 0) {
            TextView qBadge = UiHelper.badge(ctx, "x" + qty, Color.WHITE, swatch);
            row.addView(qBadge, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 8, 0));
        }

        row.addView(UiHelper.labelColor(ctx, repo.money(item.price), 14.5f, UiHelper.col(ctx, R.color.accent), true));
        row.setOnClickListener(v -> addToCart(item));
        return row;
    }

    private void addToCart(Models.Item item) {
        for (Models.CartLine l : cart) {
            if (l.itemId.equals(item.id)) {
                l.quantity++;
                updateCartBar();
                renderCatalog();
                return;
            }
        }
        cart.add(new Models.CartLine(item.id, item.name, item.categoryId, item.price, item.cost, 1, ""));
        updateCartBar();
        renderCatalog();
    }

    private void removeOneFromCart(String itemId) {
        for (int i = 0; i < cart.size(); i++) {
            if (cart.get(i).itemId.equals(itemId)) {
                cart.get(i).quantity--;
                if (cart.get(i).quantity <= 0) cart.remove(i);
                updateCartBar();
                renderCatalog();
                return;
            }
        }
    }

    private int cartItemCount() {
        int c = 0;
        for (Models.CartLine l : cart) c += l.quantity;
        return c;
    }

    private double cartSubtotal() {
        double s = 0;
        for (Models.CartLine l : cart) s += l.lineTotal();
        return s;
    }

    private double cartDiscount() {
        return PosEngine.computeDiscount(cartSubtotal(), discountIsPercent, discountValue);
    }

    private double cartTaxableAfterDiscount() {
        return Math.max(0, cartSubtotal() - cartDiscount());
    }

    private double cartTax() {
        return PosEngine.computeTax(cartTaxableAfterDiscount(), Math.max(0, repo.settings.taxRatePercent), repo.settings.taxInclusive);
    }

    private double cartGrandTotal() {
        return PosEngine.computeGrandTotal(cartSubtotal(), cartDiscount(), Math.max(0, repo.settings.taxRatePercent), repo.settings.taxInclusive);
    }

    private String taxLabel() {
        String name = repo.settings.taxName.isEmpty() ? "Tax" : repo.settings.taxName;
        double r = repo.settings.taxRatePercent;
        String rStr = (Math.abs(r - Math.rint(r)) < 0.001) ? String.valueOf((int) Math.rint(r)) : String.valueOf(r);
        return name + " " + rStr + "%";
    }

    private void updateCartBar() {
        int count = cartItemCount();
        double total = cartGrandTotal();
        tvTicketBadge.setText("Ticket (" + count + ")");
        tvChargeTitle.setText("CHARGE " + repo.moneyExact(total));
        if (count == 0) {
            tvChargeSub.setText("Tap items to start sale");
        } else {
            String sub = count + (count == 1 ? " item" : " items");
            if (cartDiscount() > 0.005) sub += " · Disc applied";
            else if (repo.settings.taxRatePercent > 0) sub += " · incl. " + taxLabel();
            tvChargeSub.setText(sub);
        }
        if (btnOpenTickets != null) {
            int tCount = repo.openTickets.size();
            btnOpenTickets.setText(tCount > 0 ? "Tickets (" + tCount + ")" : "Tickets");
            btnOpenTickets.setVisibility(repo.settings.openTicketsEnabled ? View.VISIBLE : View.GONE);
        }
        if (tvStoreSubtitle != null) {
            tvStoreSubtitle.setText(buildStatusSubtitle());
        }
    }

    private void clearCart() {
        cart.clear();
        editingTicketId = null;
        ticketName = "";
        ticketComment = "";
        selectedCustomerId = null;
        discountLabel = "";
        discountValue = 0;
        discountIsPercent = true;
        updateCartBar();
        renderCatalog();
    }

    // ============ TICKET / CART DIALOG ============
    private void showTicketDialog() {
        Context ctx = activity;
        LinearLayout shell = UiHelper.dialogShell(ctx, ticketName.isEmpty() ? "Current Ticket" : "Ticket: " + ticketName);
        final Dialog dialog = UiHelper.makeDialog(ctx, wrapScroll(ctx, shell));

        if (cart.isEmpty()) {
            shell.addView(UiHelper.label(ctx, "Your ticket is empty. Tap items on the register to add them.", 14, R.color.text_secondary, false));
            shell.addView(UiHelper.spacer(ctx, 14));
            TextView ok = UiHelper.pillButton(ctx, "Close", true);
            ok.setOnClickListener(v -> dialog.dismiss());
            shell.addView(ok, UiHelper.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            dialog.show();
            return;
        }

        // Line items
        for (int i = 0; i < cart.size(); i++) {
            final Models.CartLine line = cart.get(i);
            LinearLayout row = UiHelper.hBox(ctx);
            row.setBackground(UiHelper.borderedRect(ctx, UiHelper.col(ctx, R.color.bg_surface_alt), UiHelper.col(ctx, R.color.border_subtle), 12));
            row.setPadding(UiHelper.dp(ctx, 10), UiHelper.dp(ctx, 8), UiHelper.dp(ctx, 10), UiHelper.dp(ctx, 8));

            LinearLayout info = UiHelper.vBox(ctx);
            info.addView(UiHelper.label(ctx, line.name, 14, R.color.text_primary, true));
            info.addView(UiHelper.label(ctx, repo.moneyExact(line.unitPrice) + " each", 11.5f, R.color.text_secondary, false));
            row.addView(info, UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

            TextView minus = smallSquareBtn(ctx, "−");
            minus.setOnClickListener(v -> {
                line.quantity--;
                if (line.quantity <= 0) cart.remove(line);
                updateCartBar();
                renderCatalog();
                dialog.dismiss();
                showTicketDialog();
            });
            row.addView(minus);

            TextView qtyTv = UiHelper.label(ctx, String.valueOf(line.quantity), 14, R.color.text_primary, true);
            qtyTv.setGravity(Gravity.CENTER);
            row.addView(qtyTv, UiHelper.lp(UiHelper.dp(ctx, 28), ViewGroup.LayoutParams.WRAP_CONTENT));

            TextView plus = smallSquareBtn(ctx, "+");
            plus.setOnClickListener(v -> {
                line.quantity++;
                updateCartBar();
                renderCatalog();
                dialog.dismiss();
                showTicketDialog();
            });
            row.addView(plus);

            TextView lineSum = UiHelper.labelColor(ctx, repo.money(line.lineTotal()), 13.5f, UiHelper.col(ctx, R.color.text_primary), true);
            lineSum.setGravity(Gravity.END);
            lineSum.setMinWidth(UiHelper.dp(ctx, 64));
            row.addView(lineSum);

            shell.addView(row, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 8));
        }

        // Quick action pills: Discount & Customer
        LinearLayout quickRow = UiHelper.hBox(ctx);
        String discText = discountValue > 0 ? ("Disc: " + discountLabel) : "+ Discount";
        TextView btnDisc = UiHelper.pillButton(ctx, discText, false);
        btnDisc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        btnDisc.setOnClickListener(v -> {
            dialog.dismiss();
            showDiscountPickerDialog(() -> showTicketDialog());
        });
        quickRow.addView(btnDisc, UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        quickRow.addView(UiHelper.hSpacer(ctx, 8));

        Models.Customer attached = selectedCustomerId != null ? repo.findCustomer(selectedCustomerId) : null;
        String custText = attached != null ? attached.name : "+ Customer";
        TextView btnCust = UiHelper.pillButton(ctx, custText, false);
        btnCust.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        btnCust.setOnClickListener(v -> {
            dialog.dismiss();
            showCustomerPickerDialog(() -> showTicketDialog());
        });
        quickRow.addView(btnCust, UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        shell.addView(quickRow, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 4, 0, 12));

        // Totals breakdown
        addSummaryRow(shell, "Subtotal", repo.moneyExact(cartSubtotal()), R.color.text_secondary, false);
        if (cartDiscount() > 0.005) {
            addSummaryRow(shell, "Discount (" + discountLabel + ")", "-" + repo.moneyExact(cartDiscount()), R.color.danger, false);
        }
        if (repo.settings.taxRatePercent > 0) {
            String tLabel = taxLabel() + (repo.settings.taxInclusive ? " (incl.)" : "");
            addSummaryRow(shell, tLabel, repo.moneyExact(cartTax()), R.color.text_secondary, false);
        }
        addSummaryRow(shell, "Total", repo.moneyExact(cartGrandTotal()), R.color.text_primary, true);

        shell.addView(UiHelper.spacer(ctx, 14));

        // Secondary buttons: Clear / Save Open Ticket
        LinearLayout utilRow = UiHelper.hBox(ctx);
        TextView btnClear = UiHelper.pillButton(ctx, "Clear", false);
        btnClear.setTextColor(UiHelper.col(ctx, R.color.danger));
        btnClear.setOnClickListener(v -> {
            clearCart();
            dialog.dismiss();
        });
        utilRow.addView(btnClear, UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        if (repo.settings.openTicketsEnabled) {
            utilRow.addView(UiHelper.hSpacer(ctx, 8));
            TextView btnSaveTk = UiHelper.pillButton(ctx, editingTicketId != null ? "Update Ticket" : "Save Ticket", false);
            btnSaveTk.setOnClickListener(v -> {
                dialog.dismiss();
                showSaveOpenTicketDialog();
            });
            utilRow.addView(btnSaveTk, UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.3f));
        }
        shell.addView(utilRow, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 8));

        TextView btnCharge = UiHelper.pillButton(ctx, "Charge " + repo.moneyExact(cartGrandTotal()), true);
        btnCharge.setOnClickListener(v -> {
            dialog.dismiss();
            showPaymentDialog();
        });
        shell.addView(btnCharge, UiHelper.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        dialog.show();
    }

    private void showDiscountPickerDialog(Runnable onDone) {
        Context ctx = activity;
        LinearLayout shell = UiHelper.dialogShell(ctx, "Apply Discount");
        final Dialog dialog = UiHelper.makeDialog(ctx, wrapScroll(ctx, shell));

        if (discountValue > 0) {
            TextView removeBtn = UiHelper.pillButton(ctx, "Remove current discount", false);
            removeBtn.setTextColor(UiHelper.col(ctx, R.color.danger));
            removeBtn.setOnClickListener(v -> {
                discountLabel = "";
                discountValue = 0;
                updateCartBar();
                dialog.dismiss();
                if (onDone != null) onDone.run();
            });
            shell.addView(removeBtn, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 10));
        }

        for (Models.Discount d : repo.discounts) {
            String desc = d.isPercent ? (d.value + "% off") : (repo.money(d.value) + " off");
            TextView btn = UiHelper.pillButton(ctx, d.name + "  ·  " + desc, false);
            btn.setOnClickListener(v -> {
                discountLabel = d.name;
                discountIsPercent = d.isPercent;
                discountValue = d.value;
                updateCartBar();
                dialog.dismiss();
                if (onDone != null) onDone.run();
            });
            shell.addView(btn, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 8));
        }

        shell.addView(UiHelper.spacer(ctx, 6));
        Models.Customer attachedCust = selectedCustomerId != null ? repo.findCustomer(selectedCustomerId) : null;
        if (attachedCust != null && attachedCust.points > 0) {
            int maxRedeem = Math.min(attachedCust.points, (int) Math.floor(cartSubtotal()));
            if (maxRedeem > 0) {
                TextView redeemBtn = UiHelper.pillButton(ctx,
                        "Redeem " + maxRedeem + " pts (−" + repo.money(maxRedeem) + ")", false);
                redeemBtn.setTextColor(UiHelper.col(ctx, R.color.amber));
                redeemBtn.setOnClickListener(v -> {
                    discountLabel = "Points (" + maxRedeem + " pts)";
                    discountIsPercent = false;
                    discountValue = maxRedeem;
                    updateCartBar();
                    dialog.dismiss();
                    if (onDone != null) onDone.run();
                });
                shell.addView(redeemBtn, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 10));
            }
        }

        shell.addView(UiHelper.label(ctx, "Custom % discount", 12, R.color.text_secondary, true));
        LinearLayout customRow = UiHelper.hBox(ctx);
        EditText etCustom = UiHelper.input(ctx, "e.g. 15", "", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        customRow.addView(etCustom, UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        customRow.addView(UiHelper.hSpacer(ctx, 8));
        TextView applyPct = UiHelper.pillButton(ctx, "Apply %", true);
        applyPct.setOnClickListener(v -> {
            double pct = UiHelper.parseDouble(etCustom.getText().toString(), 0);
            if (pct <= 0 || pct > 100) {
                UiHelper.toast(ctx, "Enter 1–100%");
                return;
            }
            discountLabel = pct + "%";
            discountIsPercent = true;
            discountValue = pct;
            updateCartBar();
            dialog.dismiss();
            if (onDone != null) onDone.run();
        });
        customRow.addView(applyPct);
        shell.addView(customRow, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 6, 0, 12));

        TextView cancel = UiHelper.pillButton(ctx, "Cancel", false);
        cancel.setOnClickListener(v -> {
            dialog.dismiss();
            if (onDone != null) onDone.run();
        });
        shell.addView(cancel, UiHelper.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        dialog.show();
    }

    private void showCustomerPickerDialog(Runnable onDone) {
        Context ctx = activity;
        LinearLayout shell = UiHelper.dialogShell(ctx, "Attach Customer");
        final Dialog dialog = UiHelper.makeDialog(ctx, wrapScroll(ctx, shell));

        if (selectedCustomerId != null) {
            TextView detach = UiHelper.pillButton(ctx, "Detach current customer", false);
            detach.setTextColor(UiHelper.col(ctx, R.color.danger));
            detach.setOnClickListener(v -> {
                selectedCustomerId = null;
                updateCartBar();
                dialog.dismiss();
                if (onDone != null) onDone.run();
            });
            shell.addView(detach, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 10));
        }

        if (repo.customers.isEmpty()) {
            shell.addView(UiHelper.label(ctx, "No customers yet. Add one in the More tab.", 13.5f, R.color.text_secondary, false));
        } else {
            for (Models.Customer c : repo.customers) {
                LinearLayout row = UiHelper.vBox(ctx);
                row.setBackground(UiHelper.rippleCard(ctx, UiHelper.col(ctx, R.color.bg_surface_alt), UiHelper.col(ctx, R.color.border_subtle), 12));
                row.setPadding(UiHelper.dp(ctx, 12), UiHelper.dp(ctx, 10), UiHelper.dp(ctx, 12), UiHelper.dp(ctx, 10));
                row.addView(UiHelper.label(ctx, c.name, 14, R.color.text_primary, true));
                row.addView(UiHelper.label(ctx, c.points + " pts · " + c.visits + " visits · " + repo.money(c.totalSpent), 11.5f, R.color.text_secondary, false));
                row.setOnClickListener(v -> {
                    selectedCustomerId = c.id;
                    updateCartBar();
                    dialog.dismiss();
                    if (onDone != null) onDone.run();
                });
                shell.addView(row, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 8));
            }
        }

        shell.addView(UiHelper.spacer(ctx, 8));
        TextView close = UiHelper.pillButton(ctx, "Cancel", false);
        close.setOnClickListener(v -> {
            dialog.dismiss();
            if (onDone != null) onDone.run();
        });
        shell.addView(close, UiHelper.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        dialog.show();
    }

    // ============ OPEN TICKETS ============
    private void showSaveOpenTicketDialog() {
        Context ctx = activity;
        LinearLayout shell = UiHelper.dialogShell(ctx, "Save Open Ticket");
        final Dialog dialog = UiHelper.makeDialog(ctx, shell);

        String defaultName = ticketName.isEmpty()
                ? ("Order " + new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date()))
                : ticketName;
        EditText etName = UiHelper.input(ctx, "Table or ticket name", defaultName, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        EditText etComment = UiHelper.input(ctx, "Optional comment (e.g. No ice)", ticketComment, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        shell.addView(etName, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 10));
        shell.addView(etComment, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 14));

        LinearLayout btns = UiHelper.hBox(ctx);
        TextView cancel = UiHelper.pillButton(ctx, "Cancel", false);
        cancel.setOnClickListener(v -> dialog.dismiss());
        btns.addView(cancel, UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        btns.addView(UiHelper.hSpacer(ctx, 8));

        TextView save = UiHelper.pillButton(ctx, "Save", true);
        save.setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            if (name.isEmpty()) name = defaultName;
            Models.OpenTicket tk = null;
            if (editingTicketId != null) {
                for (Models.OpenTicket existing : repo.openTickets) {
                    if (existing.id.equals(editingTicketId)) {
                        tk = existing;
                        break;
                    }
                }
            }
            if (tk == null) {
                tk = new Models.OpenTicket();
                tk.id = Models.newId();
                repo.openTickets.add(0, tk);
            }
            tk.name = name;
            tk.comment = etComment.getText().toString().trim();
            tk.customerId = selectedCustomerId != null ? selectedCustomerId : "";
            tk.discountName = discountLabel;
            tk.discountIsPercent = discountIsPercent;
            tk.discountValue = discountValue;
            tk.updatedAt = System.currentTimeMillis();
            tk.lines.clear();
            for (Models.CartLine l : cart) tk.lines.add(l.copy());
            repo.save();
            UiHelper.toast(ctx, "Saved ticket: " + name);
            clearCart();
            dialog.dismiss();
        });
        btns.addView(save, UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        shell.addView(btns);
        dialog.show();
    }

    private void showOpenTicketsDialog() {
        Context ctx = activity;
        LinearLayout shell = UiHelper.dialogShell(ctx, "Open Tickets (" + repo.openTickets.size() + ")");
        final Dialog dialog = UiHelper.makeDialog(ctx, wrapScroll(ctx, shell));

        if (repo.openTickets.isEmpty()) {
            shell.addView(UiHelper.label(ctx, "No saved open tickets right now.", 14, R.color.text_secondary, false));
        } else {
            SimpleDateFormat tf = new SimpleDateFormat("hh:mm a", Locale.getDefault());
            for (Models.OpenTicket tk : new ArrayList<>(repo.openTickets)) {
                LinearLayout wrap = UiHelper.vBox(ctx);
                wrap.setBackground(UiHelper.borderedRect(ctx, UiHelper.col(ctx, R.color.bg_surface_alt), UiHelper.col(ctx, R.color.border_subtle), 12));
                wrap.setPadding(UiHelper.dp(ctx, 12), UiHelper.dp(ctx, 10), UiHelper.dp(ctx, 10), UiHelper.dp(ctx, 8));

                LinearLayout row = UiHelper.hBox(ctx);
                LinearLayout info = UiHelper.vBox(ctx);
                info.addView(UiHelper.label(ctx, tk.name, 14.5f, R.color.text_primary, true));
                String sub = tk.itemCount() + " items · " + tf.format(new Date(tk.updatedAt));
                if (!tk.comment.isEmpty()) sub += " · " + tk.comment;
                info.addView(UiHelper.label(ctx, sub, 11.5f, R.color.text_secondary, false));
                row.addView(info, UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

                TextView sum = UiHelper.labelColor(ctx, repo.money(tk.subtotal()), 14, UiHelper.col(ctx, R.color.accent), true);
                row.addView(sum, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 6, 0));

                TextView del = UiHelper.label(ctx, "✕", 14, R.color.danger, true);
                del.setPadding(UiHelper.dp(ctx, 8), UiHelper.dp(ctx, 4), UiHelper.dp(ctx, 6), UiHelper.dp(ctx, 4));
                del.setOnClickListener(v -> {
                    repo.openTickets.remove(tk);
                    if (tk.id.equals(editingTicketId)) editingTicketId = null;
                    repo.save();
                    updateCartBar();
                    dialog.dismiss();
                    showOpenTicketsDialog();
                });
                row.addView(del);
                wrap.addView(row);

                // Action pills: Load / Split / Merge
                LinearLayout tkActions = UiHelper.hBox(ctx);
                TextView btnLoad = UiHelper.label(ctx, "Load", 11.5f, R.color.accent, true);
                btnLoad.setPadding(UiHelper.dp(ctx, 10), UiHelper.dp(ctx, 5), UiHelper.dp(ctx, 10), UiHelper.dp(ctx, 5));
                btnLoad.setBackground(UiHelper.roundRect(UiHelper.col(ctx, R.color.accent_soft), 8, ctx));
                btnLoad.setOnClickListener(v -> {
                    cart.clear();
                    for (Models.CartLine l : tk.lines) cart.add(l.copy());
                    editingTicketId = tk.id;
                    ticketName = tk.name;
                    ticketComment = tk.comment;
                    selectedCustomerId = (tk.customerId == null || tk.customerId.isEmpty()) ? null : tk.customerId;
                    discountLabel = tk.discountName != null ? tk.discountName : "";
                    discountIsPercent = tk.discountIsPercent;
                    discountValue = tk.discountValue;
                    updateCartBar();
                    renderCatalog();
                    dialog.dismiss();
                    UiHelper.toast(ctx, "Loaded " + tk.name);
                });
                tkActions.addView(btnLoad);

                if (tk.itemCount() >= 2) {
                    TextView btnSplit = UiHelper.label(ctx, "Split", 11.5f, R.color.text_secondary, true);
                    btnSplit.setPadding(UiHelper.dp(ctx, 10), UiHelper.dp(ctx, 5), UiHelper.dp(ctx, 10), UiHelper.dp(ctx, 5));
                    btnSplit.setBackground(UiHelper.borderedRect(ctx, UiHelper.col(ctx, R.color.bg_surface), UiHelper.col(ctx, R.color.border_subtle), 8));
                    btnSplit.setOnClickListener(v -> {
                        splitOpenTicket(tk);
                        dialog.dismiss();
                        showOpenTicketsDialog();
                    });
                    tkActions.addView(btnSplit, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 6, 0, 0, 0));
                }

                wrap.addView(tkActions, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 8, 0, 0));
                shell.addView(wrap, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 8));
            }

            if (repo.openTickets.size() >= 2) {
                TextView mergeAll = UiHelper.pillButton(ctx, "Merge All Tickets into First", false);
                mergeAll.setOnClickListener(v -> {
                    Models.OpenTicket target = repo.openTickets.get(0);
                    for (int i = repo.openTickets.size() - 1; i >= 1; i--) {
                        Models.OpenTicket src = repo.openTickets.remove(i);
                        for (Models.CartLine sl : src.lines) {
                            boolean merged = false;
                            for (Models.CartLine tl : target.lines) {
                                if (tl.itemId.equals(sl.itemId)) {
                                    tl.quantity += sl.quantity;
                                    merged = true;
                                    break;
                                }
                            }
                            if (!merged) target.lines.add(sl.copy());
                        }
                    }
                    target.updatedAt = System.currentTimeMillis();
                    repo.save();
                    updateCartBar();
                    UiHelper.toast(ctx, "Merged all into " + target.name);
                    dialog.dismiss();
                    showOpenTicketsDialog();
                });
                shell.addView(mergeAll, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 4, 0, 4));
            }
        }

        shell.addView(UiHelper.spacer(ctx, 8));
        TextView close = UiHelper.pillButton(ctx, "Close", true);
        close.setOnClickListener(v -> dialog.dismiss());
        shell.addView(close, UiHelper.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        dialog.show();
    }

    private void splitOpenTicket(Models.OpenTicket tk) {
        Models.OpenTicket second = new Models.OpenTicket();
        second.id = Models.newId();
        second.name = tk.name + " (B)";
        second.comment = "Split from " + tk.name;
        second.updatedAt = System.currentTimeMillis();

        int halfCount = Math.max(1, tk.itemCount() / 2);
        int moved = 0;
        for (int i = tk.lines.size() - 1; i >= 0 && moved < halfCount; i--) {
            Models.CartLine line = tk.lines.get(i);
            int take = Math.min(line.quantity, halfCount - moved);
            second.lines.add(new Models.CartLine(line.itemId, line.name, line.categoryId, line.unitPrice, line.unitCost, take, line.note));
            line.quantity -= take;
            moved += take;
            if (line.quantity <= 0) tk.lines.remove(i);
        }
        if (!second.lines.isEmpty() && !tk.lines.isEmpty()) {
            tk.updatedAt = System.currentTimeMillis();
            repo.openTickets.add(1, second);
            repo.save();
            UiHelper.toast(activity, "Split into " + tk.name + " & " + second.name);
        }
    }

    // ============ CHECKOUT / PAYMENT DIALOG ============
    private void showPaymentDialog() {
        Context ctx = activity;
        final double grandTotal = cartGrandTotal();
        LinearLayout shell = UiHelper.dialogShell(ctx, "Payment");
        final Dialog dialog = UiHelper.makeDialog(ctx, wrapScroll(ctx, shell));

        // Big Total Header
        LinearLayout totalBox = UiHelper.vBox(ctx);
        totalBox.setGravity(Gravity.CENTER);
        totalBox.setPadding(UiHelper.dp(ctx, 16), UiHelper.dp(ctx, 14), UiHelper.dp(ctx, 16), UiHelper.dp(ctx, 14));
        totalBox.setBackground(UiHelper.roundRect(UiHelper.col(ctx, R.color.accent_soft), 14, ctx));
        totalBox.addView(UiHelper.label(ctx, "Total amount due", 12, R.color.text_secondary, false));
        totalBox.addView(UiHelper.labelColor(ctx, repo.moneyExact(grandTotal), 28, UiHelper.col(ctx, R.color.accent), true));
        shell.addView(totalBox, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 14));

        final String[] method = { "Cash" };
        final String[] methods = { "Cash", "Card", "UPI", "Split" };
        final TextView[] methodBtns = new TextView[methods.length];

        LinearLayout methodRow = UiHelper.hBox(ctx);
        final LinearLayout cashSection = UiHelper.vBox(ctx);
        final LinearLayout splitSection = UiHelper.vBox(ctx);

        final Runnable refreshMethodUI = () -> {
            for (int i = 0; i < methods.length; i++) {
                boolean active = methods[i].equals(method[0]);
                methodBtns[i].setTextColor(active ? UiHelper.col(ctx, R.color.on_accent) : UiHelper.col(ctx, R.color.text_secondary));
                methodBtns[i].setBackground(active
                        ? UiHelper.roundRect(UiHelper.col(ctx, R.color.accent), 10, ctx)
                        : UiHelper.borderedRect(ctx, UiHelper.col(ctx, R.color.bg_surface_alt), UiHelper.col(ctx, R.color.border_subtle), 10));
            }
            cashSection.setVisibility("Cash".equals(method[0]) ? View.VISIBLE : View.GONE);
            splitSection.setVisibility("Split".equals(method[0]) ? View.VISIBLE : View.GONE);
        };

        for (int i = 0; i < methods.length; i++) {
            final String m = methods[i];
            TextView b = UiHelper.label(ctx, m, 13, R.color.text_secondary, true);
            b.setGravity(Gravity.CENTER);
            b.setPadding(UiHelper.dp(ctx, 8), UiHelper.dp(ctx, 10), UiHelper.dp(ctx, 8), UiHelper.dp(ctx, 10));
            b.setOnClickListener(v -> {
                method[0] = m;
                refreshMethodUI.run();
            });
            methodBtns[i] = b;
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
            if (i > 0) p.leftMargin = UiHelper.dp(ctx, 6);
            methodRow.addView(b, p);
        }
        shell.addView(methodRow, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 14));

        // Cash section
        cashSection.addView(UiHelper.label(ctx, "Cash received", 12, R.color.text_secondary, true));
        EditText etCash = UiHelper.input(ctx, String.format(Locale.US, "%.2f", grandTotal),
                String.format(Locale.US, "%.2f", grandTotal),
                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        cashSection.addView(etCash, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 6, 0, 8));

        TextView tvChange = UiHelper.label(ctx, "Change due: " + repo.moneyExact(0), 13.5f, R.color.green, true);
        etCash.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                double got = UiHelper.parseDouble(s.toString(), 0);
                double diff = got - grandTotal;
                if (diff < -0.005) {
                    tvChange.setText("Remaining: " + repo.moneyExact(-diff));
                    tvChange.setTextColor(UiHelper.col(ctx, R.color.danger));
                } else {
                    tvChange.setText("Change due: " + repo.moneyExact(Math.max(0, diff)));
                    tvChange.setTextColor(UiHelper.col(ctx, R.color.green));
                }
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        LinearLayout quickCashRow = UiHelper.hBox(ctx);
        double[] suggestions = buildCashSuggestions(grandTotal);
        for (int i = 0; i < suggestions.length; i++) {
            final double amt = suggestions[i];
            TextView q = UiHelper.label(ctx, repo.money(amt), 12, R.color.text_primary, true);
            q.setGravity(Gravity.CENTER);
            q.setPadding(UiHelper.dp(ctx, 6), UiHelper.dp(ctx, 8), UiHelper.dp(ctx, 6), UiHelper.dp(ctx, 8));
            q.setBackground(UiHelper.rippleCard(ctx, UiHelper.col(ctx, R.color.bg_surface_alt), UiHelper.col(ctx, R.color.border_subtle), 10));
            q.setOnClickListener(v -> etCash.setText(String.format(Locale.US, "%.2f", amt)));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
            if (i > 0) p.leftMargin = UiHelper.dp(ctx, 6);
            quickCashRow.addView(q, p);
        }
        cashSection.addView(quickCashRow, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 8));
        cashSection.addView(tvChange, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 2, 0, 12));
        shell.addView(cashSection);

        // Split section
        double half = Math.round((grandTotal / 2.0) * 100.0) / 100.0;
        splitSection.addView(UiHelper.label(ctx, "Split Cash + Card + UPI", 12, R.color.text_secondary, true));
        EditText etSplitCash = UiHelper.input(ctx, "Cash amount", String.format(Locale.US, "%.2f", half), InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        EditText etSplitCard = UiHelper.input(ctx, "Card amount", String.format(Locale.US, "%.2f", grandTotal - half), InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        EditText etSplitUpi = UiHelper.input(ctx, "UPI amount", "0", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        splitSection.addView(etSplitCash, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 6, 0, 8));
        splitSection.addView(etSplitCard, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 8));
        splitSection.addView(etSplitUpi, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 12));
        shell.addView(splitSection);

        // Optional email receipt
        Models.Customer cust = selectedCustomerId != null ? repo.findCustomer(selectedCustomerId) : null;
        EditText etEmail = UiHelper.input(ctx, "Customer email for receipt (optional)",
                cust != null ? cust.email : "", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        shell.addView(etEmail, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 16));

        refreshMethodUI.run();

        LinearLayout actionRow = UiHelper.hBox(ctx);
        TextView btnCancel = UiHelper.pillButton(ctx, "Cancel", false);
        btnCancel.setOnClickListener(v -> dialog.dismiss());
        actionRow.addView(btnCancel, UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        actionRow.addView(UiHelper.hSpacer(ctx, 8));

        TextView btnComplete = UiHelper.pillButton(ctx, "Complete Sale", true);
        btnComplete.setOnClickListener(v -> {
            double cashPaid = 0, cardPaid = 0, upiPaid = 0, tendered = 0, change = 0;
            if ("Cash".equals(method[0])) {
                tendered = UiHelper.parseDouble(etCash.getText().toString(), 0);
                if (tendered + 0.005 < grandTotal) {
                    UiHelper.toast(ctx, "Cash received is less than total");
                    return;
                }
                cashPaid = grandTotal;
                change = PosEngine.computeChange(grandTotal, tendered);
            } else if ("Card".equals(method[0])) {
                cardPaid = grandTotal;
            } else if ("UPI".equals(method[0])) {
                upiPaid = grandTotal;
            } else {
                cashPaid = UiHelper.parseDouble(etSplitCash.getText().toString(), 0);
                cardPaid = UiHelper.parseDouble(etSplitCard.getText().toString(), 0);
                upiPaid = UiHelper.parseDouble(etSplitUpi.getText().toString(), 0);
                if (!PosEngine.isSplitBalanced(grandTotal, cashPaid, cardPaid, upiPaid)) {
                    UiHelper.toast(ctx, "Split total must equal " + repo.moneyExact(grandTotal));
                    return;
                }
                tendered = cashPaid;
            }

            Models.Receipt receipt = finalizeSale(method[0], cashPaid, cardPaid, upiPaid, tendered, change, etEmail.getText().toString().trim());
            dialog.dismiss();
            showSaleSuccessDialog(receipt);
        });
        actionRow.addView(btnComplete, UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.4f));
        shell.addView(actionRow);

        dialog.show();
    }

    private double[] buildCashSuggestions(double total) {
        double ceil10 = Math.ceil(total / 10.0) * 10.0;
        double ceil50 = Math.ceil(total / 50.0) * 50.0;
        double ceil100 = Math.ceil(total / 100.0) * 100.0;
        double ceil500 = Math.ceil(total / 500.0) * 500.0;
        double s2 = ceil50 > total ? ceil50 : total + 50;
        double s3 = ceil100 > s2 ? ceil100 : (ceil500 > s2 ? ceil500 : s2 + 100);
        if (s2 <= ceil10 && ceil10 > total) s2 = ceil10;
        return new double[]{ total, s2, s3 };
    }

    private Models.Receipt finalizeSale(String method, double cashPaid, double cardPaid, double upiPaid,
                                        double tendered, double change, String email) {
        Models.Receipt r = new Models.Receipt();
        r.id = Models.newId();
        r.receiptNumber = repo.generateReceiptNumber();
        r.timestamp = System.currentTimeMillis();
        r.shiftId = (repo.currentShift != null && repo.currentShift.isOpen) ? repo.currentShift.id : "";
        r.ticketName = ticketName;
        r.subtotal = cartSubtotal();
        r.discountLabel = discountLabel;
        r.discountAmount = cartDiscount();
        r.taxLabel = repo.settings.taxRatePercent > 0 ? taxLabel() : "";
        r.taxAmount = cartTax();
        r.taxInclusive = repo.settings.taxInclusive;
        r.total = cartGrandTotal();
        r.paymentMethod = method;
        r.cashPaid = cashPaid;
        r.cardPaid = cardPaid;
        r.upiPaid = upiPaid;
        r.cashTendered = tendered;
        r.changeDue = change;
        r.customerEmail = email;

        for (Models.CartLine l : cart) {
            r.lines.add(l.copy());
            Models.Item item = repo.findItem(l.itemId);
            if (item != null && item.trackStock) {
                item.stock = Math.max(0, item.stock - l.quantity);
            }
        }

        // Attach customer, deduct redeemed points, & award loyalty points
        if (selectedCustomerId != null) {
            Models.Customer c = repo.findCustomer(selectedCustomerId);
            if (c != null) {
                r.customerId = c.id;
                r.customerName = c.name;
                c.visits++;
                c.totalSpent += r.total;
                if (discountLabel != null && discountLabel.startsWith("Points (") && !discountIsPercent) {
                    int redeemed = Math.min(c.points, (int) Math.round(r.discountAmount));
                    c.points = Math.max(0, c.points - redeemed);
                }
                int pts = PosEngine.computePointsEarned(r.total, repo.settings.spendPerPoint);
                r.pointsEarned = pts;
                c.points += pts;
            }
        }

        // Record in active shift
        if (repo.currentShift != null && repo.currentShift.isOpen) {
            repo.currentShift.cashSales += cashPaid;
            repo.currentShift.cardSales += cardPaid;
            repo.currentShift.upiSales += upiPaid;
        }

        // Remove open ticket if we checked out from one
        if (editingTicketId != null) {
            for (int i = repo.openTickets.size() - 1; i >= 0; i--) {
                if (repo.openTickets.get(i).id.equals(editingTicketId)) {
                    repo.openTickets.remove(i);
                }
            }
        }

        repo.receipts.add(0, r);
        repo.save();
        clearCart();
        return r;
    }

    private void showSaleSuccessDialog(Models.Receipt r) {
        Context ctx = activity;
        LinearLayout shell = UiHelper.dialogShell(ctx, null);
        shell.setGravity(Gravity.CENTER_HORIZONTAL);
        final Dialog dialog = UiHelper.makeDialog(ctx, shell);

        ImageView icon = new ImageView(ctx);
        icon.setImageResource(R.drawable.ic_check_circle);
        shell.addView(icon, UiHelper.lpMargins(ctx, UiHelper.dp(ctx, 56), UiHelper.dp(ctx, 56), 0, 4, 0, 10));

        shell.addView(UiHelper.label(ctx, "Sale Completed!", 20, R.color.text_primary, true));
        shell.addView(UiHelper.labelColor(ctx, repo.moneyExact(r.total), 24, UiHelper.col(ctx, R.color.accent), true));
        shell.addView(UiHelper.label(ctx, r.receiptNumber + " · Paid via " + r.paymentMethod, 12.5f, R.color.text_secondary, false));

        if (r.changeDue > 0.005) {
            TextView ch = UiHelper.badge(ctx, "Change due: " + repo.moneyExact(r.changeDue),
                    UiHelper.col(ctx, R.color.green), UiHelper.col(ctx, R.color.green_soft));
            shell.addView(ch, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 10, 0, 0));
        }
        if (r.pointsEarned > 0) {
            TextView pts = UiHelper.badge(ctx, "+" + r.pointsEarned + " loyalty points awarded",
                    UiHelper.col(ctx, R.color.amber), UiHelper.col(ctx, R.color.amber_soft));
            shell.addView(pts, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 8, 0, 0));
        }

        shell.addView(UiHelper.spacer(ctx, 18));
        LinearLayout row = UiHelper.hBox(ctx);
        TextView share = UiHelper.pillButton(ctx, "Share Receipt", false);
        share.setOnClickListener(v -> UiHelper.shareText(ctx, "Receipt " + r.receiptNumber, repo.buildReceiptText(r)));
        row.addView(share, UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        row.addView(UiHelper.hSpacer(ctx, 8));
        TextView next = UiHelper.pillButton(ctx, "New Sale", true);
        next.setOnClickListener(v -> dialog.dismiss());
        row.addView(next, UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        shell.addView(row, UiHelper.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        dialog.show();
    }

    private void addSummaryRow(LinearLayout parent, String left, String right, int colorRes, boolean bold) {
        Context ctx = activity;
        LinearLayout row = UiHelper.hBox(ctx);
        row.addView(UiHelper.label(ctx, left, bold ? 15.5f : 13, colorRes, bold), UiHelper.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        row.addView(UiHelper.label(ctx, right, bold ? 15.5f : 13, colorRes, bold));
        parent.addView(row, UiHelper.lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 3, 0, 3));
    }

    private TextView smallSquareBtn(Context ctx, String symbol) {
        TextView tv = UiHelper.label(ctx, symbol, 16, R.color.text_primary, true);
        tv.setGravity(Gravity.CENTER);
        tv.setBackground(UiHelper.borderedRect(ctx, UiHelper.col(ctx, R.color.bg_surface), UiHelper.col(ctx, R.color.border_subtle), 8));
        tv.setLayoutParams(new LinearLayout.LayoutParams(UiHelper.dp(ctx, 30), UiHelper.dp(ctx, 30)));
        return tv;
    }

    private View wrapScroll(Context ctx, View child) {
        ScrollView sv = new ScrollView(ctx);
        sv.setVerticalScrollBarEnabled(false);
        sv.addView(child);
        return sv;
    }
}
