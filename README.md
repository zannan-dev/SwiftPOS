# SwiftPOS (`develop` branch — UI Only)

On the `develop` branch, all previous app logic, screens, models, persistence, and tests have been removed so we can focus strictly on rebuilding the UI step by step starting from the main **Ticket** screen.

## Current Screen
- Green top app bar with hamburger menu, **Ticket** title, receipt count badge (`0`), notification bell, add-customer icon, and overflow menu
- Olive-green **CHARGE / `₹0.00`** banner button
- **All items** category dropdown strip with vertical divider and search icon
- Item row: **Black Tea** thumbnail, label, and **`₹12.00`** price

## Build APK
```bash
./build_apk.sh
```
Outputs `dist/SwiftPOS-v1.0.apk`.

*(The previous full feature prototype remains preserved on the `main` branch.)*
