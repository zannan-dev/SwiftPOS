# Kerala counter workflow research — January 2027
## Scope and evidence
Public vendor pages and independent review summaries were reviewed. These identify relevant Indian and Kerala-market competitors, not independently verified Kerala market-share leaders. No proprietary app or decompiled assets were used.

| POS comparator | Publicly documented capabilities | Design implication for SwiftPOS |
| --- | --- | --- |
| [Retail Daddy (Kerala)](https://retaildaddy.in/) | Barcode and touch sales panel, stock, UPI, credit and loyalty | Search and touch add should coexist; keep the amount and cart continuously visible. |
| [Vyapar (Google Play)](https://play.google.com/store/apps/details?id=in.android.vyapar) | Offline billing, GST invoice, UPI QR, barcode, inventory, WhatsApp sharing | Separate payment recording from processing; prioritize discoverable search and shareable receipts. |
| [Gingr POS (Manjeri)](https://www.gingr.in/kerala/shop-billing-software) | Phone camera barcode, offline billing, credit reminders, Malayalam support | Make checkout practical on a small Android phone; Malayalam product search can reduce language friction. |
| [Piatto Pro (Kerala)](https://piattopro.com/in/pos-software-kerala/) | Offline counter, barcode, thermal printer, GST, multiple cashiers | Counter operation cannot depend on cloud; maintain clear local-versus-cloud status. |
| [Petpooja (Capterra India)](https://www.capterra.in/software/172163/petpooja-restaurant-management-platform) | Restaurant billing, menu, reporting, inventory and online-order integrations | Keep quick product tiles and category workflows. Restaurant KOT needs separate real implementation. |
| [Gofrugal (Capterra review analysis)](https://www.capterra.com/resources/best-convenience-store-pos-system-reviews-analysis/) | Billing, inventory, purchasing and reporting; a review cites slow support for major issues | Make empty states and input errors self-explanatory, avoid unclear sync states. |

[Kochi buyer guide](https://www.caddayn.com/blogs/pos-software-kochi-a-local-kerala-buyers-guide/) raises workflow fit, training, printer/scanner testing and unreliable connectivity. [Calicut local retail vendor](https://www.symake.com/retail-pos-software/calicut) highlights queues, mixed tender, offers and bilingual receipts. These are vendor observations, not audited performance measurements. 

## This branch: counter-first UI
- New restrained ink/teal palette, clear typography, larger touch targets, persistent search and category filtering.
- Sticky phone cart: immediate quantity adjustment, review and pay amount. Tablet: persistent ticket and search, quick quantity controls.
- Search by demo SKU, English and Malayalam name; exact SKU + Enter adds the matching sample product. Physical scanner and camera are not yet validated/implemented respectively.
- Cash quick amounts, exact cash, calculated change or cash still due, invalid/insufficient payment blocked. Manual demo card/UPI confirmations; split balance based on confirmation.
- Demo receipt sharing through the native Android share sheet (no email/WhatsApp delivery promise).
- No fake cloud sync success. Ten bilingual sample products support mixed baskets and session-only stock; no claim of GST compliance, actual payment capture, inventory persistence or real receipts.

## Validation plan (targets, not measured results)
1. New cashier cold-start-to-first product: only one product tap; search and filter always visible.
2. One-product checkout: tap product, tap Pay, verify amount and confirm cash (three actions after launch).
3. Repeated SKU keyboard entry: clear filter and add on exact SKU + Enter; no duplicate due to key-up.
4. Insufficient/invalid cash: cannot confirm; verify exact rupee totals and change.
5. Test phone 360dp portrait, tablet 600dp+, large fonts, landscape, keyboard and TalkBack on actual devices.
6. Compare timed 10-item baskets with products in a local shop; test training time, mis-taps and offline recovery before claiming superior speed.

## Next production work
Real product catalog and durable sales/stock; GST per-line taxes and invoice numbering reviewed with accountant; physical barcode/camera and printer; weighted items; payment reconciliation; customer credit; backup/restore; full Malayalam translation; restaurant KOT; role access and multi-counter sync. The `develop` base explicitly lacks production models, persistence and full app logic. These require separate implementation, not decorative controls.
