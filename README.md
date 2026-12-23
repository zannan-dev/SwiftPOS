# SwiftPOS — Original Clean-Room Android POS App

An original, offline-first Android Point-of-Sale (POS) application built from scratch based on publicly documented mobile POS workflows (no third-party APK code, branding, or proprietary assets).

## Output APK
- `dist/SwiftPOS-v1.0.apk` (~111 KB, signed debug build)
- Package: `com.example.swiftpos` (`versionCode 1`, `versionName 1.0`)
- Compatibility: Android 7.0 (`minSdk 24`) through Android 15 (`targetSdk 35`)

## Features Implemented
1. **Sales Register (`Sales` tab)**
   - Grid & List product toggle with color-coded tiles
   - Live name/SKU search & dynamic category filter pills with counts
   - Active cart quantity badges & long-press to decrement
   - Ticket sheet: adjust quantities, clear ticket, attach customer, apply discounts (saved `%`/fixed, custom `%`, or **redeem loyalty points**)
   - **Open Tickets** (table orders): save, rename, add comment, reload, **split** ticket, **merge all** tickets, delete
   - **Payment dialog**: **Cash** (quick denominations + live change due), **Card**, **UPI**, and **Split payment** (`Cash + Card + UPI` balanced check)
   - Automatic stock deduction, loyalty point awards, active shift tracking, and shareable receipt confirmation
2. **Receipts & Refunds (`Receipts` tab)**
   - Today's sales count & total summary
   - Search by receipt `#`, customer, or payment method
   - Full receipt breakdown dialog with **Share Receipt** (Android share sheet) and **Issue Full Refund** (restores tracked stock, deducts cash refund from open shift, reverses customer loyalty points)
3. **Catalog & Inventory (`Items` tab)**
   - **Items**: Add/edit/delete items with SKU, category, selling price, cost price (with live margin %), track-stock toggle, quantity, low-stock threshold alert & filter, 8-color tile swatches
   - **Categories**: Create/rename/delete categories
   - **Discounts**: Create/edit/delete reusable `%` or fixed-amount discounts
4. **Shift Cash Management & Analytics (`Shift` tab)**
   - Open shift (opening float), **Pay In**, **Pay Out** (with reason comments), live **Expected Cash in Drawer**, **Close Shift** (records actual cash & over/short discrepancy), closed shift history
   - Sales Analytics for **Today / 7D / 30D**: Net Sales, Est. Profit, Avg. Ticket, Refunds, Tax, Discounts
   - Visual proportional bar charts: **Sales by Payment Type**, **Top Selling Items**, **Sales by Category**
   - **Export Sales CSV** via Android share sheet
5. **Customers, Loyalty & Settings (`More` tab)**
   - Customer directory with name, phone, email, notes, visit count, lifetime spend, loyalty points balance
   - Store settings: store name, currency presets (`₹`, `$`, `€`, `£`, `AED`), tax name/rate, **tax-inclusive / exclusive** toggle, Open Tickets toggle, loyalty earn rate, receipt footer, and **Reset Demo Data**
6. **UI & Storage**
   - Automatic Light & Dark mode, Android 15 edge-to-edge inset handling, adaptive teal register icon + `mdpi`–`xxxhdpi` PNG fallbacks
   - Offline-first atomic JSON file storage in app-private storage (`swiftpos_store_v1.json`)

## Not Included (Requires External Hardware or Cloud Backend)
- Cloud Web Back Office / multi-device real-time sync & multi-store cloud accounts
- Direct Bluetooth/Ethernet ESC/POS thermal printer drivers & physical cash drawer kicks (receipts share via Android share intent)
- Live payment gateway SDKs (Card/UPI are recorded as tender types)
- Camera barcode scanning ML library / embedded weight barcode hardware
- Separate Kitchen Display (KDS) / Customer Display (CDS) companion apps & cloud employee PIN sync

## Run Unit Tests
```bash
mkdir -p build/test-classes
javac -d build/test-classes app/src/main/java/com/example/swiftpos/PosEngine.java tests/PosEngineTest.java
java -cp build/test-classes com.example.swiftpos.PosEngineTest
```

## Rebuild APK
```bash
./build_apk.sh
```
