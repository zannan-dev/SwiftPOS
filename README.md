# SwiftPOS Preview
Android checkout prototype based on develop. Ten demo products support English and Malayalam search, exact SKU entry, quantity editing, session stock, and mixed baskets. Long-press a product to enter a quantity. Use the payment screen for simulations only. This checkout does not write to the legacy sample receipts or item manager. No persistent inventory or payment processing.

Run ./build_apk.sh with SDK 35 and JDK 17. The script uses a separate preview package so an existing SwiftPOS app can remain installed. GitHub Actions runs the tests and builds the preview on pushes to gpt.

[Market review and validation plan](docs/kerala-pos-ux.md)
