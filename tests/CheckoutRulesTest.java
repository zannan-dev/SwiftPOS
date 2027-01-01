package com.example.swiftpos;
public class CheckoutRulesTest {
    private static void check(boolean value) { if (!value) throw new AssertionError("Checkout rule failed"); }
    public static void main(String[] args) {
        check(CheckoutRules.adjustQuantity(0,-1)==0);
        check(CheckoutRules.adjustQuantity(9999,1)==9999);
        check(CheckoutRules.adjustQuantity(3,-1)==2);
        check(CheckoutRules.parsePaise("12.50")==1250);
        check(CheckoutRules.parsePaise("0")==0);
        check(CheckoutRules.parsePaise("-12")==-1);
        check(CheckoutRules.parsePaise("12.345")==-1);
        check(CheckoutRules.parsePaise("NaN")==-1);
        check(CheckoutRules.parsePaise("")==-1);
        check(CheckoutRules.matchesTea("", "All items"));
        check(CheckoutRules.matchesTea("Tea", "Beverages"));
        check(CheckoutRules.matchesTea("ചായ", "All items"));
        check(!CheckoutRules.matchesTea("tea", "Discounts"));
        check(!CheckoutRules.matchesTea("rice", "All items"));
        check(CheckoutRules.isExactSku(" tea-001 "));
        check(!CheckoutRules.isExactSku("tea"));
        Basket cart=new Basket();
        check(cart.change(0,2) && cart.change(5,3));
        check(cart.total()==99 && cart.count()==5);
        check(!cart.change(5,1) && cart.total()==99);
        check(cart.exact("puf-001")==5 && cart.matches(5,"മുട്ട","Snacks"));
        check(!cart.matches(5,"","Beverages"));
        cart.finish();
        check(cart.count()==0 && cart.stock[5]==0 && !cart.change(5,1));
        check(cart.change(1,2)); cart.clear(); check(cart.stock[1]==50);
        System.out.println("Checkout and basket checks passed");
    }
}
