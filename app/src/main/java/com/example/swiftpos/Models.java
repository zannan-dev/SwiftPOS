package com.example.swiftpos;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class Models {

    private Models() {}

    public static String newId() {
        return UUID.randomUUID().toString();
    }

    public static class Category {
        public String id;
        public String name;
        public String colorHex;

        public Category(String id, String name, String colorHex) {
            this.id = id;
            this.name = name;
            this.colorHex = colorHex;
        }

        public JSONObject toJson() throws JSONException {
            JSONObject o = new JSONObject();
            o.put("id", id);
            o.put("name", name);
            o.put("colorHex", colorHex);
            return o;
        }

        public static Category fromJson(JSONObject o) {
            return new Category(
                    o.optString("id", newId()),
                    o.optString("name", "General"),
                    o.optString("colorHex", "#0D9488")
            );
        }
    }

    public static class Item {
        public String id;
        public String name;
        public String sku;
        public String categoryId;
        public double price;
        public double cost;
        public boolean trackStock;
        public int stock;
        public int lowStockThreshold;
        public String colorHex;

        public Item(String id, String name, String sku, String categoryId,
                    double price, double cost, boolean trackStock,
                    int stock, int lowStockThreshold, String colorHex) {
            this.id = id;
            this.name = name;
            this.sku = sku != null ? sku : "";
            this.categoryId = categoryId != null ? categoryId : "";
            this.price = price;
            this.cost = cost;
            this.trackStock = trackStock;
            this.stock = stock;
            this.lowStockThreshold = lowStockThreshold;
            this.colorHex = colorHex != null ? colorHex : "#0D9488";
        }

        public boolean isLowStock() {
            return trackStock && stock <= lowStockThreshold;
        }

        public JSONObject toJson() throws JSONException {
            JSONObject o = new JSONObject();
            o.put("id", id);
            o.put("name", name);
            o.put("sku", sku);
            o.put("categoryId", categoryId);
            o.put("price", price);
            o.put("cost", cost);
            o.put("trackStock", trackStock);
            o.put("stock", stock);
            o.put("lowStockThreshold", lowStockThreshold);
            o.put("colorHex", colorHex);
            return o;
        }

        public static Item fromJson(JSONObject o) {
            return new Item(
                    o.optString("id", newId()),
                    o.optString("name", "Item"),
                    o.optString("sku", ""),
                    o.optString("categoryId", ""),
                    o.optDouble("price", 0),
                    o.optDouble("cost", 0),
                    o.optBoolean("trackStock", false),
                    o.optInt("stock", 0),
                    o.optInt("lowStockThreshold", 5),
                    o.optString("colorHex", "#0D9488")
            );
        }
    }

    public static class Discount {
        public String id;
        public String name;
        public boolean isPercent; // true = %, false = fixed amount
        public double value;

        public Discount(String id, String name, boolean isPercent, double value) {
            this.id = id;
            this.name = name;
            this.isPercent = isPercent;
            this.value = value;
        }

        public double compute(double subtotal) {
            if (subtotal <= 0 || value <= 0) return 0;
            double amount = isPercent ? subtotal * (value / 100.0) : value;
            return Math.min(amount, subtotal);
        }

        public JSONObject toJson() throws JSONException {
            JSONObject o = new JSONObject();
            o.put("id", id);
            o.put("name", name);
            o.put("isPercent", isPercent);
            o.put("value", value);
            return o;
        }

        public static Discount fromJson(JSONObject o) {
            return new Discount(
                    o.optString("id", newId()),
                    o.optString("name", "Discount"),
                    o.optBoolean("isPercent", true),
                    o.optDouble("value", 0)
            );
        }
    }

    public static class Customer {
        public String id;
        public String name;
        public String phone;
        public String email;
        public String note;
        public int points;
        public int visits;
        public double totalSpent;

        public Customer(String id, String name, String phone, String email,
                        String note, int points, int visits, double totalSpent) {
            this.id = id;
            this.name = name;
            this.phone = phone != null ? phone : "";
            this.email = email != null ? email : "";
            this.note = note != null ? note : "";
            this.points = points;
            this.visits = visits;
            this.totalSpent = totalSpent;
        }

        public JSONObject toJson() throws JSONException {
            JSONObject o = new JSONObject();
            o.put("id", id);
            o.put("name", name);
            o.put("phone", phone);
            o.put("email", email);
            o.put("note", note);
            o.put("points", points);
            o.put("visits", visits);
            o.put("totalSpent", totalSpent);
            return o;
        }

        public static Customer fromJson(JSONObject o) {
            return new Customer(
                    o.optString("id", newId()),
                    o.optString("name", "Customer"),
                    o.optString("phone", ""),
                    o.optString("email", ""),
                    o.optString("note", ""),
                    o.optInt("points", 0),
                    o.optInt("visits", 0),
                    o.optDouble("totalSpent", 0)
            );
        }
    }

    public static class CartLine {
        public String itemId;
        public String name;
        public String categoryId;
        public double unitPrice;
        public double unitCost;
        public int quantity;
        public String note;

        public CartLine(String itemId, String name, String categoryId,
                        double unitPrice, double unitCost, int quantity, String note) {
            this.itemId = itemId;
            this.name = name;
            this.categoryId = categoryId != null ? categoryId : "";
            this.unitPrice = unitPrice;
            this.unitCost = unitCost;
            this.quantity = quantity;
            this.note = note != null ? note : "";
        }

        public double lineTotal() {
            return unitPrice * quantity;
        }

        public CartLine copy() {
            return new CartLine(itemId, name, categoryId, unitPrice, unitCost, quantity, note);
        }

        public JSONObject toJson() throws JSONException {
            JSONObject o = new JSONObject();
            o.put("itemId", itemId);
            o.put("name", name);
            o.put("categoryId", categoryId);
            o.put("unitPrice", unitPrice);
            o.put("unitCost", unitCost);
            o.put("quantity", quantity);
            o.put("note", note);
            return o;
        }

        public static CartLine fromJson(JSONObject o) {
            return new CartLine(
                    o.optString("itemId", ""),
                    o.optString("name", "Item"),
                    o.optString("categoryId", ""),
                    o.optDouble("unitPrice", 0),
                    o.optDouble("unitCost", 0),
                    o.optInt("quantity", 1),
                    o.optString("note", "")
            );
        }
    }

    public static class OpenTicket {
        public String id;
        public String name;
        public String comment;
        public String customerId;
        public String discountName;
        public boolean discountIsPercent;
        public double discountValue;
        public long updatedAt;
        public List<CartLine> lines = new ArrayList<>();

        public double subtotal() {
            double s = 0;
            for (CartLine l : lines) s += l.lineTotal();
            return s;
        }

        public int itemCount() {
            int c = 0;
            for (CartLine l : lines) c += l.quantity;
            return c;
        }

        public JSONObject toJson() throws JSONException {
            JSONObject o = new JSONObject();
            o.put("id", id);
            o.put("name", name);
            o.put("comment", comment != null ? comment : "");
            o.put("customerId", customerId != null ? customerId : "");
            o.put("discountName", discountName != null ? discountName : "");
            o.put("discountIsPercent", discountIsPercent);
            o.put("discountValue", discountValue);
            o.put("updatedAt", updatedAt);
            JSONArray arr = new JSONArray();
            for (CartLine l : lines) arr.put(l.toJson());
            o.put("lines", arr);
            return o;
        }

        public static OpenTicket fromJson(JSONObject o) {
            OpenTicket t = new OpenTicket();
            t.id = o.optString("id", newId());
            t.name = o.optString("name", "Ticket");
            t.comment = o.optString("comment", "");
            t.customerId = o.optString("customerId", "");
            t.discountName = o.optString("discountName", "");
            t.discountIsPercent = o.optBoolean("discountIsPercent", true);
            t.discountValue = o.optDouble("discountValue", 0);
            t.updatedAt = o.optLong("updatedAt", System.currentTimeMillis());
            JSONArray arr = o.optJSONArray("lines");
            if (arr != null) {
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject lo = arr.optJSONObject(i);
                    if (lo != null) t.lines.add(CartLine.fromJson(lo));
                }
            }
            return t;
        }
    }

    public static class Receipt {
        public String id;
        public String receiptNumber;
        public long timestamp;
        public String shiftId;
        public String customerId;
        public String customerName;
        public String customerEmail;
        public String ticketName;
        public List<CartLine> lines = new ArrayList<>();
        public double subtotal;
        public String discountLabel;
        public double discountAmount;
        public String taxLabel;
        public double taxAmount;
        public boolean taxInclusive;
        public double total;
        public String paymentMethod; // "Cash", "Card", "UPI", "Split"
        public double cashPaid;
        public double cardPaid;
        public double upiPaid;
        public double cashTendered;
        public double changeDue;
        public boolean refunded;
        public double refundedAmount;
        public long refundedAt;
        public int pointsEarned;

        public double totalCost() {
            double c = 0;
            for (CartLine l : lines) c += l.unitCost * l.quantity;
            return c;
        }

        public JSONObject toJson() throws JSONException {
            JSONObject o = new JSONObject();
            o.put("id", id);
            o.put("receiptNumber", receiptNumber);
            o.put("timestamp", timestamp);
            o.put("shiftId", shiftId != null ? shiftId : "");
            o.put("customerId", customerId != null ? customerId : "");
            o.put("customerName", customerName != null ? customerName : "");
            o.put("customerEmail", customerEmail != null ? customerEmail : "");
            o.put("ticketName", ticketName != null ? ticketName : "");
            JSONArray arr = new JSONArray();
            for (CartLine l : lines) arr.put(l.toJson());
            o.put("lines", arr);
            o.put("subtotal", subtotal);
            o.put("discountLabel", discountLabel != null ? discountLabel : "");
            o.put("discountAmount", discountAmount);
            o.put("taxLabel", taxLabel != null ? taxLabel : "");
            o.put("taxAmount", taxAmount);
            o.put("taxInclusive", taxInclusive);
            o.put("total", total);
            o.put("paymentMethod", paymentMethod != null ? paymentMethod : "Cash");
            o.put("cashPaid", cashPaid);
            o.put("cardPaid", cardPaid);
            o.put("upiPaid", upiPaid);
            o.put("cashTendered", cashTendered);
            o.put("changeDue", changeDue);
            o.put("refunded", refunded);
            o.put("refundedAmount", refundedAmount);
            o.put("refundedAt", refundedAt);
            o.put("pointsEarned", pointsEarned);
            return o;
        }

        public static Receipt fromJson(JSONObject o) {
            Receipt r = new Receipt();
            r.id = o.optString("id", newId());
            r.receiptNumber = o.optString("receiptNumber", "#0000");
            r.timestamp = o.optLong("timestamp", System.currentTimeMillis());
            r.shiftId = o.optString("shiftId", "");
            r.customerId = o.optString("customerId", "");
            r.customerName = o.optString("customerName", "");
            r.customerEmail = o.optString("customerEmail", "");
            r.ticketName = o.optString("ticketName", "");
            JSONArray arr = o.optJSONArray("lines");
            if (arr != null) {
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject lo = arr.optJSONObject(i);
                    if (lo != null) r.lines.add(CartLine.fromJson(lo));
                }
            }
            r.subtotal = o.optDouble("subtotal", 0);
            r.discountLabel = o.optString("discountLabel", "");
            r.discountAmount = o.optDouble("discountAmount", 0);
            r.taxLabel = o.optString("taxLabel", "");
            r.taxAmount = o.optDouble("taxAmount", 0);
            r.taxInclusive = o.optBoolean("taxInclusive", false);
            r.total = o.optDouble("total", 0);
            r.paymentMethod = o.optString("paymentMethod", "Cash");
            r.cashPaid = o.optDouble("cashPaid", 0);
            r.cardPaid = o.optDouble("cardPaid", 0);
            r.upiPaid = o.optDouble("upiPaid", 0);
            r.cashTendered = o.optDouble("cashTendered", 0);
            r.changeDue = o.optDouble("changeDue", 0);
            r.refunded = o.optBoolean("refunded", false);
            r.refundedAmount = o.optDouble("refundedAmount", 0);
            r.refundedAt = o.optLong("refundedAt", 0);
            r.pointsEarned = o.optInt("pointsEarned", 0);
            return r;
        }
    }

    public static class CashMovement {
        public long timestamp;
        public boolean isPayIn; // true = Pay In, false = Pay Out
        public double amount;
        public String comment;

        public CashMovement(long timestamp, boolean isPayIn, double amount, String comment) {
            this.timestamp = timestamp;
            this.isPayIn = isPayIn;
            this.amount = amount;
            this.comment = comment != null ? comment : "";
        }

        public JSONObject toJson() throws JSONException {
            JSONObject o = new JSONObject();
            o.put("timestamp", timestamp);
            o.put("isPayIn", isPayIn);
            o.put("amount", amount);
            o.put("comment", comment);
            return o;
        }

        public static CashMovement fromJson(JSONObject o) {
            return new CashMovement(
                    o.optLong("timestamp", System.currentTimeMillis()),
                    o.optBoolean("isPayIn", true),
                    o.optDouble("amount", 0),
                    o.optString("comment", "")
            );
        }
    }

    public static class Shift {
        public String id;
        public long openedAt;
        public long closedAt;
        public boolean isOpen;
        public double openingCash;
        public double cashSales;
        public double cashRefunds;
        public double cardSales;
        public double upiSales;
        public double actualCash;
        public List<CashMovement> movements = new ArrayList<>();

        public double totalPayIns() {
            double s = 0;
            for (CashMovement m : movements) {
                if (m.isPayIn) s += m.amount;
            }
            return s;
        }

        public double totalPayOuts() {
            double s = 0;
            for (CashMovement m : movements) {
                if (!m.isPayIn) s += m.amount;
            }
            return s;
        }

        public double expectedCash() {
            return openingCash + cashSales - cashRefunds + totalPayIns() - totalPayOuts();
        }

        public double totalGrossSales() {
            return cashSales + cardSales + upiSales;
        }

        public JSONObject toJson() throws JSONException {
            JSONObject o = new JSONObject();
            o.put("id", id);
            o.put("openedAt", openedAt);
            o.put("closedAt", closedAt);
            o.put("isOpen", isOpen);
            o.put("openingCash", openingCash);
            o.put("cashSales", cashSales);
            o.put("cashRefunds", cashRefunds);
            o.put("cardSales", cardSales);
            o.put("upiSales", upiSales);
            o.put("actualCash", actualCash);
            JSONArray arr = new JSONArray();
            for (CashMovement m : movements) arr.put(m.toJson());
            o.put("movements", arr);
            return o;
        }

        public static Shift fromJson(JSONObject o) {
            Shift s = new Shift();
            s.id = o.optString("id", newId());
            s.openedAt = o.optLong("openedAt", System.currentTimeMillis());
            s.closedAt = o.optLong("closedAt", 0);
            s.isOpen = o.optBoolean("isOpen", true);
            s.openingCash = o.optDouble("openingCash", 0);
            s.cashSales = o.optDouble("cashSales", 0);
            s.cashRefunds = o.optDouble("cashRefunds", 0);
            s.cardSales = o.optDouble("cardSales", 0);
            s.upiSales = o.optDouble("upiSales", 0);
            s.actualCash = o.optDouble("actualCash", 0);
            JSONArray arr = o.optJSONArray("movements");
            if (arr != null) {
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject mo = arr.optJSONObject(i);
                    if (mo != null) s.movements.add(CashMovement.fromJson(mo));
                }
            }
            return s;
        }
    }

    public static class StoreSettings {
        public String storeName = "My Coffee & Retail";
        public String receiptFooter = "Thank you for visiting! Please come again.";
        public String currencySymbol = "₹";
        public String taxName = "GST";
        public double taxRatePercent = 5.0;
        public boolean taxInclusive = false;
        public boolean openTicketsEnabled = true;
        public double spendPerPoint = 100.0; // e.g., earn 1 point per ₹100 spent

        public JSONObject toJson() throws JSONException {
            JSONObject o = new JSONObject();
            o.put("storeName", storeName);
            o.put("receiptFooter", receiptFooter);
            o.put("currencySymbol", currencySymbol);
            o.put("taxName", taxName);
            o.put("taxRatePercent", taxRatePercent);
            o.put("taxInclusive", taxInclusive);
            o.put("openTicketsEnabled", openTicketsEnabled);
            o.put("spendPerPoint", spendPerPoint);
            return o;
        }

        public static StoreSettings fromJson(JSONObject o) {
            StoreSettings s = new StoreSettings();
            if (o == null) return s;
            s.storeName = o.optString("storeName", s.storeName);
            s.receiptFooter = o.optString("receiptFooter", s.receiptFooter);
            s.currencySymbol = o.optString("currencySymbol", s.currencySymbol);
            s.taxName = o.optString("taxName", s.taxName);
            s.taxRatePercent = o.optDouble("taxRatePercent", s.taxRatePercent);
            s.taxInclusive = o.optBoolean("taxInclusive", s.taxInclusive);
            s.openTicketsEnabled = o.optBoolean("openTicketsEnabled", s.openTicketsEnabled);
            s.spendPerPoint = o.optDouble("spendPerPoint", s.spendPerPoint);
            return s;
        }
    }
}
