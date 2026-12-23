package com.example.swiftpos;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class PosRepository {
    private static final String FILE_NAME = "swiftpos_store_v1.json";

    private final Context context;
    public Models.StoreSettings settings = new Models.StoreSettings();
    public final List<Models.Category> categories = new ArrayList<>();
    public final List<Models.Item> items = new ArrayList<>();
    public final List<Models.Discount> discounts = new ArrayList<>();
    public final List<Models.Customer> customers = new ArrayList<>();
    public final List<Models.OpenTicket> openTickets = new ArrayList<>();
    public final List<Models.Receipt> receipts = new ArrayList<>();
    public Models.Shift currentShift;
    public final List<Models.Shift> closedShifts = new ArrayList<>();
    public int nextReceiptSeq = 1001;

    private final DecimalFormat moneyFmt = new DecimalFormat("#,##0.00");
    private final DecimalFormat wholeFmt = new DecimalFormat("#,##0");

    public PosRepository(Context context) {
        this.context = context.getApplicationContext();
        load();
    }

    public String money(double amount) {
        boolean neg = amount < -0.0001;
        double abs = Math.abs(amount);
        String formatted = (Math.abs(abs - Math.rint(abs)) < 0.005 && abs >= 10)
                ? wholeFmt.format(Math.rint(abs))
                : moneyFmt.format(abs);
        return (neg ? "-" : "") + settings.currencySymbol + formatted;
    }

    public String moneyExact(double amount) {
        boolean neg = amount < -0.0001;
        return (neg ? "-" : "") + settings.currencySymbol + moneyFmt.format(Math.abs(amount));
    }

    public Models.Category findCategory(String id) {
        if (id == null) return null;
        for (Models.Category c : categories) {
            if (c.id.equals(id)) return c;
        }
        return null;
    }

    public Models.Item findItem(String id) {
        if (id == null) return null;
        for (Models.Item i : items) {
            if (i.id.equals(id)) return i;
        }
        return null;
    }

    public Models.Customer findCustomer(String id) {
        if (id == null) return null;
        for (Models.Customer c : customers) {
            if (c.id.equals(id)) return c;
        }
        return null;
    }

    public int lowStockCount() {
        int count = 0;
        for (Models.Item i : items) {
            if (i.isLowStock()) count++;
        }
        return count;
    }

    public String generateReceiptNumber() {
        String num = "#" + nextReceiptSeq;
        nextReceiptSeq++;
        return num;
    }

    public void load() {
        File file = new File(context.getFilesDir(), FILE_NAME);
        if (!file.exists()) {
            seedDemoData();
            save();
            return;
        }
        try (FileInputStream fis = new FileInputStream(file);
             ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
            byte[] buf = new byte[4096];
            int n;
            while ((n = fis.read(buf)) != -1) {
                bos.write(buf, 0, n);
            }
            JSONObject root = new JSONObject(bos.toString(StandardCharsets.UTF_8.name()));
            settings = Models.StoreSettings.fromJson(root.optJSONObject("settings"));
            nextReceiptSeq = root.optInt("nextReceiptSeq", 1001);

            categories.clear();
            JSONArray catArr = root.optJSONArray("categories");
            if (catArr != null) {
                for (int i = 0; i < catArr.length(); i++) {
                    JSONObject o = catArr.optJSONObject(i);
                    if (o != null) categories.add(Models.Category.fromJson(o));
                }
            }

            items.clear();
            JSONArray itemArr = root.optJSONArray("items");
            if (itemArr != null) {
                for (int i = 0; i < itemArr.length(); i++) {
                    JSONObject o = itemArr.optJSONObject(i);
                    if (o != null) items.add(Models.Item.fromJson(o));
                }
            }

            discounts.clear();
            JSONArray discArr = root.optJSONArray("discounts");
            if (discArr != null) {
                for (int i = 0; i < discArr.length(); i++) {
                    JSONObject o = discArr.optJSONObject(i);
                    if (o != null) discounts.add(Models.Discount.fromJson(o));
                }
            }

            customers.clear();
            JSONArray custArr = root.optJSONArray("customers");
            if (custArr != null) {
                for (int i = 0; i < custArr.length(); i++) {
                    JSONObject o = custArr.optJSONObject(i);
                    if (o != null) customers.add(Models.Customer.fromJson(o));
                }
            }

            openTickets.clear();
            JSONArray tkArr = root.optJSONArray("openTickets");
            if (tkArr != null) {
                for (int i = 0; i < tkArr.length(); i++) {
                    JSONObject o = tkArr.optJSONObject(i);
                    if (o != null) openTickets.add(Models.OpenTicket.fromJson(o));
                }
            }

            receipts.clear();
            JSONArray recArr = root.optJSONArray("receipts");
            if (recArr != null) {
                for (int i = 0; i < recArr.length(); i++) {
                    JSONObject o = recArr.optJSONObject(i);
                    if (o != null) receipts.add(Models.Receipt.fromJson(o));
                }
            }

            JSONObject curShiftObj = root.optJSONObject("currentShift");
            currentShift = curShiftObj != null ? Models.Shift.fromJson(curShiftObj) : null;

            closedShifts.clear();
            JSONArray csArr = root.optJSONArray("closedShifts");
            if (csArr != null) {
                for (int i = 0; i < csArr.length(); i++) {
                    JSONObject o = csArr.optJSONObject(i);
                    if (o != null) closedShifts.add(Models.Shift.fromJson(o));
                }
            }
        } catch (Exception e) {
            seedDemoData();
            save();
        }
    }

    public synchronized void save() {
        try {
            JSONObject root = new JSONObject();
            root.put("settings", settings.toJson());
            root.put("nextReceiptSeq", nextReceiptSeq);

            JSONArray catArr = new JSONArray();
            for (Models.Category c : categories) catArr.put(c.toJson());
            root.put("categories", catArr);

            JSONArray itemArr = new JSONArray();
            for (Models.Item i : items) itemArr.put(i.toJson());
            root.put("items", itemArr);

            JSONArray discArr = new JSONArray();
            for (Models.Discount d : discounts) discArr.put(d.toJson());
            root.put("discounts", discArr);

            JSONArray custArr = new JSONArray();
            for (Models.Customer c : customers) custArr.put(c.toJson());
            root.put("customers", custArr);

            JSONArray tkArr = new JSONArray();
            for (Models.OpenTicket t : openTickets) tkArr.put(t.toJson());
            root.put("openTickets", tkArr);

            JSONArray recArr = new JSONArray();
            for (Models.Receipt r : receipts) recArr.put(r.toJson());
            root.put("receipts", recArr);

            if (currentShift != null) {
                root.put("currentShift", currentShift.toJson());
            }

            JSONArray csArr = new JSONArray();
            for (Models.Shift s : closedShifts) csArr.put(s.toJson());
            root.put("closedShifts", csArr);

            File target = new File(context.getFilesDir(), FILE_NAME);
            File tmp = new File(context.getFilesDir(), FILE_NAME + ".tmp");
            try (FileOutputStream fos = new FileOutputStream(tmp)) {
                fos.write(root.toString().getBytes(StandardCharsets.UTF_8));
                fos.flush();
            }
            if (target.exists()) {
                //noinspection ResultOfMethodCallIgnored
                target.delete();
            }
            //noinspection ResultOfMethodCallIgnored
            tmp.renameTo(target);
        } catch (Exception ignored) {
            // Keep running cleanly in memory
        }
    }

    public void resetDemoData() {
        seedDemoData();
        save();
    }

    private void seedDemoData() {
        settings = new Models.StoreSettings();
        categories.clear();
        items.clear();
        discounts.clear();
        customers.clear();
        openTickets.clear();
        receipts.clear();
        closedShifts.clear();
        nextReceiptSeq = 1004;

        Models.Category catCoffee = new Models.Category("cat_coffee", "Coffee & Tea", "#0D9488");
        Models.Category catBakery = new Models.Category("cat_bakery", "Bakery", "#D97706");
        Models.Category catCold = new Models.Category("cat_cold", "Cold Drinks", "#2563EB");
        Models.Category catSnacks = new Models.Category("cat_snacks", "Snacks", "#E11D48");
        Models.Category catRetail = new Models.Category("cat_retail", "Retail", "#7C3AED");

        categories.add(catCoffee);
        categories.add(catBakery);
        categories.add(catCold);
        categories.add(catSnacks);
        categories.add(catRetail);

        items.add(new Models.Item("it_1", "Cappuccino", "COF-101", catCoffee.id, 140, 42, true, 48, 10, "#0D9488"));
        items.add(new Models.Item("it_2", "Filter Coffee", "COF-102", catCoffee.id, 80, 22, true, 60, 12, "#0F766E"));
        items.add(new Models.Item("it_3", "Masala Chai", "TEA-103", catCoffee.id, 60, 16, true, 75, 15, "#14B8A6"));
        items.add(new Models.Item("it_4", "Café Latte", "COF-104", catCoffee.id, 160, 48, true, 40, 10, "#0D9488"));
        items.add(new Models.Item("it_5", "Butter Croissant", "BAK-201", catBakery.id, 120, 45, true, 14, 5, "#D97706"));
        items.add(new Models.Item("it_6", "Blueberry Muffin", "BAK-202", catBakery.id, 110, 40, true, 4, 5, "#F59E0B"));
        items.add(new Models.Item("it_7", "Veg Sandwich", "BAK-203", catBakery.id, 150, 58, true, 18, 6, "#B45309"));
        items.add(new Models.Item("it_8", "Cold Brew", "CLD-301", catCold.id, 180, 52, true, 24, 6, "#2563EB"));
        items.add(new Models.Item("it_9", "Fresh Lime Soda", "CLD-302", catCold.id, 90, 20, true, 30, 8, "#0284C7"));
        items.add(new Models.Item("it_10", "Mineral Water", "CLD-303", catCold.id, 30, 12, true, 5, 10, "#3B82F6"));
        items.add(new Models.Item("it_11", "Salted Cookies", "SNK-401", catSnacks.id, 70, 28, true, 22, 6, "#E11D48"));
        items.add(new Models.Item("it_12", "Roast Beans 250g", "RTL-501", catRetail.id, 420, 230, true, 9, 4, "#7C3AED"));

        discounts.add(new Models.Discount("disc_1", "Happy Hour 10%", true, 10));
        discounts.add(new Models.Discount("disc_2", "Staff 20%", true, 20));
        discounts.add(new Models.Discount("disc_3", "Loyalty ₹50", false, 50));

        Models.Customer c1 = new Models.Customer("cust_1", "Aarav Sharma", "+91 98765 43210", "aarav@example.com", "Prefers oat milk latte", 24, 6, 2450);
        Models.Customer c2 = new Models.Customer("cust_2", "Priya Nair", "+91 98111 22334", "priya@example.com", "Regular morning coffee", 12, 3, 1280);
        customers.add(c1);
        customers.add(c2);

        // Open an active shift so users can immediately sell and inspect drawer math
        long now = System.currentTimeMillis();
        Models.Shift shift = new Models.Shift();
        shift.id = "shift_1";
        shift.openedAt = now - 3 * 3600_000L;
        shift.isOpen = true;
        shift.openingCash = 2000;
        shift.movements.add(new Models.CashMovement(now - 2 * 3600_000L, false, 150, "Milk delivery"));

        // Seed 3 sample receipts for today so Receipts & Analytics aren't empty
        Models.Receipt r1 = new Models.Receipt();
        r1.id = "rec_1";
        r1.receiptNumber = "#1001";
        r1.timestamp = now - 95 * 60_000L;
        r1.shiftId = shift.id;
        r1.customerId = c1.id;
        r1.customerName = c1.name;
        r1.lines.add(new Models.CartLine("it_1", "Cappuccino", catCoffee.id, 140, 42, 2, ""));
        r1.lines.add(new Models.CartLine("it_5", "Butter Croissant", catBakery.id, 120, 45, 1, ""));
        r1.subtotal = 400;
        r1.taxLabel = "GST 5%";
        r1.taxAmount = 20;
        r1.total = 420;
        r1.paymentMethod = "Cash";
        r1.cashPaid = 420;
        r1.cashTendered = 500;
        r1.changeDue = 80;
        r1.pointsEarned = 4;
        shift.cashSales += r1.total;

        Models.Receipt r2 = new Models.Receipt();
        r2.id = "rec_2";
        r2.receiptNumber = "#1002";
        r2.timestamp = now - 48 * 60_000L;
        r2.shiftId = shift.id;
        r2.lines.add(new Models.CartLine("it_8", "Cold Brew", catCold.id, 180, 52, 1, ""));
        r2.lines.add(new Models.CartLine("it_7", "Veg Sandwich", catBakery.id, 150, 58, 1, ""));
        r2.subtotal = 330;
        r2.discountLabel = "Happy Hour 10%";
        r2.discountAmount = 33;
        r2.taxLabel = "GST 5%";
        r2.taxAmount = 14.85;
        r2.total = 311.85;
        r2.paymentMethod = "UPI";
        r2.upiPaid = 311.85;
        shift.upiSales += r2.total;

        Models.Receipt r3 = new Models.Receipt();
        r3.id = "rec_3";
        r3.receiptNumber = "#1003";
        r3.timestamp = now - 15 * 60_000L;
        r3.shiftId = shift.id;
        r3.customerId = c2.id;
        r3.customerName = c2.name;
        r3.lines.add(new Models.CartLine("it_12", "Roast Beans 250g", catRetail.id, 420, 230, 1, ""));
        r3.lines.add(new Models.CartLine("it_3", "Masala Chai", catCoffee.id, 60, 16, 2, ""));
        r3.subtotal = 540;
        r3.taxLabel = "GST 5%";
        r3.taxAmount = 27;
        r3.total = 567;
        r3.paymentMethod = "Card";
        r3.cardPaid = 567;
        r3.pointsEarned = 5;
        shift.cardSales += r3.total;

        receipts.add(r3);
        receipts.add(r2);
        receipts.add(r1);
        currentShift = shift;

        // Seed 1 sample open ticket (table order)
        Models.OpenTicket tk = new Models.OpenTicket();
        tk.id = "tk_1";
        tk.name = "Table 3";
        tk.comment = "Less sugar";
        tk.updatedAt = now - 10 * 60_000L;
        tk.lines.add(new Models.CartLine("it_4", "Café Latte", catCoffee.id, 160, 48, 2, ""));
        tk.lines.add(new Models.CartLine("it_6", "Blueberry Muffin", catBakery.id, 110, 40, 1, ""));
        openTickets.add(tk);
    }

    public String buildReceiptText(Models.Receipt r) {
        SimpleDateFormat df = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault());
        StringBuilder sb = new StringBuilder();
        sb.append(settings.storeName).append("\n");
        sb.append("Receipt ").append(r.receiptNumber).append("\n");
        sb.append(df.format(new Date(r.timestamp))).append("\n");
        if (r.ticketName != null && !r.ticketName.isEmpty()) {
            sb.append("Order: ").append(r.ticketName).append("\n");
        }
        if (r.customerName != null && !r.customerName.isEmpty()) {
            sb.append("Customer: ").append(r.customerName).append("\n");
        }
        if (r.refunded) {
            sb.append("*** REFUNDED ***\n");
        }
        sb.append("--------------------------------\n");
        for (Models.CartLine l : r.lines) {
            sb.append(l.name).append(" x").append(l.quantity)
                    .append("   ").append(moneyExact(l.lineTotal())).append("\n");
        }
        sb.append("--------------------------------\n");
        sb.append("Subtotal: ").append(moneyExact(r.subtotal)).append("\n");
        if (r.discountAmount > 0.005) {
            sb.append("Discount (").append(r.discountLabel).append("): -")
                    .append(moneyExact(r.discountAmount)).append("\n");
        }
        if (r.taxAmount > 0.005) {
            sb.append(r.taxLabel).append(r.taxInclusive ? " (incl.): " : ": ")
                    .append(moneyExact(r.taxAmount)).append("\n");
        }
        sb.append("TOTAL: ").append(moneyExact(r.total)).append("\n");
        sb.append("Paid via ").append(r.paymentMethod);
        if (r.cashPaid > 0 && "Cash".equals(r.paymentMethod) && r.cashTendered > 0) {
            sb.append(" (Tendered ").append(moneyExact(r.cashTendered))
                    .append(", Change ").append(moneyExact(r.changeDue)).append(")");
        } else if ("Split".equals(r.paymentMethod)) {
            sb.append(" (Cash ").append(moneyExact(r.cashPaid))
                    .append(" + Card ").append(moneyExact(r.cardPaid))
                    .append(r.upiPaid > 0 ? " + UPI " + moneyExact(r.upiPaid) : "")
                    .append(")");
        }
        sb.append("\n");
        if (r.pointsEarned > 0) {
            sb.append("Loyalty points earned: +").append(r.pointsEarned).append("\n");
        }
        if (settings.receiptFooter != null && !settings.receiptFooter.isEmpty()) {
            sb.append("\n").append(settings.receiptFooter).append("\n");
        }
        return sb.toString();
    }

    public String buildSalesCsv(long sinceMillis) {
        SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US);
        StringBuilder sb = new StringBuilder();
        sb.append("Receipt,Date,Status,Customer,Payment,Subtotal,Discount,Tax,Total,Cost,Profit\n");
        for (Models.Receipt r : receipts) {
            if (r.timestamp < sinceMillis) continue;
            double cost = r.totalCost();
            double netTotal = r.refunded ? 0 : r.total;
            double netProfit = r.refunded ? 0 : (r.total - r.taxAmount - cost);
            sb.append(csv(r.receiptNumber)).append(',')
                    .append(csv(df.format(new Date(r.timestamp)))).append(',')
                    .append(r.refunded ? "Refunded" : "Completed").append(',')
                    .append(csv(r.customerName)).append(',')
                    .append(csv(r.paymentMethod)).append(',')
                    .append(String.format(Locale.US, "%.2f", r.subtotal)).append(',')
                    .append(String.format(Locale.US, "%.2f", r.discountAmount)).append(',')
                    .append(String.format(Locale.US, "%.2f", r.taxAmount)).append(',')
                    .append(String.format(Locale.US, "%.2f", netTotal)).append(',')
                    .append(String.format(Locale.US, "%.2f", r.refunded ? 0 : cost)).append(',')
                    .append(String.format(Locale.US, "%.2f", netProfit)).append('\n');
        }
        return sb.toString();
    }

    private String csv(String s) {
        if (s == null) return "";
        String escaped = s.replace("\"", "\"\"");
        return "\"" + escaped + "\"";
    }
}
