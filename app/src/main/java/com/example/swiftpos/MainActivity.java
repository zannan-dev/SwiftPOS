package com.example.swiftpos;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextWatcher;
import android.text.style.ForegroundColorSpan;
import android.text.style.UnderlineSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.animation.DecelerateInterpolator;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {

    private static final int SCREEN_SALES = 0;
    private static final int SCREEN_RECEIPTS = 1;
    private static final int SCREEN_ITEMS = 2;
    private static final int SCREEN_SETTINGS = 3;
    private static final int SCREEN_SUPPORT = 4;

    private static final double BLACK_TEA_PRICE = 12.0;

    private static final String[] COUNTRIES = {
            "Aland Islands", "Albania", "Algeria", "American Samoa", "Andorra",
            "Angola", "Anguilla", "Antigua & Barbuda", "Argentina", "Armenia",
            "Aruba", "Australia", "Austria", "Azerbaijan", "Bahamas", "Bahrain",
            "Bangladesh", "Belgium", "Brazil", "Canada", "China", "France",
            "Germany", "India", "Indonesia", "Italy", "Japan", "Malaysia",
            "Netherlands", "Singapore", "Spain", "United Arab Emirates",
            "United Kingdom", "United States"
    };

    private static final String[] PRINTER_MODELS = {
            "No printer", "Bluetooth ESC/POS", "Ethernet Thermal", "USB Receipt Printer"
    };

    private View drawerScrim;
    private View drawerPanel;
    private boolean drawerOpen = false;
    private int currentScreen = SCREEN_SALES;

    // UI-only states
    private final Basket basket = new Basket();
    private android.widget.GridView menu;
    private LinearLayout lines;
    private final ArrayList<Integer> visibleItems = new ArrayList<>();
    private final android.widget.BaseAdapter products = new android.widget.BaseAdapter() {
        public int getCount() { return visibleItems.size(); }
        public Object getItem(int position) { return visibleItems.get(position); }
        public long getItemId(int position) { return visibleItems.get(position); }
        public View getView(int position, View recycled, ViewGroup parent) {
            int i = visibleItems.get(position);
            LinearLayout card = new LinearLayout(MainActivity.this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackgroundResource(basket.q[i] > 0 ? R.drawable.bg_counter_control : R.drawable.bg_counter_card);
            card.setPadding(dp(12),dp(10),dp(12),dp(10));
            TextView title = label(Basket.name[i],16,R.color.text_dark);
            title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            card.addView(title);
            card.addView(label(Basket.ml[i],13,R.color.icon_gray));
            int left = basket.stock[i] - basket.q[i];
            TextView price = label("₹" + Basket.price[i] + (basket.q[i]>0 ? "   × " + basket.q[i] : "   +"),18,R.color.drawer_active_green);
            price.setPadding(0,dp(6),0,dp(2));
            card.addView(price);
            card.addView(label(left == 0 ? "Sold out" : Basket.sku[i]+" · "+left+" left",12,left<4?R.color.error_red:R.color.icon_gray));
            card.setAlpha(left==0 ? .68f : 1f);
            return card;
        }
    };
    private TextView label(String text, int size, int color) {
        TextView v=new TextView(this);
        v.setText(text); v.setTextSize(size); v.setTextColor(getColor(color));
        return v;
    }
    private void mountMenu() {
        menu = new android.widget.GridView(this);
        menu.setHorizontalSpacing(dp(8)); menu.setVerticalSpacing(dp(8));
        menu.setPadding(0,0,0,dp(10)); menu.setClipToPadding(false);
        menu.setAdapter(products);
        menu.setOnItemClickListener((p,v,n,id) -> changeItem((int)id,1));
        menu.setOnItemLongClickListener((p,v,n,id) -> {
            int i=(int)id;
            EditText input = new EditText(this);
            input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
            input.setText(String.valueOf(basket.q[i])); input.setSelectAllOnFocus(true);
            android.app.AlertDialog d=new android.app.AlertDialog.Builder(this)
                .setTitle(Basket.name[i]).setMessage("Quantity in cart · 0 to "+basket.stock[i])
                .setView(input).setNegativeButton("Cancel",null).setPositiveButton("Set quantity",null).show();
            d.getButton(-1).setOnClickListener(b -> {
                try {
                    int target=Integer.parseInt(input.getText().toString());
                    if (target>=0 && target<=basket.stock[i]) {
                        changeItem(i,target-basket.q[i]); d.dismiss(); return;
                    }
                } catch (NumberFormatException ignored) {}
                input.setError("Enter 0 to "+basket.stock[i]);
            });
            return true;
        });
        ((ViewGroup)itemsContainer).addView(menu,0,new android.widget.FrameLayout.LayoutParams(-1,-1));
        lines=new LinearLayout(this); lines.setOrientation(LinearLayout.VERTICAL);
        ((ViewGroup)(isTablet ? tabletTicketItemRow : ticketItemRow).getParent()).addView(lines,0);
        isGridLayout=true;
        if(!isTablet) {
            salesCatDiscounts.setText("Snacks");
            salesCatDiscounts.setOnClickListener(v->selectPhoneSalesCategory("Snacks"));
            salesCatFavorites.setText("In cart");
            salesCatFavorites.setOnClickListener(v->selectPhoneSalesCategory("In cart"));
        } else {
            catOptDiscounts.setText("Snacks");
            catOptDiscounts.setOnClickListener(v->selectTabletCategory("Snacks"));
        }
    }
    private void changeItem(int i,int delta) {
        if(!basket.change(i,delta)) {
            Toast.makeText(this,"Only "+basket.stock[i]+" available",Toast.LENGTH_SHORT).show();
            return;
        }
        updateTicketUI();
    }
    private void drawCart() {
        lines.removeAllViews();
        if(basket.count()==0) lines.addView(label("   Add a product to start",14,R.color.icon_gray));
        for(int i=0;i<basket.q.length;i++) {
            if(basket.q[i]==0) continue;
            final int index=i;
            LinearLayout line=new LinearLayout(this);
            line.setOrientation(LinearLayout.VERTICAL);
            line.setPadding(dp(12),dp(10),dp(12),dp(6));
            line.addView(label(Basket.name[i]+"  ·  ₹"+basket.q[i]*Basket.price[i],16,R.color.text_dark));
            LinearLayout controls=new LinearLayout(this);
            for(int delta:new int[]{-1,0,1}) {
                TextView b=label(delta==0?String.valueOf(basket.q[i]):delta<0?"−":"+",17,R.color.drawer_active_green);
                b.setGravity(Gravity.CENTER);
                if(delta!=0) {
                    b.setBackgroundResource(R.drawable.bg_counter_control);
                    b.setContentDescription((delta<0?"Remove one ":"Add one ")+Basket.name[i]);
                    b.setOnClickListener(v->changeItem(index,delta));
                }
                controls.addView(b,new LinearLayout.LayoutParams(0,dp(48),1));
            }
            line.addView(controls); lines.addView(line);
        }
    }

    private String blackTeaComment = "";
    private boolean isGridLayout = false;
    private boolean pendingGridLayout = false;
    private int printerModelIdx = 0;
    private boolean taxIncluded = true;

    // Split payment state
    private int splitLegsCount = 2;
    private final List<String> splitLegMethods = new ArrayList<>();
    private final List<Double> splitLegAmounts = new ArrayList<>();
    private final List<Boolean> splitLegConfirmed = new ArrayList<>();
    private EditText tabletSalesSearch;
    private String lastDemoTender = "Cash";

    // Top bar / Sales views
    private View statusBarSpacer;
    private View topBar;
    private TextView tvTitle;
    private View ticketBadge;
    private TextView tvTicketCount;
    private View salesToolbarActions;
    private View chargeBannerWrap;
    private View btnCharge;
    private TextView tvChargeLabel;
    private TextView tvChargeAmount;
    private View salesFilterTopDiv;
    private View salesFilterBar;
    private TextView tvAllItemsFilter;
    private View salesFilterMidDiv;
    private View salesFilterBotDiv;
    private View itemsContainer;
    private View rowBlackTea;
    private TextView tvBlackTeaName;
    private TextView tvBlackTeaPrice;
    private View tileBlackTeaGrid;

    // Overlays
    private View screenAddItem;
    private EditText etAddItemQty;
    private EditText etAddItemComment;

    private View screenTicketDetail;
    private TextView tvDetailTicketCount;
    private View ticketItemRow;
    private TextView tvDetailItemComment;
    private View ticketItemDivider;
    private TextView tvDetailItemQty;
    private TextView tvDetailItemTotal;
    private TextView tvDetailTotal;
    private View btnDetailCharge;
    private TextView tvDetailChargeLabel;
    private TextView tvDetailChargeAmount;

    private View screenAddCustomer;
    private EditText etCustSearch;
    private View btnCustSearchClear;

    private View screenCreateCustomer;
    private EditText etCustName;
    private View lineCustName;
    private TextView tvNameError;
    private TextView btnCreateCustSave;
    private TextView tvSelectedCountry;
    private View countryDropdownOverlay;

    private View screenPayment;
    private TextView tvPaymentDue;
    private EditText etCashReceived;

    private View screenSplitPayment;
    private TextView tvSplitRemaining;
    private TextView tvSplitCount;
    private TextView btnSplitMinus;
    private TextView btnSplitDone;
    private LinearLayout splitRowsContainer;

    private View screenPaymentDone;
    private TextView tvDoneTotalPaid;
    private View doneDivider;
    private View doneChangeCol;
    private TextView tvDoneChange;
    private EditText etReceiptEmail;

    private View screenPrinters;
    private View screenCreatePrinter;
    private TextView tvPrinterModel;

    private View screenTaxes;
    private View screenCreateTax;
    private TextView tvTaxType;

    private View screenGeneral;
    private View generalStatusSpacer;
    private TextView tvGenLayoutValue;

    private View screenItemLayout;
    private ImageView ivPreviewGrid;
    private ImageView ivPreviewList;
    private ImageView ivRadioGrid;
    private ImageView ivRadioList;

    private View ticketMenuOverlay;
    private View ticketMenuCard;
    private ImageView ivMenuClearTicket;
    private TextView tvMenuClearTicket;

    private View dialogClearTicketOverlay;
    private View dialogDeleteItemOverlay;

    private View[] screens;
    private View[] drawerRows;
    private ImageView[] drawerIcons;
    private TextView[] drawerLabels;

    // Tablet / Big-screen (w600dp) split-pane views
    private boolean isTablet = false;
    private View tabletCatalogHeader;
    private ImageView ivTabletAllDrop;
    private ImageView btnTabletSearch;
    private View tabletPaneDivider;
    private View tabletRightPane;
    private View tabletHeaderDiv;
    private TextView tvTabletTicketTitle;
    private ImageView btnTabletAddCustomer;
    private ImageView btnTabletMore;
    private View tabletTicketItemRow;
    private View tabletTicketItemDivider;
    private TextView tvTabletItemName;
    private TextView tvTabletItemQty;
    private TextView tvTabletItemTotal;
    private TextView tvTabletItemComment;
    private TextView tvTabletTotalLabel;
    private TextView tvTabletTotal;
    private TextView btnTabletCharge;
    private View tabletBottomTabs;
    private View indicatorPage1;
    private TextView tvTabPage1;
    private View indicatorAllItems;
    private ImageView ivTabAllItems;

    // Tablet PAGE 1 grid, setup mode & popups
    private boolean tabletOnPage1 = false;
    private boolean tabletSetupMode = false;
    private boolean page1HasBlackTea = true;
    private String page1Name = "PAGE 1";
    private String selectedTabletCategory = "All items";
    private TextView tvTabletAllItems;
    private LinearLayout tabletPageGridHost;
    private View tabletGridTooltip;
    private View tabletSetupBottomTabs;
    private TextView tvSetupPageName;
    private ImageView ivSetupPageDrop;
    private View tabletSetupRightPane;
    private View tabletCategoryPopupOverlay;
    private View tabletCategoryPopupCard;
    private TextView catOptAllItems;
    private TextView catOptDiscounts;
    private TextView catOptBeverages;
    private View pageOptionsPopupOverlay;
    private ImageView ivPageMoveRight;
    private TextView tvPageMoveRight;
    private ImageView ivPageMoveLeft;
    private TextView tvPageMoveLeft;
    private ImageView ivPageDelete;
    private TextView tvPageDelete;

    // Categories, Items list, Receipts & Refund UI-only models & views
    private static final int[] CATEGORY_COLORS = {
            0xFFE0E0E0, 0xFFF44336, 0xFFE91E63, 0xFFFF9800,
            0xFFCDDC39, 0xFF4CAF50, 0xFF2196F3, 0xFF9C27B0
    };

    private static final class CategoryEntry {
        String name;
        int color;
        int itemCount;

        CategoryEntry(String name, int color, int itemCount) {
            this.name = name;
            this.color = color;
            this.itemCount = itemCount;
        }
    }

    private static final class ReceiptEntry {
        final String number;
        final String dateHeader;
        final String time;
        final String timestamp;
        final String method;
        final int qty;
        final double unitPrice;

        ReceiptEntry(String number, String dateHeader, String time, String timestamp, String method, int qty, double unitPrice) {
            this.number = number;
            this.dateHeader = dateHeader;
            this.time = time;
            this.timestamp = timestamp;
            this.method = method;
            this.qty = qty;
            this.unitPrice = unitPrice;
        }

        double total() {
            return qty * unitPrice;
        }
    }

    private final List<CategoryEntry> categories = new ArrayList<>();
    private int editingCategoryIdx = -1;
    private int selectedSwatchColor = CATEGORY_COLORS[1];
    private int tabletItemsTab = 0;

    private final List<ReceiptEntry> receipts = new ArrayList<>();
    private int selectedReceiptIdx = 0;
    private int refundSourceQty = 0;
    private int refundTargetQty = 0;

    private View screenCategories;
    private View screenItemsList;
    private LinearLayout categoriesListContainer;
    private View screenEditCategory;
    private TextView tvEditCatTitle;
    private EditText etEditCatName;
    private LinearLayout catSwatchContainer;
    private View btnDeleteCategory;

    private View tabletItemsPaneItems;
    private View tabletItemsPaneCategories;
    private View tabletItemsPanePlaceholder;
    private TextView tvTabletItemsRightTitle;
    private ImageView ivTabletItemsRightDrop;
    private View[] tabletItemsRows;
    private ImageView[] tabletItemsIcons;
    private TextView[] tabletItemsLabels;

    private LinearLayout receiptsListContainer;
    private EditText etTabletReceiptSearch;
    private TextView tvReceiptDetailHeaderNum;
    private TextView tvReceiptCardBigTotal;
    private TextView tvReceiptCardItemMeta;
    private TextView tvReceiptCardItemTotal;
    private TextView tvReceiptCardTotal;
    private TextView tvReceiptCardMethod;
    private TextView tvReceiptCardPaid;
    private TextView tvReceiptCardTimestamp;
    private TextView tvReceiptCardNumber;

    private View screenRefund;
    private TextView tvRefundSourceTitle;
    private LinearLayout refundSourceItemsHost;
    private TextView tvRefundSourceTotal;
    private LinearLayout refundTargetItemsHost;
    private TextView tvRefundTargetTotal;
    private TextView btnRefundConfirm;
    private ImageView ivPhoneRefundCheck;
    private TextView tvPhoneRefundQty;
    private TextView tvPhoneRefundItemAmt;

    // Phone Receipts & Receipt Detail
    private LinearLayout phoneReceiptsListContainer;
    private EditText etPhoneReceiptSearch;
    private View btnPhoneReceiptSearchClear;
    private View screenReceiptDetail;
    private TextView tvPhoneReceiptDetailNum;
    private TextView tvPhoneReceiptBigTotal;
    private TextView tvPhoneReceiptItemMeta;
    private TextView tvPhoneReceiptItemTotal;
    private TextView tvPhoneReceiptTotal;
    private TextView tvPhoneReceiptMethod;
    private TextView tvPhoneReceiptPaid;
    private TextView tvPhoneReceiptTimestamp;
    private TextView tvPhoneReceiptFooterNum;
    private View receiptMenuOverlay;
    private View receiptMenuCard;

    // Home Screen inline search & category dropdown (phone)
    private View salesSearchBar;
    private EditText etSalesSearch;
    private TextView tvSalesEmptySearch;
    private View salesCategoryPopupOverlay;
    private View salesCategoryPopupCard;
    private String selectedPhoneSalesCategory = "All items";
    private TextView salesCatAllItems;
    private TextView salesCatFavorites;
    private TextView salesCatDiscounts;
    private TextView salesCatBeverages;

    // Items list category filter dropdown & search
    private View itemsListNormalBar;
    private View itemsListSearchBar;
    private EditText etItemsListSearch;
    private TextView tvItemsListTitle;
    private View rowCatalogBlackTea;
    private View itemsFilterPopupOverlay;
    private LinearLayout itemsFilterPopupCard;
    private String selectedItemsFilter = "All items";

    // Create / Edit item screen
    private static final int[] ITEM_SHAPE_RES = {
            R.drawable.ic_shape_square,
            R.drawable.ic_shape_circle,
            R.drawable.ic_shape_star,
            R.drawable.ic_shape_octagon
    };
    private View screenEditItem;
    private TextView tvEditItemTitle;
    private EditText etItemName;
    private TextView tvItemCategory;
    private ImageView ivSoldEach;
    private ImageView ivSoldWeight;
    private EditText etItemPrice;
    private EditText etItemCost;
    private EditText etItemSku;
    private EditText etItemBarcode;
    private ImageView ivRepColorShape;
    private ImageView ivRepImage;
    private View itemColorShapeSection;
    private LinearLayout itemSwatchContainer;
    private LinearLayout itemShapeRow;
    private View itemImageSection;
    private View itemImagePreviewWrap;
    private View btnDeleteItem;
    private View divDeleteItem;
    private boolean itemSoldByEach = true;
    private boolean itemRepColorShape = true;
    private int itemSelectedColor = CATEGORY_COLORS[0];
    private int itemSelectedShape = 0;
    private int itemCatIdx = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        if(savedInstanceState!=null && savedInstanceState.containsKey("cart")) {
            System.arraycopy(savedInstanceState.getIntArray("cart"),0,basket.q,0,basket.q.length);
            System.arraycopy(savedInstanceState.getIntArray("stock"),0,basket.stock,0,basket.stock.length);
            basket.last=savedInstanceState.getInt("last");
        }
        seedUiModels();
        bindViews();
        applyInsets();
        styleLearnMoreLinks();
        populateCountryList();
        renderCategoriesList();
        if (isTablet) {
            selectTabletItemsTab(0);
            renderTabletReceiptsList("");
            updateTabletReceiptCard();
        } else {
            renderPhoneReceiptsList("");
        }
        wireEvents();
        mountMenu();
        wireCounterControls();
        wirePaymentControls();

        showScreen(SCREEN_SALES);
        updateTicketUI();
        applyLayoutMode();
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putIntArray("cart",basket.q.clone());
        out.putIntArray("stock",basket.stock.clone());
        out.putInt("last",basket.last);
        if(screenPaymentDone.getVisibility()==View.VISIBLE) {
            int[] stock=basket.stock.clone();
            for(int i=0;i<stock.length;i++)stock[i]-=basket.q[i];
            out.putIntArray("stock",stock);
            out.putIntArray("cart",new int[stock.length]);
        }
    }

    private void bindViews() {
        drawerScrim = findViewById(R.id.drawerScrim);
        drawerPanel = findViewById(R.id.drawerPanel);

        statusBarSpacer = findViewById(R.id.statusBarSpacer);
        topBar = findViewById(R.id.topBar);
        tvTitle = findViewById(R.id.tvTitle);
        ticketBadge = findViewById(R.id.ticketBadge);
        tvTicketCount = findViewById(R.id.tvTicketCount);
        salesToolbarActions = findViewById(R.id.salesToolbarActions);
        chargeBannerWrap = findViewById(R.id.chargeBannerWrap);
        btnCharge = findViewById(R.id.btnCharge);
        tvChargeLabel = findViewById(R.id.tvChargeLabel);
        tvChargeAmount = findViewById(R.id.tvChargeAmount);
        salesFilterTopDiv = findViewById(R.id.salesFilterTopDiv);
        salesFilterBar = findViewById(R.id.salesFilterBar);
        tvAllItemsFilter = findViewById(R.id.tvAllItemsFilter);
        salesFilterMidDiv = findViewById(R.id.salesFilterMidDiv);
        salesFilterBotDiv = findViewById(R.id.salesFilterBotDiv);
        itemsContainer = findViewById(R.id.itemsContainer);
        rowBlackTea = findViewById(R.id.rowBlackTea);
        tvBlackTeaName = findViewById(R.id.tvBlackTeaName);
        tvBlackTeaPrice = findViewById(R.id.tvBlackTeaPrice);
        tileBlackTeaGrid = findViewById(R.id.tileBlackTeaGrid);

        screenAddItem = findViewById(R.id.screenAddItem);
        etAddItemQty = findViewById(R.id.etAddItemQty);
        etAddItemComment = findViewById(R.id.etAddItemComment);

        screenTicketDetail = findViewById(R.id.screenTicketDetail);
        tvDetailTicketCount = findViewById(R.id.tvDetailTicketCount);
        ticketItemRow = findViewById(R.id.ticketItemRow);
        tvDetailItemComment = findViewById(R.id.tvDetailItemComment);
        ticketItemDivider = findViewById(R.id.ticketItemDivider);
        tvDetailItemQty = findViewById(R.id.tvDetailItemQty);
        tvDetailItemTotal = findViewById(R.id.tvDetailItemTotal);
        tvDetailTotal = findViewById(R.id.tvDetailTotal);
        btnDetailCharge = findViewById(R.id.btnDetailCharge);
        tvDetailChargeLabel = findViewById(R.id.tvDetailChargeLabel);
        tvDetailChargeAmount = findViewById(R.id.tvDetailChargeAmount);

        screenAddCustomer = findViewById(R.id.screenAddCustomer);
        etCustSearch = findViewById(R.id.etCustSearch);
        btnCustSearchClear = findViewById(R.id.btnCustSearchClear);

        screenCreateCustomer = findViewById(R.id.screenCreateCustomer);
        etCustName = findViewById(R.id.etCustName);
        lineCustName = findViewById(R.id.lineCustName);
        tvNameError = findViewById(R.id.tvNameError);
        btnCreateCustSave = findViewById(R.id.btnCreateCustSave);
        tvSelectedCountry = findViewById(R.id.tvSelectedCountry);
        countryDropdownOverlay = findViewById(R.id.countryDropdownOverlay);

        screenPayment = findViewById(R.id.screenPayment);
        tvPaymentDue = findViewById(R.id.tvPaymentDue);
        etCashReceived = findViewById(R.id.etCashReceived);

        screenSplitPayment = findViewById(R.id.screenSplitPayment);
        tvSplitRemaining = findViewById(R.id.tvSplitRemaining);
        tvSplitCount = findViewById(R.id.tvSplitCount);
        btnSplitMinus = findViewById(R.id.btnSplitMinus);
        btnSplitDone = findViewById(R.id.btnSplitDone);
        splitRowsContainer = findViewById(R.id.splitRowsContainer);

        screenPaymentDone = findViewById(R.id.screenPaymentDone);
        tvDoneTotalPaid = findViewById(R.id.tvDoneTotalPaid);
        doneDivider = findViewById(R.id.doneDivider);
        doneChangeCol = findViewById(R.id.doneChangeCol);
        tvDoneChange = findViewById(R.id.tvDoneChange);
        etReceiptEmail = findViewById(R.id.etReceiptEmail);

        screenPrinters = findViewById(R.id.screenPrinters);
        screenCreatePrinter = findViewById(R.id.screenCreatePrinter);
        tvPrinterModel = findViewById(R.id.tvPrinterModel);

        screenTaxes = findViewById(R.id.screenTaxes);
        screenCreateTax = findViewById(R.id.screenCreateTax);
        tvTaxType = findViewById(R.id.tvTaxType);

        screenGeneral = findViewById(R.id.screenGeneral);
        generalStatusSpacer = findViewById(R.id.generalStatusSpacer);
        tvGenLayoutValue = findViewById(R.id.tvGenLayoutValue);

        screenItemLayout = findViewById(R.id.screenItemLayout);
        ivPreviewGrid = findViewById(R.id.ivPreviewGrid);
        ivPreviewList = findViewById(R.id.ivPreviewList);
        ivRadioGrid = findViewById(R.id.ivRadioGrid);
        ivRadioList = findViewById(R.id.ivRadioList);

        ticketMenuOverlay = findViewById(R.id.ticketMenuOverlay);
        ticketMenuCard = findViewById(R.id.ticketMenuCard);
        ivMenuClearTicket = findViewById(R.id.ivMenuClearTicket);
        tvMenuClearTicket = findViewById(R.id.tvMenuClearTicket);

        dialogClearTicketOverlay = findViewById(R.id.dialogClearTicketOverlay);
        dialogDeleteItemOverlay = findViewById(R.id.dialogDeleteItemOverlay);

        screens = new View[]{
                findViewById(R.id.screenSales),
                findViewById(R.id.screenReceipts),
                findViewById(R.id.screenItems),
                findViewById(R.id.screenSettings),
                findViewById(R.id.screenSupport)
        };
        drawerRows = new View[]{
                findViewById(R.id.drawerItemSales),
                findViewById(R.id.drawerItemReceipts),
                findViewById(R.id.drawerItemItems),
                findViewById(R.id.drawerItemSettings),
                findViewById(R.id.drawerItemSupport)
        };
        drawerIcons = new ImageView[]{
                findViewById(R.id.ivDrawerSales),
                findViewById(R.id.ivDrawerReceipts),
                findViewById(R.id.ivDrawerItems),
                findViewById(R.id.ivDrawerSettings),
                findViewById(R.id.ivDrawerSupport)
        };
        drawerLabels = new TextView[]{
                findViewById(R.id.tvDrawerSales),
                findViewById(R.id.tvDrawerReceipts),
                findViewById(R.id.tvDrawerItems),
                findViewById(R.id.tvDrawerSettings),
                findViewById(R.id.tvDrawerSupport)
        };

        tabletRightPane = findViewById(R.id.tabletRightPane);
        isTablet = (tabletRightPane != null);
        if (isTablet) {
            tabletCatalogHeader = findViewById(R.id.tabletCatalogHeader);
            ivTabletAllDrop = findViewById(R.id.ivTabletAllDrop);
            btnTabletSearch = findViewById(R.id.btnTabletSearch);
            tabletPaneDivider = findViewById(R.id.tabletPaneDivider);
            tabletHeaderDiv = findViewById(R.id.tabletHeaderDiv);
            tvTabletTicketTitle = findViewById(R.id.tvTabletTicketTitle);
            btnTabletAddCustomer = findViewById(R.id.btnTabletAddCustomer);
            btnTabletMore = findViewById(R.id.btnTabletMore);
            tabletTicketItemRow = findViewById(R.id.tabletTicketItemRow);
            tabletTicketItemDivider = findViewById(R.id.tabletTicketItemDivider);
            tvTabletItemName = findViewById(R.id.tvTabletItemName);
            tvTabletItemQty = findViewById(R.id.tvTabletItemQty);
            tvTabletItemTotal = findViewById(R.id.tvTabletItemTotal);
            tvTabletItemComment = findViewById(R.id.tvTabletItemComment);
            tvTabletTotalLabel = findViewById(R.id.tvTabletTotalLabel);
            tvTabletTotal = findViewById(R.id.tvTabletTotal);
            btnTabletCharge = findViewById(R.id.btnTabletCharge);
            tabletBottomTabs = findViewById(R.id.tabletBottomTabs);
            indicatorPage1 = findViewById(R.id.indicatorPage1);
            tvTabPage1 = findViewById(R.id.tvTabPage1);
            indicatorAllItems = findViewById(R.id.indicatorAllItems);
            ivTabAllItems = findViewById(R.id.ivTabAllItems);

            // Tint white icons in green toolbar & green active tab icon
            ivTabletAllDrop.setColorFilter(Color.WHITE);
            btnTabletSearch.setColorFilter(Color.WHITE);
            btnTabletAddCustomer.setColorFilter(getColor(R.color.icon_gray));
            btnTabletMore.setColorFilter(getColor(R.color.icon_gray));
            ivTabAllItems.setColorFilter(getColor(R.color.drawer_active_green));

            tvTabletAllItems = findViewById(R.id.tvTabletAllItems);
            tabletPageGridHost = findViewById(R.id.tabletPageGridHost);
            tabletGridTooltip = findViewById(R.id.tabletGridTooltip);
            tabletSetupBottomTabs = findViewById(R.id.tabletSetupBottomTabs);
            tvSetupPageName = findViewById(R.id.tvSetupPageName);
            ivSetupPageDrop = findViewById(R.id.ivSetupPageDrop);
            tabletSetupRightPane = findViewById(R.id.tabletSetupRightPane);
            tabletCategoryPopupOverlay = findViewById(R.id.tabletCategoryPopupOverlay);
            tabletCategoryPopupCard = findViewById(R.id.tabletCategoryPopupCard);
            catOptAllItems = findViewById(R.id.catOptAllItems);
            catOptDiscounts = findViewById(R.id.catOptDiscounts);
            catOptBeverages = findViewById(R.id.catOptBeverages);
            pageOptionsPopupOverlay = findViewById(R.id.pageOptionsPopupOverlay);
            ivPageMoveRight = findViewById(R.id.ivPageMoveRight);
            tvPageMoveRight = findViewById(R.id.tvPageMoveRight);
            ivPageMoveLeft = findViewById(R.id.ivPageMoveLeft);
            tvPageMoveLeft = findViewById(R.id.tvPageMoveLeft);
            ivPageDelete = findViewById(R.id.ivPageDelete);
            tvPageDelete = findViewById(R.id.tvPageDelete);

            ivSetupPageDrop.setColorFilter(getColor(R.color.drawer_active_green));
            ivPageMoveRight.setColorFilter(getColor(R.color.disabled_gray));
            ivPageMoveLeft.setColorFilter(getColor(R.color.disabled_gray));
            ivPageDelete.setColorFilter(getColor(R.color.disabled_gray));

            tabletItemsPaneItems = findViewById(R.id.tabletItemsPaneItems);
            tabletItemsPaneCategories = findViewById(R.id.tabletItemsPaneCategories);
            tabletItemsPanePlaceholder = findViewById(R.id.tabletItemsPanePlaceholder);
            tvTabletItemsRightTitle = findViewById(R.id.tvTabletItemsRightTitle);
            ivTabletItemsRightDrop = findViewById(R.id.ivTabletItemsRightDrop);
            ivTabletItemsRightDrop.setColorFilter(Color.WHITE);
            ((ImageView) findViewById(R.id.btnTabletItemsSearch)).setColorFilter(Color.WHITE);

            tabletItemsRows = new View[]{
                    findViewById(R.id.itemsRowItems),
                    findViewById(R.id.itemsRowCategories),
                    findViewById(R.id.itemsRowModifiers),
                    findViewById(R.id.itemsRowDiscounts)
            };
            tabletItemsIcons = new ImageView[]{
                    findViewById(R.id.ivItemsTabItems),
                    findViewById(R.id.ivItemsTabCategories),
                    findViewById(R.id.ivItemsTabModifiers),
                    findViewById(R.id.ivItemsTabDiscounts)
            };
            tabletItemsLabels = new TextView[]{
                    findViewById(R.id.tvItemsTabItems),
                    findViewById(R.id.tvItemsTabCategories),
                    findViewById(R.id.tvItemsTabModifiers),
                    findViewById(R.id.tvItemsTabDiscounts)
            };

            receiptsListContainer = findViewById(R.id.receiptsListContainer);
            etTabletReceiptSearch = findViewById(R.id.etTabletReceiptSearch);
            tvReceiptDetailHeaderNum = findViewById(R.id.tvReceiptDetailHeaderNum);
            tvReceiptCardBigTotal = findViewById(R.id.tvReceiptCardBigTotal);
            tvReceiptCardItemMeta = findViewById(R.id.tvReceiptCardItemMeta);
            tvReceiptCardItemTotal = findViewById(R.id.tvReceiptCardItemTotal);
            tvReceiptCardTotal = findViewById(R.id.tvReceiptCardTotal);
            tvReceiptCardMethod = findViewById(R.id.tvReceiptCardMethod);
            tvReceiptCardPaid = findViewById(R.id.tvReceiptCardPaid);
            tvReceiptCardTimestamp = findViewById(R.id.tvReceiptCardTimestamp);
            tvReceiptCardNumber = findViewById(R.id.tvReceiptCardNumber);
        }

        // Shared phone/tablet overlays
        screenCategories = findViewById(R.id.screenCategories);
        screenItemsList = findViewById(R.id.screenItemsList);
        categoriesListContainer = findViewById(R.id.categoriesListContainer);
        if (!isTablet) {
            ((ImageView) findViewById(R.id.btnCategoriesSearch)).setColorFilter(Color.WHITE);
            ((ImageView) findViewById(R.id.ivItemsListDrop)).setColorFilter(Color.WHITE);
            ((ImageView) findViewById(R.id.btnItemsListSearch)).setColorFilter(Color.WHITE);
        }

        screenEditCategory = findViewById(R.id.screenEditCategory);
        tvEditCatTitle = findViewById(R.id.tvEditCatTitle);
        etEditCatName = findViewById(R.id.etEditCatName);
        catSwatchContainer = findViewById(R.id.catSwatchContainer);
        btnDeleteCategory = findViewById(R.id.btnDeleteCategory);

        screenRefund = findViewById(R.id.screenRefund);
        tvRefundSourceTitle = findViewById(R.id.tvRefundSourceTitle);
        refundSourceItemsHost = findViewById(R.id.refundSourceItemsHost);
        tvRefundSourceTotal = findViewById(R.id.tvRefundSourceTotal);
        refundTargetItemsHost = findViewById(R.id.refundTargetItemsHost);
        tvRefundTargetTotal = findViewById(R.id.tvRefundTargetTotal);
        btnRefundConfirm = findViewById(R.id.btnRefundConfirm);
        ivPhoneRefundCheck = findViewById(R.id.ivPhoneRefundCheck);
        tvPhoneRefundQty = findViewById(R.id.tvPhoneRefundQty);
        tvPhoneRefundItemAmt = findViewById(R.id.tvPhoneRefundItemAmt);

        // Phone Receipts & Receipt Detail
        phoneReceiptsListContainer = findViewById(R.id.phoneReceiptsListContainer);
        etPhoneReceiptSearch = findViewById(R.id.etPhoneReceiptSearch);
        btnPhoneReceiptSearchClear = findViewById(R.id.btnPhoneReceiptSearchClear);
        screenReceiptDetail = findViewById(R.id.screenReceiptDetail);
        tvPhoneReceiptDetailNum = findViewById(R.id.tvPhoneReceiptDetailNum);
        tvPhoneReceiptBigTotal = findViewById(R.id.tvPhoneReceiptBigTotal);
        tvPhoneReceiptItemMeta = findViewById(R.id.tvPhoneReceiptItemMeta);
        tvPhoneReceiptItemTotal = findViewById(R.id.tvPhoneReceiptItemTotal);
        tvPhoneReceiptTotal = findViewById(R.id.tvPhoneReceiptTotal);
        tvPhoneReceiptMethod = findViewById(R.id.tvPhoneReceiptMethod);
        tvPhoneReceiptPaid = findViewById(R.id.tvPhoneReceiptPaid);
        tvPhoneReceiptTimestamp = findViewById(R.id.tvPhoneReceiptTimestamp);
        tvPhoneReceiptFooterNum = findViewById(R.id.tvPhoneReceiptFooterNum);
        receiptMenuOverlay = findViewById(R.id.receiptMenuOverlay);
        receiptMenuCard = findViewById(R.id.receiptMenuCard);

        // Phone Home Screen inline search & category dropdown
        salesSearchBar = findViewById(R.id.salesSearchBar);
        etSalesSearch = findViewById(R.id.etSalesSearch);
        tvSalesEmptySearch = findViewById(R.id.tvSalesEmptySearch);
        salesCategoryPopupOverlay = findViewById(R.id.salesCategoryPopupOverlay);
        salesCategoryPopupCard = findViewById(R.id.salesCategoryPopupCard);
        salesCatAllItems = findViewById(R.id.salesCatAllItems);
        salesCatFavorites = findViewById(R.id.salesCatFavorites);
        salesCatDiscounts = findViewById(R.id.salesCatDiscounts);
        salesCatBeverages = findViewById(R.id.salesCatBeverages);

        // Items list category filter dropdown & search
        itemsListNormalBar = findViewById(R.id.itemsListNormalBar);
        itemsListSearchBar = findViewById(R.id.itemsListSearchBar);
        etItemsListSearch = findViewById(R.id.etItemsListSearch);
        tvItemsListTitle = findViewById(R.id.tvItemsListTitle);
        rowCatalogBlackTea = findViewById(R.id.rowCatalogBlackTea);
        itemsFilterPopupOverlay = findViewById(R.id.itemsFilterPopupOverlay);
        itemsFilterPopupCard = findViewById(R.id.itemsFilterPopupCard);

        // Create / Edit Item screen
        screenEditItem = findViewById(R.id.screenEditItem);
        tvEditItemTitle = findViewById(R.id.tvEditItemTitle);
        etItemName = findViewById(R.id.etItemName);
        tvItemCategory = findViewById(R.id.tvItemCategory);
        ivSoldEach = findViewById(R.id.ivSoldEach);
        ivSoldWeight = findViewById(R.id.ivSoldWeight);
        etItemPrice = findViewById(R.id.etItemPrice);
        etItemCost = findViewById(R.id.etItemCost);
        etItemSku = findViewById(R.id.etItemSku);
        etItemBarcode = findViewById(R.id.etItemBarcode);
        ivRepColorShape = findViewById(R.id.ivRepColorShape);
        ivRepImage = findViewById(R.id.ivRepImage);
        itemColorShapeSection = findViewById(R.id.itemColorShapeSection);
        itemSwatchContainer = findViewById(R.id.itemSwatchContainer);
        itemShapeRow = findViewById(R.id.itemShapeRow);
        itemImageSection = findViewById(R.id.itemImageSection);
        itemImagePreviewWrap = findViewById(R.id.itemImagePreviewWrap);
        btnDeleteItem = findViewById(R.id.btnDeleteItem);
        divDeleteItem = findViewById(R.id.divDeleteItem);
    }

    private void applyInsets() {
        final View root = findViewById(R.id.rootLayout);
        final View[] topSpacers = {
                statusBarSpacer,
                findViewById(R.id.drawerStatusSpacer),
                findViewById(R.id.ticketStatusSpacer),
                findViewById(R.id.addCustStatusSpacer),
                findViewById(R.id.createCustStatusSpacer),
                findViewById(R.id.paymentStatusSpacer),
                findViewById(R.id.splitStatusSpacer),
                findViewById(R.id.doneStatusSpacer),
                findViewById(R.id.printersStatusSpacer),
                findViewById(R.id.createPrinterStatusSpacer),
                findViewById(R.id.taxesStatusSpacer),
                findViewById(R.id.createTaxStatusSpacer),
                generalStatusSpacer,
                findViewById(R.id.itemLayoutStatusSpacer),
                findViewById(R.id.categoriesStatusSpacer),
                findViewById(R.id.itemsListStatusSpacer),
                findViewById(R.id.editCatStatusSpacer),
                findViewById(R.id.refundStatusSpacer),
                findViewById(R.id.receiptDetailStatusSpacer),
                findViewById(R.id.editItemStatusSpacer),
                findViewById(R.id.addItemStatusSpacer)
        };

        root.setOnApplyWindowInsetsListener((v, insets) -> {
            int top, bottom, left, right;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                android.graphics.Insets sys = insets.getInsets(WindowInsets.Type.systemBars());
                top = sys.top;
                bottom = sys.bottom;
                left = sys.left;
                right = sys.right;
            } else {
                top = insets.getSystemWindowInsetTop();
                bottom = insets.getSystemWindowInsetBottom();
                left = insets.getSystemWindowInsetLeft();
                right = insets.getSystemWindowInsetRight();
            }

            for (View spacer : topSpacers) {
                if (spacer == null) continue;
                ViewGroup.LayoutParams sp = spacer.getLayoutParams();
                sp.height = top;
                spacer.setLayoutParams(sp);
            }

            ViewGroup.MarginLayoutParams mp = (ViewGroup.MarginLayoutParams) ticketMenuCard.getLayoutParams();
            mp.topMargin = top + dp(4);
            ticketMenuCard.setLayoutParams(mp);

            if (receiptMenuCard != null) {
                ViewGroup.MarginLayoutParams rmp = (ViewGroup.MarginLayoutParams) receiptMenuCard.getLayoutParams();
                rmp.topMargin = top + dp(4);
                receiptMenuCard.setLayoutParams(rmp);
            }
            if (itemsFilterPopupCard != null) {
                ViewGroup.MarginLayoutParams ifp = (ViewGroup.MarginLayoutParams) itemsFilterPopupCard.getLayoutParams();
                ifp.topMargin = top + dp(4);
                itemsFilterPopupCard.setLayoutParams(ifp);
            }
            if (salesCategoryPopupCard != null) {
                ViewGroup.MarginLayoutParams scp = (ViewGroup.MarginLayoutParams) salesCategoryPopupCard.getLayoutParams();
                scp.topMargin = top + dp(120);
                salesCategoryPopupCard.setLayoutParams(scp);
            }

            countryDropdownOverlay.setPadding(0, top, 0, 0);
            if (isTablet && tabletCategoryPopupCard != null) {
                ViewGroup.MarginLayoutParams cmp = (ViewGroup.MarginLayoutParams) tabletCategoryPopupCard.getLayoutParams();
                cmp.topMargin = top + dp(4);
                tabletCategoryPopupCard.setLayoutParams(cmp);
            }

            v.setPadding(left, 0, right, bottom);
            return insets;
        });
    }

    private void styleLearnMoreLinks() {
        applyLearnMore(findViewById(R.id.tvPrintersSub), "Here you can connect your receipt printer. Learn more");
        applyLearnMore(findViewById(R.id.tvTaxesSub), "Taxes can be applied to specific items and are calculated at the time of sale. Learn more");
    }

    private void applyLearnMore(TextView tv, String text) {
        SpannableString ss = new SpannableString(text);
        int start = text.indexOf("Learn more");
        if (start >= 0) {
            int end = start + "Learn more".length();
            ss.setSpan(new ForegroundColorSpan(getColor(R.color.link_blue)), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            ss.setSpan(new UnderlineSpan(), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        tv.setText(ss);
    }

    private void wireEvents() {
        // Drawer controls
        findViewById(R.id.btnMenu).setOnClickListener(v -> openDrawer());
        drawerScrim.setOnClickListener(v -> closeDrawer());
        for (int i = 0; i < drawerRows.length; i++) {
            final int index = i;
            drawerRows[i].setOnClickListener(v -> {
                showScreen(index);
                closeDrawer();
            });
        }
        findViewById(R.id.drawerItemBackOffice).setOnClickListener(v -> closeDrawer());
        findViewById(R.id.drawerItemApps).setOnClickListener(v -> closeDrawer());

        // Sales screen item taps (List + Grid)
        View.OnClickListener addTea = v -> {
            changeItem(0,1);
            updateTicketUI();
        };
        rowBlackTea.setOnClickListener(addTea);
        tileBlackTeaGrid.setOnClickListener(addTea);
        View.OnLongClickListener openAddItemLongClick = v -> {
            openAddItemScreen();
            return true;
        };
        rowBlackTea.setOnLongClickListener(openAddItemLongClick);
        tileBlackTeaGrid.setOnLongClickListener(openAddItemLongClick);

        // Long-press Add Item overlay controls
        if (isTablet) {
            screenAddItem.setOnClickListener(v -> closeAddItemScreen());
        }
        findViewById(R.id.btnAddItemClose).setOnClickListener(v -> closeAddItemScreen());
        findViewById(R.id.btnAddItemQtyMinus).setOnClickListener(v -> {
            int qty = parseAddItemQty();
            if (qty > 1) {
                etAddItemQty.setText(String.valueOf(qty - 1));
                etAddItemQty.setSelection(etAddItemQty.getText().length());
            }
        });
        findViewById(R.id.btnAddItemQtyPlus).setOnClickListener(v -> {
            int qty = parseAddItemQty();
            if (qty < 9999) {
                etAddItemQty.setText(String.valueOf(qty + 1));
                etAddItemQty.setSelection(etAddItemQty.getText().length());
            }
        });
        findViewById(R.id.btnAddItemConfirm).setOnClickListener(v -> {
            int qty = parseAddItemQty();
            basket.change(0,qty);
            String comment = etAddItemComment.getText().toString().trim();
            if (!comment.isEmpty()) {
                blackTeaComment = comment;
            }
            updateTicketUI();
            closeAddItemScreen();
        });

        // Sales toolbar Ticket badge / title -> open Ticket detail (phone only)
        View.OnClickListener openDetail = v -> {
            if (!isTablet && currentScreen == SCREEN_SALES) {
                updateTicketUI();
                screenTicketDetail.setVisibility(View.VISIBLE);
            }
        };
        if (ticketBadge != null) ticketBadge.setOnClickListener(openDetail);
        if (tvTitle != null) tvTitle.setOnClickListener(openDetail);

        // CHARGE buttons -> open Payment screen
        View.OnClickListener openPayment = v -> {
            if (basket.count() <= 0) return;
            hideKeyboard();
            double total = (double) basket.total();
            tvPaymentDue.setText(fmtMoney(total));
            etCashReceived.setText(String.format(Locale.US, "%.2f", total));
            refreshCashFeedback();
            screenPayment.setVisibility(View.VISIBLE);
        };
        if (btnCharge != null) btnCharge.setOnClickListener(openPayment);
        if (btnTabletCharge != null) btnTabletCharge.setOnClickListener(openPayment);
        if (btnDetailCharge != null) btnDetailCharge.setOnClickListener(openPayment);

        // Ticket detail controls
        findViewById(R.id.btnTicketBack).setOnClickListener(v -> {
            hideKeyboard();
            ticketMenuOverlay.setVisibility(View.GONE);
            screenTicketDetail.setVisibility(View.GONE);
        });
        findViewById(R.id.btnDetailAddCustomer).setOnClickListener(v -> openAddCustomer());
        findViewById(R.id.btnDetailMore).setOnClickListener(v -> openTicketMenu());

        // Sales toolbar actions (phone) & right-pane Ticket actions (tablet)
        View btnAddCustPhone = findViewById(R.id.btnAddCustomer);
        View btnMorePhone = findViewById(R.id.btnMore);
        if (btnAddCustPhone != null) btnAddCustPhone.setOnClickListener(v -> openAddCustomer());
        if (btnMorePhone != null) btnMorePhone.setOnClickListener(v -> openTicketMenu());
        if (isTablet) {
            btnTabletAddCustomer.setOnClickListener(v -> openAddCustomer());
            btnTabletMore.setOnClickListener(v -> openTicketMenu());
            View tabPage1 = findViewById(R.id.tabPage1);
            View tabAllItemsIcon = findViewById(R.id.tabAllItemsIcon);
            if (tabPage1 != null) tabPage1.setOnClickListener(v -> selectTabletBottomTab(true));
            if (tabAllItemsIcon != null) tabAllItemsIcon.setOnClickListener(v -> selectTabletBottomTab(false));

            // All items dropdown trigger (only when NOT on PAGE 1 / setup mode)
            View.OnClickListener openCatPopup = v -> {
                if (!tabletOnPage1 && !tabletSetupMode) {
                    refreshCategoryPopupHighlight();
                    tabletCategoryPopupOverlay.setVisibility(View.VISIBLE);
                }
            };
            tvTabletAllItems.setOnClickListener(openCatPopup);
            ivTabletAllDrop.setOnClickListener(openCatPopup);

            tabletCategoryPopupOverlay.setOnClickListener(v -> tabletCategoryPopupOverlay.setVisibility(View.GONE));
            catOptAllItems.setOnClickListener(v -> selectTabletCategory("All items"));
            catOptDiscounts.setOnClickListener(v -> selectTabletCategory("Discounts"));
            catOptBeverages.setOnClickListener(v -> selectTabletCategory("Beverages"));

            // Setup mode controls
            findViewById(R.id.btnSetupDone).setOnClickListener(v -> exitTabletSetupMode());
            findViewById(R.id.tabSetupPage1).setOnClickListener(v -> pageOptionsPopupOverlay.setVisibility(View.VISIBLE));
            findViewById(R.id.tabAddPage).setOnClickListener(v ->
                    Toast.makeText(this, "Added new page", Toast.LENGTH_SHORT).show());

            // Page options popup
            pageOptionsPopupOverlay.setOnClickListener(v -> pageOptionsPopupOverlay.setVisibility(View.GONE));
            findViewById(R.id.pageOptRename).setOnClickListener(v -> {
                pageOptionsPopupOverlay.setVisibility(View.GONE);
                showRenamePageDialog();
            });
            findViewById(R.id.pageOptMoveRight).setOnClickListener(v -> pageOptionsPopupOverlay.setVisibility(View.GONE));
            findViewById(R.id.pageOptMoveLeft).setOnClickListener(v -> pageOptionsPopupOverlay.setVisibility(View.GONE));
            findViewById(R.id.pageOptDelete).setOnClickListener(v -> pageOptionsPopupOverlay.setVisibility(View.GONE));

            // Empty grid tooltip Learn more
            findViewById(R.id.btnTooltipLearnMore).setOnClickListener(v -> tabletGridTooltip.setVisibility(View.GONE));
            tabletGridTooltip.setOnClickListener(v -> tabletGridTooltip.setVisibility(View.GONE));

            renderTabletPageGrid();
        }

        // Overflow popup menu
        ticketMenuOverlay.setOnClickListener(v -> ticketMenuOverlay.setVisibility(View.GONE));
        findViewById(R.id.menuItemClearTicket).setOnClickListener(v -> {
            if (basket.count() > 0) {
                ticketMenuOverlay.setVisibility(View.GONE);
                dialogClearTicketOverlay.setVisibility(View.VISIBLE);
            }
        });
        findViewById(R.id.menuItemSync).setOnClickListener(v -> {
            ticketMenuOverlay.setVisibility(View.GONE);
            Toast.makeText(this, "Cloud sync is not available in this preview", Toast.LENGTH_SHORT).show();
        });

        // Clear ticket confirmation dialog
        dialogClearTicketOverlay.setOnClickListener(v -> dialogClearTicketOverlay.setVisibility(View.GONE));
        findViewById(R.id.btnClearCancel).setOnClickListener(v -> dialogClearTicketOverlay.setVisibility(View.GONE));
        findViewById(R.id.btnClearConfirm).setOnClickListener(v -> {
            basket.clear();
            blackTeaComment = "";
            updateTicketUI();
            dialogClearTicketOverlay.setVisibility(View.GONE);
        });

        // Payment screen
        findViewById(R.id.btnPaymentBack).setOnClickListener(v -> {
            hideKeyboard(etCashReceived);
            screenPayment.setVisibility(View.GONE);
        });
        findViewById(R.id.btnPaymentSplit).setOnClickListener(v -> {
            hideKeyboard(etCashReceived);
            openSplitPayment();
        });
        findViewById(R.id.btnPayCash).setOnClickListener(v -> {
            hideKeyboard(etCashReceived);
            double total = (double) basket.total();
            long due = Math.round(total * 100);
            long tendered = CheckoutRules.parsePaise(etCashReceived.getText().toString());
            if (tendered < due) { refreshCashFeedback(); return; }
            lastDemoTender = "Cash";
            showPaymentDone(total, true, (tendered - due) / 100.0);
        });
        findViewById(R.id.btnPayCard).setOnClickListener(v -> {
            confirmDemoTender("Card");
        });

        // Split payment screen
        findViewById(R.id.btnSplitBack).setOnClickListener(v -> {
            hideKeyboard();
            screenSplitPayment.setVisibility(View.GONE);
        });
        btnSplitMinus.setOnClickListener(v -> {
            if (splitLegsCount > 2) {
                splitLegsCount--;
                resetSplitAmounts();
                renderSplitRows();
            }
        });
        findViewById(R.id.btnSplitPlus).setOnClickListener(v -> {
            if (splitLegsCount < 6) {
                splitLegsCount++;
                resetSplitAmounts();
                renderSplitRows();
            }
        });
        btnSplitDone.setOnClickListener(v -> {
            hideKeyboard();
            if (remainingSplitPaise() != 0) return;
            lastDemoTender = "Split";
            double total = (double) basket.total();
            showPaymentDone(total, false, 0.0);
        });

        // Payment Done screen
        findViewById(R.id.btnSendEmail).setOnClickListener(v -> {
            hideKeyboard(etReceiptEmail);
            android.content.Intent share = new android.content.Intent(android.content.Intent.ACTION_SEND);
            share.setType("text/plain");
            share.putExtra(android.content.Intent.EXTRA_TEXT, "SwiftPOS demonstration receipt (not a tax invoice)\n" + basket.receipt() + "Total " + fmtMoney((double) basket.total()) + "\nTender: " + lastDemoTender);
            startActivity(android.content.Intent.createChooser(share, "Share demo receipt"));
        });
        findViewById(R.id.btnNewSale).setOnClickListener(v -> {
            hideKeyboard();
            basket.finish();
            if (isTablet) selectTabletCategory("All items"); else selectPhoneSalesCategory("All items");
            (isTablet ? tabletSalesSearch : etSalesSearch).setText("");
            blackTeaComment = "";
            updateTicketUI();
            screenPaymentDone.setVisibility(View.GONE);
            screenSplitPayment.setVisibility(View.GONE);
            screenPayment.setVisibility(View.GONE);
            screenTicketDetail.setVisibility(View.GONE);
        });

        // Add customer screen
        findViewById(R.id.btnAddCustClose).setOnClickListener(v -> {
            hideKeyboard(etCustSearch);
            screenAddCustomer.setVisibility(View.GONE);
        });
        findViewById(R.id.btnAddNewCustomer).setOnClickListener(v -> {
            hideKeyboard(etCustSearch);
            openCreateCustomer();
        });
        btnCustSearchClear.setOnClickListener(v -> etCustSearch.setText(""));
        etCustSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                btnCustSearchClear.setVisibility(s != null && s.length() > 0 ? View.VISIBLE : View.GONE);
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        // Create customer screen
        findViewById(R.id.btnCreateCustBack).setOnClickListener(v -> {
            hideKeyboard();
            countryDropdownOverlay.setVisibility(View.GONE);
            screenCreateCustomer.setVisibility(View.GONE);
        });
        btnCreateCustSave.setOnClickListener(v -> {
            if (etCustName.getText().toString().trim().isEmpty()) {
                setNameErrorState(true);
            } else {
                hideKeyboard();
                setNameErrorState(false);
                Toast.makeText(this, "Customer saved", Toast.LENGTH_SHORT).show();
                screenCreateCustomer.setVisibility(View.GONE);
            }
        });
        etCustName.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (s != null && !s.toString().trim().isEmpty()) setNameErrorState(false);
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        findViewById(R.id.rowCountryPicker).setOnClickListener(v -> {
            hideKeyboard();
            countryDropdownOverlay.setVisibility(View.VISIBLE);
        });
        countryDropdownOverlay.setOnClickListener(v -> countryDropdownOverlay.setVisibility(View.GONE));

        // Settings rows
        findViewById(R.id.rowSettingsPrinters).setOnClickListener(v -> screenPrinters.setVisibility(View.VISIBLE));
        findViewById(R.id.rowSettingsTaxes).setOnClickListener(v -> screenTaxes.setVisibility(View.VISIBLE));
        findViewById(R.id.rowSettingsGeneral).setOnClickListener(v -> {
            updateGeneralSubtitles();
            screenGeneral.setVisibility(View.VISIBLE);
        });

        // Printers & Create printer
        findViewById(R.id.btnPrintersBack).setOnClickListener(v -> screenPrinters.setVisibility(View.GONE));
        findViewById(R.id.fabAddPrinter).setOnClickListener(v -> screenCreatePrinter.setVisibility(View.VISIBLE));
        findViewById(R.id.btnCreatePrinterBack).setOnClickListener(v -> {
            hideKeyboard();
            screenCreatePrinter.setVisibility(View.GONE);
        });
        findViewById(R.id.btnCreatePrinterSave).setOnClickListener(v -> {
            hideKeyboard();
            Toast.makeText(this, "Printer saved", Toast.LENGTH_SHORT).show();
            screenCreatePrinter.setVisibility(View.GONE);
        });
        findViewById(R.id.rowPrinterModel).setOnClickListener(v -> {
            hideKeyboard();
            printerModelIdx = (printerModelIdx + 1) % PRINTER_MODELS.length;
            tvPrinterModel.setText(PRINTER_MODELS[printerModelIdx]);
        });
        findViewById(R.id.btnPrintTest).setOnClickListener(v ->
                Toast.makeText(this, "Printing test receipt…", Toast.LENGTH_SHORT).show());

        // Taxes & Create tax
        findViewById(R.id.btnTaxesBack).setOnClickListener(v -> screenTaxes.setVisibility(View.GONE));
        findViewById(R.id.fabAddTax).setOnClickListener(v -> screenCreateTax.setVisibility(View.VISIBLE));
        findViewById(R.id.btnCreateTaxBack).setOnClickListener(v -> {
            hideKeyboard();
            screenCreateTax.setVisibility(View.GONE);
        });
        findViewById(R.id.btnCreateTaxSave).setOnClickListener(v -> {
            hideKeyboard();
            Toast.makeText(this, "Tax saved", Toast.LENGTH_SHORT).show();
            screenCreateTax.setVisibility(View.GONE);
        });
        findViewById(R.id.rowTaxType).setOnClickListener(v -> {
            hideKeyboard();
            taxIncluded = !taxIncluded;
            tvTaxType.setText(taxIncluded ? "Included in the price" : "Added to the price");
        });
        findViewById(R.id.btnApplyToItems).setOnClickListener(v ->
                Toast.makeText(this, "Applied to items", Toast.LENGTH_SHORT).show());

        // General screen
        findViewById(R.id.btnGeneralBack).setOnClickListener(v -> screenGeneral.setVisibility(View.GONE));

        // Home screen item layout screen
        findViewById(R.id.rowItemLayout).setOnClickListener(v -> {
            pendingGridLayout = isGridLayout;
            refreshLayoutPickerUI();
            screenItemLayout.setVisibility(View.VISIBLE);
        });
        findViewById(R.id.btnItemLayoutClose).setOnClickListener(v -> screenItemLayout.setVisibility(View.GONE));
        findViewById(R.id.optLayoutGrid).setOnClickListener(v -> {
            pendingGridLayout = true;
            refreshLayoutPickerUI();
        });
        findViewById(R.id.optLayoutList).setOnClickListener(v -> {
            pendingGridLayout = false;
            refreshLayoutPickerUI();
        });
        findViewById(R.id.btnItemLayoutSave).setOnClickListener(v -> {
            isGridLayout = pendingGridLayout;
            applyLayoutMode();
            updateGeneralSubtitles();
            screenItemLayout.setVisibility(View.GONE);
        });

        // Items, Categories, Receipts, Refund, Search & Edit Item
        if (isTablet) {
            findViewById(R.id.btnItemsMenu).setOnClickListener(v -> openDrawer());
            findViewById(R.id.btnReceiptsMenu).setOnClickListener(v -> openDrawer());
            for (int i = 0; i < tabletItemsRows.length; i++) {
                final int tab = i;
                tabletItemsRows[i].setOnClickListener(v -> selectTabletItemsTab(tab));
            }
            findViewById(R.id.fabTabletItems).setOnClickListener(v -> {
                if (tabletItemsTab == 1) {
                    openEditCategory(-1);
                } else {
                    openEditItem(false);
                }
            });
            View.OnClickListener openTabletItemsFilter = v -> {
                if (tabletItemsTab == 0) openItemsFilterPopup();
            };
            tvTabletItemsRightTitle.setOnClickListener(openTabletItemsFilter);
            ivTabletItemsRightDrop.setOnClickListener(openTabletItemsFilter);

            findViewById(R.id.btnReceiptRefund).setOnClickListener(v -> openRefundScreen());
            findViewById(R.id.btnReceiptMore).setOnClickListener(v ->
                    receiptMenuOverlay.setVisibility(View.VISIBLE));
            etTabletReceiptSearch.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                    renderTabletReceiptsList(s == null ? "" : s.toString());
                }
                @Override public void afterTextChanged(Editable s) {}
            });
        } else {
            // Phone Home Screen inline search (hyzytq.png, i8ezgk.png, tdt7g1.png)
            findViewById(R.id.btnSearch).setOnClickListener(v -> openPhoneSalesSearch());
            findViewById(R.id.btnSalesSearchClear).setOnClickListener(v -> closePhoneSalesSearch());
            etSalesSearch.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                    applyPhoneSalesSearchFilter(s == null ? "" : s.toString());
                }
                @Override public void afterTextChanged(Editable s) {}
            });

            // Phone Home Screen category dropdown (3dy3bf.png)
            findViewById(R.id.categorySelector).setOnClickListener(v -> {
                refreshSalesCategoryPopupHighlight();
                salesCategoryPopupOverlay.setVisibility(View.VISIBLE);
            });
            salesCategoryPopupOverlay.setOnClickListener(v -> salesCategoryPopupOverlay.setVisibility(View.GONE));
            salesCatAllItems.setOnClickListener(v -> selectPhoneSalesCategory("All items"));
            salesCatFavorites.setOnClickListener(v -> selectPhoneSalesCategory("Favorites"));
            salesCatDiscounts.setOnClickListener(v -> selectPhoneSalesCategory("Discounts"));
            salesCatBeverages.setOnClickListener(v -> selectPhoneSalesCategory("Beverages"));

            // Phone Receipts search & detail (tpj807.png, g9727w.png, 2ec8ie.png)
            btnPhoneReceiptSearchClear.setOnClickListener(v -> etPhoneReceiptSearch.setText(""));
            etPhoneReceiptSearch.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                    String q = s == null ? "" : s.toString();
                    btnPhoneReceiptSearchClear.setVisibility(q.isEmpty() ? View.GONE : View.VISIBLE);
                    renderPhoneReceiptsList(q);
                }
                @Override public void afterTextChanged(Editable s) {}
            });
            findViewById(R.id.btnReceiptDetailBack).setOnClickListener(v -> {
                hideKeyboard();
                receiptMenuOverlay.setVisibility(View.GONE);
                screenRefund.setVisibility(View.GONE);
                screenReceiptDetail.setVisibility(View.GONE);
            });
            findViewById(R.id.btnPhoneReceiptRefund).setOnClickListener(v -> {
                hideKeyboard();
                receiptMenuOverlay.setVisibility(View.GONE);
                openRefundScreen();
            });
            findViewById(R.id.btnPhoneReceiptMore).setOnClickListener(v ->
                    receiptMenuOverlay.setVisibility(View.VISIBLE));

            // Phone Refund checkbox row (x6pim4.png)
            findViewById(R.id.phoneRefundItemRow).setOnClickListener(v -> {
                if (receipts.isEmpty()) return;
                ReceiptEntry r = receipts.get(selectedReceiptIdx);
                refundTargetQty = (refundTargetQty > 0) ? 0 : r.qty;
                refundSourceQty = r.qty - refundTargetQty;
                renderPhoneRefundState();
            });

            // Phone Items, Categories & Items list search/filter (d7ynxc.png, he5w00.png)
            findViewById(R.id.itemsRowItems).setOnClickListener(v -> screenItemsList.setVisibility(View.VISIBLE));
            findViewById(R.id.itemsRowCategories).setOnClickListener(v -> {
                renderCategoriesList();
                screenCategories.setVisibility(View.VISIBLE);
            });
            findViewById(R.id.btnCategoriesBack).setOnClickListener(v -> {
                hideKeyboard();
                screenCategories.setVisibility(View.GONE);
            });
            findViewById(R.id.fabAddCategory).setOnClickListener(v -> openEditCategory(-1));
            findViewById(R.id.btnItemsListBack).setOnClickListener(v -> {
                itemsFilterPopupOverlay.setVisibility(View.GONE);
                closeItemsListSearch();
                screenItemsList.setVisibility(View.GONE);
            });
            findViewById(R.id.itemsListFilterBtn).setOnClickListener(v -> openItemsFilterPopup());
            findViewById(R.id.btnItemsListSearch).setOnClickListener(v -> {
                itemsListNormalBar.setVisibility(View.GONE);
                itemsListSearchBar.setVisibility(View.VISIBLE);
                etItemsListSearch.setText("");
                etItemsListSearch.requestFocus();
                showKeyboard(etItemsListSearch);
            });
            findViewById(R.id.btnItemsListSearchBack).setOnClickListener(v -> closeItemsListSearch());
            etItemsListSearch.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                    applyItemsListFilter(s == null ? "" : s.toString());
                }
                @Override public void afterTextChanged(Editable s) {}
            });
            findViewById(R.id.fabAddItem).setOnClickListener(v -> openEditItem(false));
        }

        // Shared row -> Edit item, Filter popup, Receipt overflow menu
        rowCatalogBlackTea.setOnClickListener(v -> openEditItem(true));
        itemsFilterPopupOverlay.setOnClickListener(v -> itemsFilterPopupOverlay.setVisibility(View.GONE));
        receiptMenuOverlay.setOnClickListener(v -> receiptMenuOverlay.setVisibility(View.GONE));
        findViewById(R.id.menuItemEmailReceipt).setOnClickListener(v -> {
            receiptMenuOverlay.setVisibility(View.GONE);
            Toast.makeText(this, "Email receipt sent", Toast.LENGTH_SHORT).show();
        });

        // Edit category controls
        findViewById(R.id.btnEditCatBack).setOnClickListener(v -> {
            hideKeyboard();
            screenEditCategory.setVisibility(View.GONE);
        });
        findViewById(R.id.btnEditCatSave).setOnClickListener(v -> saveCategory());
        findViewById(R.id.btnCatAssignItems).setOnClickListener(v ->
                Toast.makeText(this, "Assign items", Toast.LENGTH_SHORT).show());
        findViewById(R.id.btnCatCreateItem).setOnClickListener(v -> openEditItem(false));
        btnDeleteCategory.setOnClickListener(v -> deleteCurrentCategory());

        // Create / Edit Item controls (afs6l9.png, 48lwgp.png, xoas3o.png, 4uzdq7.png)
        findViewById(R.id.btnEditItemBack).setOnClickListener(v -> {
            hideKeyboard();
            screenEditItem.setVisibility(View.GONE);
        });
        findViewById(R.id.btnEditItemSave).setOnClickListener(v -> {
            String name = etItemName.getText().toString().trim();
            if (name.isEmpty()) {
                Toast.makeText(this, "Enter item name", Toast.LENGTH_SHORT).show();
                return;
            }
            hideKeyboard();
            Toast.makeText(this, "Item saved", Toast.LENGTH_SHORT).show();
            screenEditItem.setVisibility(View.GONE);
        });
        findViewById(R.id.rowItemCategory).setOnClickListener(v -> {
            int total = 1 + categories.size();
            itemCatIdx = (itemCatIdx + 1) % total;
            tvItemCategory.setText(itemCatIdx == 0 ? "No category" : categories.get(itemCatIdx - 1).name);
        });
        findViewById(R.id.optSoldEach).setOnClickListener(v -> {
            itemSoldByEach = true;
            refreshItemRadios();
        });
        findViewById(R.id.optSoldWeight).setOnClickListener(v -> {
            itemSoldByEach = false;
            refreshItemRadios();
        });
        findViewById(R.id.optRepColorShape).setOnClickListener(v -> {
            itemRepColorShape = true;
            refreshItemRadios();
        });
        findViewById(R.id.optRepImage).setOnClickListener(v -> {
            itemRepColorShape = false;
            refreshItemRadios();
        });
        findViewById(R.id.btnRemoveItemPhoto).setOnClickListener(v -> itemImagePreviewWrap.setVisibility(View.GONE));
        findViewById(R.id.btnChoosePhoto).setOnClickListener(v -> {
            itemImagePreviewWrap.setVisibility(View.VISIBLE);
            Toast.makeText(this, "Choose photo", Toast.LENGTH_SHORT).show();
        });
        findViewById(R.id.btnTakePhoto).setOnClickListener(v -> {
            itemImagePreviewWrap.setVisibility(View.VISIBLE);
            Toast.makeText(this, "Take photo", Toast.LENGTH_SHORT).show();
        });
        btnDeleteItem.setOnClickListener(v -> {
            hideKeyboard();
            dialogDeleteItemOverlay.setVisibility(View.VISIBLE);
        });
        dialogDeleteItemOverlay.setOnClickListener(v -> dialogDeleteItemOverlay.setVisibility(View.GONE));
        findViewById(R.id.btnDeleteItemCancel).setOnClickListener(v -> dialogDeleteItemOverlay.setVisibility(View.GONE));
        findViewById(R.id.btnDeleteItemConfirm).setOnClickListener(v -> {
            dialogDeleteItemOverlay.setVisibility(View.GONE);
            screenEditItem.setVisibility(View.GONE);
            Toast.makeText(this, "Item deleted", Toast.LENGTH_SHORT).show();
        });

        // Refund screen controls
        findViewById(R.id.btnRefundBack).setOnClickListener(v -> screenRefund.setVisibility(View.GONE));
        btnRefundConfirm.setOnClickListener(v -> {
            if (refundTargetQty <= 0) return;
            ReceiptEntry r = receipts.get(selectedReceiptIdx);
            double amt = refundTargetQty * r.unitPrice;
            Toast.makeText(this, "Refunded " + fmtMoney(amt), Toast.LENGTH_SHORT).show();
            screenRefund.setVisibility(View.GONE);
        });
    }

    private void openSplitPayment() {
        splitLegsCount = 2;
        resetSplitAmounts();
        renderSplitRows();
        screenSplitPayment.setVisibility(View.VISIBLE);
    }

    private void resetSplitAmounts() {
        splitLegMethods.clear();
        splitLegAmounts.clear();
        splitLegConfirmed.clear();
        double total = (double) basket.total();
        double part = Math.round((total / splitLegsCount) * 100.0) / 100.0;
        double assigned = 0;
        for (int i = 0; i < splitLegsCount; i++) {
            splitLegMethods.add("Cash");
            double amt = (i == splitLegsCount - 1) ? Math.max(0, total - assigned) : part;
            splitLegAmounts.add(amt);
            splitLegConfirmed.add(false);
            assigned += amt;
        }
    }

    private void renderSplitRows() {
        double total = (double) basket.total();
        tvSplitCount.setText(String.valueOf(splitLegsCount));
        tvSplitRemaining.setText("Remaining " + fmtMoney(remainingSplitPaise() / 100.0));
        btnSplitDone.setEnabled(remainingSplitPaise() == 0);
        btnSplitDone.setAlpha(remainingSplitPaise() == 0 ? 1f : 0.45f);
        btnSplitMinus.setTextColor(getColor(splitLegsCount > 2 ? R.color.icon_gray : R.color.disabled_gray));
        splitRowsContainer.removeAllViews();

        for (int i = 0; i < splitLegsCount; i++) {
            final int idx = i;
            LinearLayout wrap = new LinearLayout(this);
            wrap.setOrientation(LinearLayout.VERTICAL);
            wrap.setPadding(dp(12), dp(14), dp(16), dp(14));

            // Row 1: Trash + Method dropdown
            LinearLayout methodRow = new LinearLayout(this);
            methodRow.setOrientation(LinearLayout.HORIZONTAL);
            methodRow.setGravity(Gravity.CENTER_VERTICAL);

            ImageView trash = new ImageView(this);
            trash.setImageResource(R.drawable.ic_trash);
            trash.setPadding(dp(6), dp(6), dp(6), dp(6));
            trash.setClickable(true);
            trash.setFocusable(true);
            trash.setForeground(getDrawable(R.drawable.fg_ripple_dark));
            trash.setOnClickListener(v -> {
                if (splitLegsCount > 2) {
                    splitLegsCount--;
                    resetSplitAmounts();
                    renderSplitRows();
                }
            });
            methodRow.addView(trash, new LinearLayout.LayoutParams(dp(36), dp(36)));

            LinearLayout dropCol = new LinearLayout(this);
            dropCol.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams dcp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
            dcp.leftMargin = dp(14);
            dcp.rightMargin = dp(12);

            LinearLayout dropInner = new LinearLayout(this);
            dropInner.setOrientation(LinearLayout.HORIZONTAL);
            dropInner.setGravity(Gravity.CENTER_VERTICAL);
            dropInner.setClickable(true);
            dropInner.setFocusable(true);
            dropInner.setForeground(getDrawable(R.drawable.fg_ripple_dark));
            final TextView tvMethod = new TextView(this);
            tvMethod.setText(splitLegMethods.get(idx));
            tvMethod.setTextColor(getColor(R.color.text_dark));
            tvMethod.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
            dropInner.addView(tvMethod, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            ImageView arr = new ImageView(this);
            arr.setImageResource(R.drawable.ic_arrow_drop_down);
            dropInner.addView(arr, new LinearLayout.LayoutParams(dp(20), dp(20)));
            dropInner.setOnClickListener(v -> {
                if (splitLegConfirmed.get(idx)) return;
                String current = splitLegMethods.get(idx);
                String next = "Cash".equals(current) ? "Card" : ("Card".equals(current) ? "UPI" : "Cash");
                splitLegMethods.set(idx, next);
                tvMethod.setText(next);
            });
            dropCol.addView(dropInner, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(36)));

            View mLine = new View(this);
            mLine.setBackgroundColor(getColor(R.color.input_underline));
            dropCol.addView(mLine, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
            methodRow.addView(dropCol, dcp);
            wrap.addView(methodRow);

            // Row 2: Amount + CHARGE button
            LinearLayout amtRow = new LinearLayout(this);
            amtRow.setOrientation(LinearLayout.HORIZONTAL);
            amtRow.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams arp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            arp.topMargin = dp(14);
            arp.leftMargin = dp(50);

            LinearLayout amtCol = new LinearLayout(this);
            amtCol.setOrientation(LinearLayout.VERTICAL);
            TextView tvAmt = new TextView(this);
            tvAmt.setText(fmtMoney(splitLegAmounts.get(idx)));
            tvAmt.setTextColor(getColor(R.color.text_dark));
            tvAmt.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
            tvAmt.setGravity(Gravity.CENTER_VERTICAL);
            amtCol.addView(tvAmt, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(38)));
            View aLine = new View(this);
            aLine.setBackgroundColor(getColor(R.color.input_underline));
            amtCol.addView(aLine, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
            amtRow.addView(amtCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

            TextView chargeBtn = new TextView(this);
            chargeBtn.setText(splitLegConfirmed.get(idx) ? "Confirmed" : "Confirm");
            chargeBtn.setTextColor(Color.WHITE);
            chargeBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
            chargeBtn.setGravity(Gravity.CENTER);
            chargeBtn.setBackgroundResource(R.drawable.bg_charge_btn);
            chargeBtn.setEnabled(!splitLegConfirmed.get(idx));
            chargeBtn.setAlpha(splitLegConfirmed.get(idx) ? 0.55f : 1f);
            chargeBtn.setOnClickListener(v -> {
                splitLegConfirmed.set(idx, true);
                renderSplitRows();
            });
            LinearLayout.LayoutParams cbp = new LinearLayout.LayoutParams(dp(102), dp(48));
            cbp.leftMargin = dp(16);
            amtRow.addView(chargeBtn, cbp);
            wrap.addView(amtRow, arp);

            splitRowsContainer.addView(wrap);

            View div = new View(this);
            div.setBackgroundColor(getColor(R.color.divider_gray));
            LinearLayout.LayoutParams dpv = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1));
            dpv.leftMargin = dp(16);
            dpv.rightMargin = dp(16);
            splitRowsContainer.addView(div, dpv);
        }
    }

    private void showPaymentDone(double totalPaid, boolean isCash, double change) {
        tvDoneTotalPaid.setText(fmtMoney(totalPaid));
        etReceiptEmail.setText("");
        if (isCash) {
            doneDivider.setVisibility(View.VISIBLE);
            doneChangeCol.setVisibility(View.VISIBLE);
            tvDoneChange.setText(fmtMoney(change));
        } else {
            doneDivider.setVisibility(View.GONE);
            doneChangeCol.setVisibility(View.GONE);
        }
        screenPaymentDone.setVisibility(View.VISIBLE);
    }

    private void updateGeneralSubtitles() {
        tvGenLayoutValue.setText(isGridLayout ? "Grid" : "List");
    }

    private void selectTabletBottomTab(boolean page1Active) {
        if (!isTablet) return;
        tabletOnPage1 = page1Active;
        if(menu!=null)menu.setVisibility(page1Active?View.GONE:View.VISIBLE);
        View searchField = findViewById(R.id.tabletSearchField);
        if (searchField != null) searchField.setVisibility(page1Active ? View.GONE : View.VISIBLE);
        TextView empty = findViewById(R.id.tvTabletEmptySearch);
        if (empty != null) empty.setVisibility(View.GONE);
        int green = getColor(R.color.drawer_active_green);
        int gray = getColor(R.color.icon_gray);
        indicatorPage1.setBackgroundColor(page1Active ? green : Color.TRANSPARENT);
        tvTabPage1.setTextColor(page1Active ? green : gray);
        indicatorAllItems.setBackgroundColor(page1Active ? Color.TRANSPARENT : green);
        ivTabAllItems.setColorFilter(page1Active ? gray : green);

        if (page1Active) {
            tvTabletAllItems.setText(page1Name);
            ivTabletAllDrop.setVisibility(View.GONE);
            rowBlackTea.setVisibility(View.GONE);
            tileBlackTeaGrid.setVisibility(View.GONE);
            tabletPageGridHost.setVisibility(View.VISIBLE);
            renderTabletPageGrid();
            tabletGridTooltip.setVisibility(page1HasBlackTea ? View.GONE : View.VISIBLE);
        } else {
            tabletSetupMode = false;
            tabletGridTooltip.setVisibility(View.GONE);
            tabletPageGridHost.setVisibility(View.GONE);
            tvTabletAllItems.setText(selectedTabletCategory);
            ivTabletAllDrop.setVisibility(View.VISIBLE);
            btnTabletSearch.setVisibility(View.VISIBLE);
            applyLayoutMode();
        }
    }

    private void renderTabletPageGrid() {
        if (!isTablet || tabletPageGridHost == null) return;
        tabletPageGridHost.removeAllViews();
        int rows = 4;
        int cols = 5;
        int gap = dp(6);

        for (int r = 0; r < rows; r++) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
            if (r > 0) rp.topMargin = gap;

            for (int c = 0; c < cols; c++) {
                final int slot = r * cols + c;
                android.widget.FrameLayout cell = new android.widget.FrameLayout(this);
                cell.setClickable(true);
                cell.setFocusable(true);
                cell.setForeground(getDrawable(R.drawable.fg_ripple_dark));
                LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
                if (c > 0) cp.leftMargin = gap;

                if (slot == 0 && page1HasBlackTea) {
                    cell.setBackgroundColor(Color.WHITE);
                    ImageView iv = new ImageView(this);
                    iv.setImageResource(R.drawable.img_black_tea);
                    iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                    iv.setPadding(dp(4), dp(4), dp(4), dp(4));
                    cell.addView(iv, new android.widget.FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

                    TextView label = new TextView(this);
                    label.setText(R.string.sample_item_name);
                    label.setTextColor(Color.WHITE);
                    label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
                    label.setGravity(Gravity.CENTER);
                    label.setBackgroundColor(getColor(R.color.grid_scrim));
                    android.widget.FrameLayout.LayoutParams lp = new android.widget.FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, dp(36));
                    lp.gravity = Gravity.BOTTOM;
                    cell.addView(label, lp);

                    if (tabletSetupMode) {
                        TextView removeBtn = new TextView(this);
                        removeBtn.setText("×");
                        removeBtn.setTextColor(getColor(R.color.icon_gray));
                        removeBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
                        removeBtn.setGravity(Gravity.CENTER);
                        removeBtn.setBackgroundResource(R.drawable.bg_tile_remove);
                        removeBtn.setClickable(true);
                        removeBtn.setFocusable(true);
                        removeBtn.setForeground(getDrawable(R.drawable.fg_ripple_dark));
                        android.widget.FrameLayout.LayoutParams xlp = new android.widget.FrameLayout.LayoutParams(dp(22), dp(22));
                        xlp.gravity = Gravity.TOP | Gravity.START;
                        xlp.setMargins(dp(4), dp(4), 0, 0);
                        removeBtn.setOnClickListener(v -> {
                            page1HasBlackTea = false;
                            renderTabletPageGrid();
                        });
                        cell.addView(removeBtn, xlp);
                    }

                    cell.setOnClickListener(v -> {
                        if (!tabletSetupMode) {
                            changeItem(0,1);
                            updateTicketUI();
                        }
                    });
                } else {
                    cell.setBackgroundColor(Color.parseColor("#EFEFEF"));
                    if (tabletSetupMode) {
                        ImageView plus = new ImageView(this);
                        plus.setImageResource(R.drawable.ic_tile_plus);
                        android.widget.FrameLayout.LayoutParams plp = new android.widget.FrameLayout.LayoutParams(dp(24), dp(24));
                        plp.gravity = Gravity.CENTER;
                        cell.addView(plus, plp);
                        cell.setOnClickListener(v -> {
                            if (slot == 0 && !page1HasBlackTea) {
                                page1HasBlackTea = true;
                                renderTabletPageGrid();
                            } else {
                                Toast.makeText(this, "Tap + to assign an item", Toast.LENGTH_SHORT).show();
                            }
                        });
                    } else {
                        cell.setOnClickListener(v -> {
                            if (!page1HasBlackTea) {
                                tabletGridTooltip.setVisibility(View.VISIBLE);
                            }
                        });
                    }
                }

                cell.setOnLongClickListener(v -> {
                    if (!tabletSetupMode) {
                        enterTabletSetupMode();
                    }
                    return true;
                });

                row.addView(cell, cp);
            }
            tabletPageGridHost.addView(row, rp);
        }
    }

    private void enterTabletSetupMode() {
        if (!isTablet) return;
        tabletSetupMode = true;
        tabletOnPage1 = true;
        View searchField = findViewById(R.id.tabletSearchField);
        if (searchField != null) searchField.setVisibility(View.GONE);
        tabletGridTooltip.setVisibility(View.GONE);
        tvTabletAllItems.setText(page1Name);
        ivTabletAllDrop.setVisibility(View.GONE);
        btnTabletSearch.setVisibility(View.GONE);
        tabletBottomTabs.setVisibility(View.GONE);
        tabletSetupBottomTabs.setVisibility(View.VISIBLE);
        tvSetupPageName.setText(page1Name);
        tabletRightPane.setVisibility(View.GONE);
        tabletSetupRightPane.setVisibility(View.VISIBLE);
        renderTabletPageGrid();
    }

    private void exitTabletSetupMode() {
        if (!isTablet) return;
        tabletSetupMode = false;
        pageOptionsPopupOverlay.setVisibility(View.GONE);
        btnTabletSearch.setVisibility(View.VISIBLE);
        tabletSetupBottomTabs.setVisibility(View.GONE);
        tabletBottomTabs.setVisibility(View.VISIBLE);
        tabletSetupRightPane.setVisibility(View.GONE);
        tabletRightPane.setVisibility(View.VISIBLE);
        tvTabPage1.setText(page1Name);
        tvTabletAllItems.setText(page1Name);
        renderTabletPageGrid();
        tabletGridTooltip.setVisibility(page1HasBlackTea ? View.GONE : View.VISIBLE);
    }

    private void selectTabletCategory(String category) {
        selectedTabletCategory = category;
        tvTabletAllItems.setText(category);
        applyLayoutMode();
        tabletCategoryPopupOverlay.setVisibility(View.GONE);
    }

    private void refreshCategoryPopupHighlight() {
        int active = getColor(R.color.drawer_active_bg);
        catOptAllItems.setBackgroundColor("All items".equals(selectedTabletCategory) ? active : Color.TRANSPARENT);
        catOptDiscounts.setBackgroundColor("Snacks".equals(selectedTabletCategory) ? active : Color.TRANSPARENT);
        catOptBeverages.setBackgroundColor("Beverages".equals(selectedTabletCategory) ? active : Color.TRANSPARENT);
    }

    private void showRenamePageDialog() {
        EditText et = new EditText(this);
        et.setText(page1Name);
        et.setSelection(page1Name.length());
        et.setSingleLine(true);
        int pad = dp(20);
        LinearLayout box = new LinearLayout(this);
        box.setPadding(pad, dp(10), pad, 0);
        box.addView(et, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        new android.app.AlertDialog.Builder(this)
                .setTitle("Rename page")
                .setView(box)
                .setPositiveButton("SAVE", (d, w) -> {
                    String name = et.getText().toString().trim();
                    if (!name.isEmpty()) {
                        page1Name = name.toUpperCase(Locale.getDefault());
                        tvSetupPageName.setText(page1Name);
                        tvTabPage1.setText(page1Name);
                        tvTabletAllItems.setText(page1Name);
                    }
                })
                .setNegativeButton("CANCEL", null)
                .show();
    }

    private void refreshLayoutPickerUI() {
        ivPreviewGrid.setImageResource(pendingGridLayout ? R.drawable.preview_grid_active : R.drawable.preview_grid_inactive);
        ivPreviewList.setImageResource(pendingGridLayout ? R.drawable.preview_list_inactive : R.drawable.preview_list_active);
        ivRadioGrid.setImageResource(pendingGridLayout ? R.drawable.ic_radio_checked : R.drawable.ic_radio_unchecked);
        ivRadioList.setImageResource(pendingGridLayout ? R.drawable.ic_radio_unchecked : R.drawable.ic_radio_checked);
    }

    private void applyLayoutMode() {
        if (isTablet && tabletOnPage1) {
            rowBlackTea.setVisibility(View.GONE);
            tileBlackTeaGrid.setVisibility(View.GONE);
            tabletPageGridHost.setVisibility(View.VISIBLE);
            return;
        }
        String category = isTablet ? selectedTabletCategory : selectedPhoneSalesCategory;
        EditText search = isTablet ? tabletSalesSearch : etSalesSearch;
        String query = search == null ? "" : search.getText().toString();
        if (menu==null) return;
        menu.setVisibility(View.VISIBLE);
        menu.setNumColumns(isGridLayout ? android.widget.GridView.AUTO_FIT : 1);
        menu.setColumnWidth(dp(136));
        visibleItems.clear();
        for (int i=0;i<Basket.name.length;i++) if(basket.matches(i,query,category))visibleItems.add(i);
        products.notifyDataSetChanged();
        boolean match=!visibleItems.isEmpty();
        rowBlackTea.setVisibility(View.GONE);
        tileBlackTeaGrid.setVisibility(View.GONE);
        TextView empty = isTablet ? findViewById(R.id.tvTabletEmptySearch) : tvSalesEmptySearch;
        if (empty != null) empty.setVisibility(match ? View.GONE : View.VISIBLE);
    }

    private void populateCountryList() {
        LinearLayout container = findViewById(R.id.countryListContainer);
        container.removeAllViews();
        int textDark = getColor(R.color.text_dark);

        for (final String country : COUNTRIES) {
            TextView tv = new TextView(this);
            tv.setText(country);
            tv.setTextColor(textDark);
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
            tv.setGravity(Gravity.CENTER_VERTICAL);
            tv.setPadding(dp(18), 0, dp(18), 0);
            tv.setClickable(true);
            tv.setFocusable(true);
            tv.setForeground(getDrawable(R.drawable.fg_ripple_dark));
            tv.setLayoutParams(new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(48)));
            tv.setOnClickListener(v -> {
                tvSelectedCountry.setText(country);
                tvSelectedCountry.setTextColor(textDark);
                countryDropdownOverlay.setVisibility(View.GONE);
            });
            container.addView(tv);
        }
    }

    private void setNameErrorState(boolean hasError) {
        if (hasError) {
            etCustName.setHintTextColor(getColor(R.color.error_red));
            lineCustName.setBackgroundColor(getColor(R.color.error_red));
            tvNameError.setVisibility(View.VISIBLE);
            btnCreateCustSave.setTextColor(getColor(R.color.disabled_gray));
        } else {
            etCustName.setHintTextColor(getColor(R.color.icon_gray));
            lineCustName.setBackgroundColor(getColor(R.color.input_underline));
            tvNameError.setVisibility(View.GONE);
            btnCreateCustSave.setTextColor(getColor(R.color.drawer_active_green));
        }
    }

    private void openAddCustomer() {
        etCustSearch.setText("");
        screenAddCustomer.setVisibility(View.VISIBLE);
    }

    private void openCreateCustomer() {
        etCustName.setText("");
        setNameErrorState(false);
        countryDropdownOverlay.setVisibility(View.GONE);
        screenCreateCustomer.setVisibility(View.VISIBLE);
    }

    private void openTicketMenu() {
        boolean hasItems = basket.count() > 0;
        tvMenuClearTicket.setTextColor(getColor(hasItems ? R.color.text_dark : R.color.disabled_gray));
        ivMenuClearTicket.setColorFilter(getColor(hasItems ? R.color.icon_gray : R.color.disabled_gray));
        ticketMenuOverlay.setVisibility(View.VISIBLE);
    }

    private void openAddItemScreen() {
        etAddItemQty.setText("1");
        etAddItemQty.setSelection(1);
        etAddItemComment.setText(blackTeaComment);
        screenAddItem.setVisibility(View.VISIBLE);
    }

    private void closeAddItemScreen() {
        hideKeyboard();
        screenAddItem.setVisibility(View.GONE);
    }

    private int parseAddItemQty() {
        try {
            String raw = etAddItemQty.getText().toString().trim();
            if (raw.isEmpty()) return 1;
            int val = Integer.parseInt(raw);
            return val < 1 ? 1 : Math.min(val, 9999);
        } catch (NumberFormatException e) {
            return 1;
        }
    }

    private void hideKeyboard() {
        hideKeyboard(getCurrentFocus());
    }

    private void hideKeyboard(View target) {
        View focus = getCurrentFocus();
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            android.os.IBinder token = null;
            if (target != null && target.getWindowToken() != null) {
                token = target.getWindowToken();
            } else if (focus != null && focus.getWindowToken() != null) {
                token = focus.getWindowToken();
            } else if (getWindow() != null && getWindow().getDecorView() != null) {
                token = getWindow().getDecorView().getWindowToken();
            }
            if (token != null) {
                imm.hideSoftInputFromWindow(token, 0);
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && getWindow() != null) {
            android.view.WindowInsetsController ctrl = getWindow().getInsetsController();
            if (ctrl != null) {
                ctrl.hide(WindowInsets.Type.ime());
            }
        }
        if (target != null) target.clearFocus();
        if (focus != null) focus.clearFocus();
    }

    private void setCounterEnabled(View view, boolean available) {
        if (view == null) return;
        view.setEnabled(available);
        view.setAlpha(available ? 1f : 0.5f);
    }

    private void wireCounterControls() {
        TextView quantity = findViewById(R.id.tvCounterQuantity);
        View plus = findViewById(R.id.btnCartPlus);
        View minus = findViewById(R.id.btnCartMinus);
        View review = findViewById(R.id.btnReviewCart);
        if (plus != null) plus.setOnClickListener(v -> {
            changeItem(basket.last,1);
            updateTicketUI();
        });
        if (minus != null) minus.setOnClickListener(v -> {
            changeItem(basket.last,-1);
            if (basket.count() == 0) blackTeaComment = "";
            updateTicketUI();
        });
        View.OnClickListener openCart = v -> {
            if (basket.count() > 0 && !isTablet) {
                hideKeyboard();
                updateTicketUI();
                screenTicketDetail.setVisibility(View.VISIBLE);
            }
        };
        if (review != null) review.setOnClickListener(openCart);
        if (quantity != null && !isTablet) quantity.setOnClickListener(openCart);
        if (tvBlackTeaName != null) tvBlackTeaName.setText("Black Tea\nTEA-001");
        tabletSalesSearch = findViewById(R.id.etTabletSalesSearch);
        if (isTablet && tabletSalesSearch != null) {
            tabletSalesSearch.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence a, int b, int c, int d) {}
                @Override public void onTextChanged(CharSequence a, int b, int c, int d) { applyLayoutMode(); }
                @Override public void afterTextChanged(Editable a) {}
            });
            btnTabletSearch.setOnClickListener(v -> {
                selectTabletBottomTab(false);
                tabletSalesSearch.requestFocus();
                showKeyboard(tabletSalesSearch);
            });
            findViewById(R.id.btnTabletSearchClear).setOnClickListener(v -> {
                tabletSalesSearch.setText("");
                hideKeyboard(tabletSalesSearch);
            });
        }
        EditText search = isTablet ? tabletSalesSearch : etSalesSearch;
        if (search != null) search.setOnEditorActionListener((v, action, event) -> {
            boolean enter = event != null && event.getKeyCode() == android.view.KeyEvent.KEYCODE_ENTER
                    && event.getAction() == android.view.KeyEvent.ACTION_DOWN;
            if (action == android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH || enter) {
                if (basket.exact(search.getText().toString())>=0) {
                    // Keyboard-wedge barcode scanners may emit the SKU followed by Enter.
                    if (isTablet) { selectedTabletCategory = "All items"; tvTabletAllItems.setText(selectedTabletCategory); }
                    else { selectedPhoneSalesCategory = "All items"; tvAllItemsFilter.setText(selectedPhoneSalesCategory); }
                    changeItem(basket.exact(search.getText().toString()),1);
                    search.setText("");
                    updateTicketUI();
                    return true;
                }
                hideKeyboard(search);
                return true;
            }
            return false;
        });
    }

    private void wirePaymentControls() {
        findViewById(R.id.btnCashExact).setOnClickListener(v -> setCashTender((double) basket.total()));
        findViewById(R.id.btnCash100).setOnClickListener(v -> setCashTender(100));
        findViewById(R.id.btnCash500).setOnClickListener(v -> setCashTender(500));
        findViewById(R.id.btnPayUpi).setOnClickListener(v -> confirmDemoTender("UPI"));
        etCashReceived.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence a, int b, int c, int d) {}
            @Override public void onTextChanged(CharSequence a, int b, int c, int d) { refreshCashFeedback(); }
            @Override public void afterTextChanged(Editable a) {}
        });
    }

    private void setCashTender(double amount) {
        etCashReceived.setText(String.format(Locale.US, "%.2f", amount));
        hideKeyboard(etCashReceived);
    }

    private void refreshCashFeedback() {
        TextView feedback = findViewById(R.id.tvCashFeedback);
        View cash = findViewById(R.id.btnPayCash);
        if (feedback == null || cash == null) return;
        long due = Math.round((double) basket.total() * 100);
        long received = CheckoutRules.parsePaise(etCashReceived.getText().toString());
        boolean valid = due > 0 && received >= due;
        feedback.setText(received < 0 ? "Enter a valid cash amount" :
                valid ? "Change " + fmtMoney((received - due) / 100.0) :
                        "Cash still due " + fmtMoney((due - received) / 100.0));
        feedback.setTextColor(getColor(valid ? R.color.drawer_active_green : R.color.error_red));
        setCounterEnabled(cash, valid);
    }

    private long remainingSplitPaise() {
        long remaining = Math.round((double) basket.total() * 100);
        for (int i = 0; i < splitLegAmounts.size(); i++) {
            if (splitLegConfirmed.get(i)) remaining -= Math.round(splitLegAmounts.get(i) * 100);
        }
        return Math.max(0, remaining);
    }

    private void confirmDemoTender(String method) {
        hideKeyboard(etCashReceived);
        new android.app.AlertDialog.Builder(this)
                .setTitle("Record demo " + method + " payment?")
                .setMessage("This records a demonstration tender only. SwiftPOS does not process or verify " + method + " payments.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Confirm demo", (dialog, which) -> {
                    lastDemoTender = method;
                    showPaymentDone((double) basket.total(), false, 0);
                }).show();
    }

    private void updateTicketUI() {
        double total = (double) basket.total();
        String totalStr = fmtMoney(total);
        String qtyStr = String.valueOf(basket.count());
        if(!isTablet)((TextView)findViewById(R.id.btnReviewCart)).setText(basket.count()==0?"Review cart":"Cart ("+qtyStr+")");
        boolean hasComment = blackTeaComment != null && !blackTeaComment.isEmpty();

        if (tvTicketCount != null) tvTicketCount.setText(qtyStr);
        if (tvChargeAmount != null) tvChargeAmount.setText(totalStr);
        TextView quantity = findViewById(R.id.tvCounterQuantity);
        if (quantity != null) quantity.setText(basket.count() == 0 ? "Empty cart" : Basket.name[basket.last]+" × "+basket.q[basket.last]);
        if (btnTabletCharge != null) btnTabletCharge.setText("Pay " + totalStr);
        View minus = findViewById(R.id.btnCartMinus);
        View plus = findViewById(R.id.btnCartPlus);
        View review = findViewById(R.id.btnReviewCart);
        setCounterEnabled(minus, basket.count() > 0);
        setCounterEnabled(plus, basket.count() > 0 && basket.q[basket.last] < basket.stock[basket.last]);
        setCounterEnabled(review, basket.count() > 0);

        tvDetailTicketCount.setText(qtyStr);
        tvDetailTotal.setText(totalStr);
        tvDetailChargeAmount.setText(totalStr);

        ticketItemRow.setVisibility(View.GONE);
        ticketItemDivider.setVisibility(View.GONE);
        if(tvDetailItemComment!=null)tvDetailItemComment.setVisibility(View.GONE);
        if(isTablet){
            tabletTicketItemRow.setVisibility(View.GONE);
            tabletTicketItemDivider.setVisibility(View.GONE);
            tvTabletTotal.setText(totalStr);
        }
        if(lines!=null)drawCart();
        if(menu!=null)applyLayoutMode();
        updateChargeButtonsState();
    }

    private void updateChargeButtonsState() {
        boolean hasItems = basket.count() > 0;
        int textColor = hasItems ? Color.WHITE : getColor(R.color.charge_btn_text_disabled);

        applyChargeButtonStyle(btnCharge, hasItems);
        if (tvChargeLabel != null) tvChargeLabel.setTextColor(textColor);
        if (tvChargeAmount != null) tvChargeAmount.setTextColor(textColor);

        applyChargeButtonStyle(btnDetailCharge, hasItems);
        if (tvDetailChargeLabel != null) tvDetailChargeLabel.setTextColor(textColor);
        if (tvDetailChargeAmount != null) tvDetailChargeAmount.setTextColor(textColor);

        if (isTablet && btnTabletCharge != null) {
            applyChargeButtonStyle(btnTabletCharge, hasItems);
            btnTabletCharge.setTextColor(textColor);
        }
    }

    private void applyChargeButtonStyle(View btn, boolean hasItems) {
        if (btn == null) return;
        btn.setEnabled(hasItems);
        btn.setClickable(hasItems);
        btn.setFocusable(hasItems);
        btn.setBackgroundResource(hasItems ? R.drawable.bg_charge_btn : R.drawable.bg_charge_btn_disabled);
    }

    private String fmtMoney(double amount) {
        return String.format(Locale.US, "₹%.2f", amount);
    }

    private double parseMoney(String raw, double fallback) {
        try {
            String clean = raw.replace("₹", "").replace(",", "").trim();
            if (clean.isEmpty()) return fallback;
            return Double.parseDouble(clean);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private void seedUiModels() {
        categories.clear();
        categories.add(new CategoryEntry("Beverages", CATEGORY_COLORS[1], 1)); // Red
        categories.add(new CategoryEntry("Snacks", CATEGORY_COLORS[3], 0));    // Orange

        receipts.clear();
        receipts.add(new ReceiptEntry("#1-0005", "Wednesday, December 23, 2026", "11:51 AM", "12/23/26 11:51 AM", "Cash", 2, 12.0));
        receipts.add(new ReceiptEntry("#1-0004", "Wednesday, December 23, 2026", "11:51 AM", "12/23/26 11:51 AM", "Cash", 1, 12.0));
        receipts.add(new ReceiptEntry("#1-0003", "Wednesday, December 23, 2026", "11:50 AM", "12/23/26 11:50 AM", "Card", 2, 12.0));
        receipts.add(new ReceiptEntry("#1-0002", "Tuesday, December 22, 2026", "1:11 AM", "12/22/26 1:11 AM", "Cash", 4, 12.0));
        receipts.add(new ReceiptEntry("#1-0001", "Tuesday, December 22, 2026", "1:10 AM", "12/22/26 1:10 AM", "Cash", 3, 12.0));
    }

    private void selectTabletItemsTab(int tab) {
        if (!isTablet) return;
        tabletItemsTab = tab;
        int activeGreen = getColor(R.color.drawer_active_green);
        int activeBg = getColor(R.color.drawer_active_bg);
        int iconGray = getColor(R.color.icon_gray);
        int textDark = getColor(R.color.text_dark);

        for (int i = 0; i < tabletItemsRows.length; i++) {
            boolean active = (i == tab);
            tabletItemsRows[i].setBackgroundColor(active ? activeBg : Color.TRANSPARENT);
            tabletItemsIcons[i].setColorFilter(active ? activeGreen : iconGray);
            tabletItemsLabels[i].setTextColor(active ? activeGreen : textDark);
        }

        tabletItemsPaneItems.setVisibility(tab == 0 ? View.VISIBLE : View.GONE);
        tabletItemsPaneCategories.setVisibility(tab == 1 ? View.VISIBLE : View.GONE);
        tabletItemsPanePlaceholder.setVisibility(tab >= 2 ? View.VISIBLE : View.GONE);

        if (tab == 0) {
            tvTabletItemsRightTitle.setText(R.string.filter_all_items);
            ivTabletItemsRightDrop.setVisibility(View.VISIBLE);
        } else if (tab == 1) {
            tvTabletItemsRightTitle.setText(R.string.items_row_categories);
            ivTabletItemsRightDrop.setVisibility(View.GONE);
            renderCategoriesList();
        } else if (tab == 2) {
            tvTabletItemsRightTitle.setText(R.string.items_row_modifiers);
            ivTabletItemsRightDrop.setVisibility(View.GONE);
        } else {
            tvTabletItemsRightTitle.setText(R.string.items_row_discounts);
            ivTabletItemsRightDrop.setVisibility(View.GONE);
        }
    }

    private void renderCategoriesList() {
        if (categoriesListContainer == null) return;
        categoriesListContainer.removeAllViews();
        int textDark = getColor(R.color.text_dark);
        int subGray = getColor(R.color.icon_gray);
        int divGray = getColor(R.color.divider_gray);

        for (int i = 0; i < categories.size(); i++) {
            final int idx = i;
            CategoryEntry cat = categories.get(i);

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(16), 0, dp(16), 0);
            row.setClickable(true);
            row.setFocusable(true);
            row.setForeground(getDrawable(R.drawable.fg_ripple_dark));
            row.setOnClickListener(v -> openEditCategory(idx));

            View dot = new View(this);
            GradientDrawable circle = new GradientDrawable();
            circle.setShape(GradientDrawable.OVAL);
            circle.setColor(cat.color);
            dot.setBackground(circle);
            row.addView(dot, new LinearLayout.LayoutParams(dp(40), dp(40)));

            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            cp.leftMargin = dp(18);

            TextView tvName = new TextView(this);
            tvName.setText(cat.name);
            tvName.setTextColor(textDark);
            tvName.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
            col.addView(tvName);

            TextView tvCount = new TextView(this);
            tvCount.setText(cat.itemCount == 1 ? "1 item" : (cat.itemCount + " items"));
            tvCount.setTextColor(subGray);
            tvCount.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
            LinearLayout.LayoutParams cnp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            cnp.topMargin = dp(1);
            col.addView(tvCount, cnp);

            row.addView(col, cp);
            categoriesListContainer.addView(row, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(68)));

            View div = new View(this);
            div.setBackgroundColor(divGray);
            LinearLayout.LayoutParams dpv = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1));
            dpv.leftMargin = dp(74);
            categoriesListContainer.addView(div, dpv);
        }
    }

    private void openEditCategory(int index) {
        editingCategoryIdx = index;
        if (index >= 0 && index < categories.size()) {
            CategoryEntry cat = categories.get(index);
            tvEditCatTitle.setText("Edit category");
            etEditCatName.setText(cat.name);
            etEditCatName.setSelection(cat.name.length());
            selectedSwatchColor = cat.color;
            btnDeleteCategory.setVisibility(View.VISIBLE);
        } else {
            tvEditCatTitle.setText("Create category");
            etEditCatName.setText("");
            selectedSwatchColor = CATEGORY_COLORS[1];
            btnDeleteCategory.setVisibility(View.GONE);
        }
        renderCategorySwatches();
        screenEditCategory.setVisibility(View.VISIBLE);
    }

    private void renderCategorySwatches() {
        if (catSwatchContainer == null) return;
        catSwatchContainer.removeAllViews();
        if (isTablet) {
            // Single horizontal row of 8 swatches matching 49i9ba.png
            for (int i = 0; i < CATEGORY_COLORS.length; i++) {
                View sw = createSwatchView(CATEGORY_COLORS[i]);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(52), 1f);
                if (i > 0) lp.leftMargin = dp(12);
                catSwatchContainer.addView(sw, lp);
            }
        } else {
            // 4x2 grid matching slnubo.png
            for (int r = 0; r < 2; r++) {
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                if (r > 0) rp.topMargin = dp(12);
                for (int c = 0; c < 4; c++) {
                    View sw = createSwatchView(CATEGORY_COLORS[r * 4 + c]);
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(74), 1f);
                    if (c > 0) lp.leftMargin = dp(12);
                    row.addView(sw, lp);
                }
                catSwatchContainer.addView(row, rp);
            }
        }
    }

    private View createSwatchView(final int color) {
        android.widget.FrameLayout box = new android.widget.FrameLayout(this);
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.RECTANGLE);
        bg.setCornerRadius(dp(2));
        bg.setColor(color);
        box.setBackground(bg);
        box.setClickable(true);
        box.setFocusable(true);
        box.setForeground(getDrawable(R.drawable.fg_ripple_light));

        if (color == selectedSwatchColor) {
            ImageView check = new ImageView(this);
            check.setImageResource(R.drawable.ic_check_white);
            android.widget.FrameLayout.LayoutParams cp = new android.widget.FrameLayout.LayoutParams(dp(28), dp(28));
            cp.gravity = Gravity.CENTER;
            box.addView(check, cp);
        }

        box.setOnClickListener(v -> {
            selectedSwatchColor = color;
            renderCategorySwatches();
        });
        return box;
    }

    private void saveCategory() {
        String name = etEditCatName.getText().toString().trim();
        if (name.isEmpty()) {
            Toast.makeText(this, "Enter category name", Toast.LENGTH_SHORT).show();
            return;
        }
        if (editingCategoryIdx >= 0 && editingCategoryIdx < categories.size()) {
            CategoryEntry cat = categories.get(editingCategoryIdx);
            cat.name = name;
            cat.color = selectedSwatchColor;
        } else {
            categories.add(new CategoryEntry(name, selectedSwatchColor, 0));
        }
        renderCategoriesList();
        hideKeyboard();
        screenEditCategory.setVisibility(View.GONE);
    }

    private void deleteCurrentCategory() {
        if (editingCategoryIdx >= 0 && editingCategoryIdx < categories.size()) {
            categories.remove(editingCategoryIdx);
            renderCategoriesList();
            Toast.makeText(this, "Category deleted", Toast.LENGTH_SHORT).show();
        }
        hideKeyboard();
        screenEditCategory.setVisibility(View.GONE);
    }

    private void renderTabletReceiptsList(String query) {
        if (!isTablet || receiptsListContainer == null) return;
        receiptsListContainer.removeAllViews();
        String q = query == null ? "" : query.trim().toLowerCase(Locale.US);
        String lastDate = "";
        int green = getColor(R.color.drawer_active_green);
        int activeBg = getColor(R.color.drawer_active_bg);
        int textDark = getColor(R.color.text_dark);
        int subGray = getColor(R.color.icon_gray);
        int divGray = getColor(R.color.divider_gray);

        for (int i = 0; i < receipts.size(); i++) {
            final int idx = i;
            ReceiptEntry r = receipts.get(i);
            if (!q.isEmpty()) {
                String hay = (r.number + " " + r.method + " " + fmtMoney(r.total())).toLowerCase(Locale.US);
                if (!hay.contains(q)) continue;
            }

            if (!r.dateHeader.equals(lastDate)) {
                lastDate = r.dateHeader;
                TextView dh = new TextView(this);
                dh.setText(lastDate);
                dh.setTextColor(green);
                dh.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
                dh.setGravity(Gravity.CENTER_VERTICAL);
                dh.setPadding(dp(16), 0, dp(16), 0);
                receiptsListContainer.addView(dh, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(38)));
                View hd = new View(this);
                hd.setBackgroundColor(divGray);
                receiptsListContainer.addView(hd, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
            }

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(16), 0, dp(16), 0);
            row.setBackgroundColor(idx == selectedReceiptIdx ? activeBg : Color.TRANSPARENT);
            row.setClickable(true);
            row.setFocusable(true);
            row.setForeground(getDrawable(R.drawable.fg_ripple_dark));
            row.setOnClickListener(v -> {
                selectedReceiptIdx = idx;
                renderTabletReceiptsList(etTabletReceiptSearch.getText().toString());
                updateTabletReceiptCard();
            });

            ImageView icon = new ImageView(this);
            icon.setImageResource("Card".equals(r.method) ? R.drawable.ic_card : R.drawable.ic_cash_stack);
            icon.setColorFilter(subGray);
            row.addView(icon, new LinearLayout.LayoutParams(dp(22), dp(22)));

            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            cp.leftMargin = dp(20);

            TextView tvAmt = new TextView(this);
            tvAmt.setText(fmtMoney(r.total()));
            tvAmt.setTextColor(textDark);
            tvAmt.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
            col.addView(tvAmt);

            TextView tvTime = new TextView(this);
            tvTime.setText(r.time);
            tvTime.setTextColor(subGray);
            tvTime.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
            col.addView(tvTime);
            row.addView(col, cp);

            TextView tvNum = new TextView(this);
            tvNum.setText(r.number);
            tvNum.setTextColor(subGray);
            tvNum.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
            LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            np.gravity = Gravity.TOP;
            np.topMargin = dp(12);
            row.addView(tvNum, np);

            receiptsListContainer.addView(row, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(64)));

            View div = new View(this);
            div.setBackgroundColor(divGray);
            LinearLayout.LayoutParams dpv = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1));
            dpv.leftMargin = dp(58);
            receiptsListContainer.addView(div, dpv);
        }
    }

    private void updateTabletReceiptCard() {
        if (!isTablet || receipts.isEmpty()) return;
        ReceiptEntry r = receipts.get(Math.max(0, Math.min(selectedReceiptIdx, receipts.size() - 1)));
        String totalStr = fmtMoney(r.total());
        tvReceiptDetailHeaderNum.setText(r.number);
        tvReceiptCardBigTotal.setText(totalStr);
        tvReceiptCardItemMeta.setText(r.qty + " x " + fmtMoney(r.unitPrice));
        tvReceiptCardItemTotal.setText(totalStr);
        tvReceiptCardTotal.setText(totalStr);
        tvReceiptCardMethod.setText(r.method);
        tvReceiptCardPaid.setText(totalStr);
        tvReceiptCardTimestamp.setText(r.timestamp);
        tvReceiptCardNumber.setText(r.number);
    }

    private void openRefundScreen() {
        if (receipts.isEmpty()) return;
        ReceiptEntry r = receipts.get(selectedReceiptIdx);
        refundSourceQty = r.qty;
        refundTargetQty = 0;
        if (isTablet) {
            tvRefundSourceTitle.setText("Receipt " + r.number);
            renderRefundScreen();
        } else {
            renderPhoneRefundState();
        }
        screenRefund.setVisibility(View.VISIBLE);
    }

    private void renderPhoneRefundState() {
        if (isTablet || receipts.isEmpty()) return;
        ReceiptEntry r = receipts.get(selectedReceiptIdx);
        boolean checked = refundTargetQty > 0;
        double refundTotal = refundTargetQty * r.unitPrice;
        ivPhoneRefundCheck.setImageResource(checked ? R.drawable.ic_checkbox_checked : R.drawable.ic_checkbox_unchecked);
        tvPhoneRefundQty.setText("x " + r.qty);
        tvPhoneRefundItemAmt.setText(fmtMoney(r.total()));
        tvRefundSourceTotal.setText(fmtMoney(r.total()));
        btnRefundConfirm.setText("REFUND " + fmtMoney(refundTotal));
        btnRefundConfirm.setEnabled(checked);
        btnRefundConfirm.setClickable(checked);
        btnRefundConfirm.setFocusable(checked);
        btnRefundConfirm.setBackgroundResource(checked ? R.drawable.bg_charge_btn : R.drawable.bg_charge_btn_disabled);
        btnRefundConfirm.setTextColor(checked ? Color.WHITE : getColor(R.color.charge_btn_text_disabled));
    }

    private void renderRefundScreen() {
        if (!isTablet || receipts.isEmpty()) return;
        ReceiptEntry r = receipts.get(selectedReceiptIdx);
        refundSourceItemsHost.removeAllViews();
        refundTargetItemsHost.removeAllViews();

        if (refundSourceQty > 0) {
            refundSourceItemsHost.addView(createRefundItemRow(refundSourceQty, r.unitPrice, () -> {
                if (refundSourceQty > 0) {
                    refundSourceQty--;
                    refundTargetQty++;
                    renderRefundScreen();
                }
            }));
        }
        if (refundTargetQty > 0) {
            refundTargetItemsHost.addView(createRefundItemRow(refundTargetQty, r.unitPrice, () -> {
                if (refundTargetQty > 0) {
                    refundTargetQty--;
                    refundSourceQty++;
                    renderRefundScreen();
                }
            }));
        }

        double srcTotal = refundSourceQty * r.unitPrice;
        double dstTotal = refundTargetQty * r.unitPrice;
        tvRefundSourceTotal.setText(fmtMoney(srcTotal));
        tvRefundTargetTotal.setText(fmtMoney(dstTotal));

        boolean active = refundTargetQty > 0;
        btnRefundConfirm.setText("REFUND " + fmtMoney(dstTotal));
        btnRefundConfirm.setEnabled(active);
        btnRefundConfirm.setClickable(active);
        btnRefundConfirm.setFocusable(active);
        btnRefundConfirm.setBackgroundResource(active ? R.drawable.bg_charge_btn : R.drawable.bg_charge_btn_disabled);
        btnRefundConfirm.setTextColor(active ? Color.WHITE : getColor(R.color.charge_btn_text_disabled));
    }

    private View createRefundItemRow(int qty, double unitPrice, Runnable onTap) {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(18), 0, dp(18), 0);
        row.setClickable(true);
        row.setFocusable(true);
        row.setForeground(getDrawable(R.drawable.fg_ripple_dark));
        row.setOnClickListener(v -> onTap.run());

        TextView name = new TextView(this);
        name.setText("Black Tea");
        name.setTextColor(getColor(R.color.text_dark));
        name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
        row.addView(name);

        TextView qv = new TextView(this);
        qv.setText("x " + qty);
        qv.setTextColor(getColor(R.color.icon_gray));
        qv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        LinearLayout.LayoutParams qp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        qp.leftMargin = dp(8);
        row.addView(qv, qp);

        TextView amt = new TextView(this);
        amt.setText(fmtMoney(qty * unitPrice));
        amt.setTextColor(getColor(R.color.text_dark));
        amt.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
        row.addView(amt);

        wrap.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(50)));

        View div = new View(this);
        div.setBackgroundColor(getColor(R.color.divider_gray));
        LinearLayout.LayoutParams dpv = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1));
        dpv.leftMargin = dp(18);
        dpv.rightMargin = dp(18);
        wrap.addView(div, dpv);

        return wrap;
    }

    // --- Phone Home Screen Search & Category Dropdown ---
    private void openPhoneSalesSearch() {
        if (etSalesSearch != null) {
            etSalesSearch.requestFocus();
            showKeyboard(etSalesSearch);
        }
    }

    private void closePhoneSalesSearch() {
        if (etSalesSearch != null) {
            etSalesSearch.setText("");
            hideKeyboard(etSalesSearch);
        }
        applyLayoutMode();
    }

    private void applyPhoneSalesSearchFilter(String rawQuery) {
        applyLayoutMode();
    }

    private void selectPhoneSalesCategory(String category) {
        selectedPhoneSalesCategory = category;
        if (tvAllItemsFilter != null) tvAllItemsFilter.setText(category);
        applyLayoutMode();
        salesCategoryPopupOverlay.setVisibility(View.GONE);
    }

    private void refreshSalesCategoryPopupHighlight() {
        int active = getColor(R.color.drawer_active_bg);
        salesCatAllItems.setBackgroundColor("All items".equals(selectedPhoneSalesCategory) ? active : Color.TRANSPARENT);
        salesCatFavorites.setBackgroundColor("In cart".equals(selectedPhoneSalesCategory) ? active : Color.TRANSPARENT);
        salesCatDiscounts.setBackgroundColor("Snacks".equals(selectedPhoneSalesCategory) ? active : Color.TRANSPARENT);
        salesCatBeverages.setBackgroundColor("Beverages".equals(selectedPhoneSalesCategory) ? active : Color.TRANSPARENT);
    }

    // --- Phone Receipts List & Detail ---
    private void renderPhoneReceiptsList(String query) {
        if (isTablet || phoneReceiptsListContainer == null) return;
        phoneReceiptsListContainer.removeAllViews();
        String q = query == null ? "" : query.trim().toLowerCase(Locale.US);
        String lastDate = "";
        int green = getColor(R.color.drawer_active_green);
        int textDark = getColor(R.color.text_dark);
        int subGray = getColor(R.color.icon_gray);
        int divGray = getColor(R.color.divider_gray);

        for (int i = 0; i < receipts.size(); i++) {
            final int idx = i;
            ReceiptEntry r = receipts.get(i);
            if (!q.isEmpty()) {
                String hay = (r.number + " " + r.method + " " + fmtMoney(r.total())).toLowerCase(Locale.US);
                if (!hay.contains(q)) continue;
            }

            if (!r.dateHeader.equals(lastDate)) {
                lastDate = r.dateHeader;
                TextView dh = new TextView(this);
                dh.setText(lastDate);
                dh.setTextColor(green);
                dh.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
                dh.setGravity(Gravity.CENTER_VERTICAL);
                dh.setPadding(dp(16), 0, dp(16), 0);
                phoneReceiptsListContainer.addView(dh, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(42)));
                View hd = new View(this);
                hd.setBackgroundColor(divGray);
                phoneReceiptsListContainer.addView(hd, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
            }

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(16), 0, dp(16), 0);
            row.setClickable(true);
            row.setFocusable(true);
            row.setForeground(getDrawable(R.drawable.fg_ripple_dark));
            row.setOnClickListener(v -> openPhoneReceiptDetail(idx));

            ImageView icon = new ImageView(this);
            icon.setImageResource("Card".equals(r.method) ? R.drawable.ic_card : R.drawable.ic_cash_stack);
            icon.setColorFilter(subGray);
            row.addView(icon, new LinearLayout.LayoutParams(dp(24), dp(24)));

            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            cp.leftMargin = dp(28);

            TextView tvAmt = new TextView(this);
            tvAmt.setText(fmtMoney(r.total()));
            tvAmt.setTextColor(textDark);
            tvAmt.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
            col.addView(tvAmt);

            TextView tvTime = new TextView(this);
            tvTime.setText(r.time);
            tvTime.setTextColor(subGray);
            tvTime.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
            col.addView(tvTime);
            row.addView(col, cp);

            TextView tvNum = new TextView(this);
            tvNum.setText(r.number);
            tvNum.setTextColor(subGray);
            tvNum.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
            LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            np.gravity = Gravity.TOP;
            np.topMargin = dp(14);
            row.addView(tvNum, np);

            phoneReceiptsListContainer.addView(row, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(68)));

            View div = new View(this);
            div.setBackgroundColor(divGray);
            LinearLayout.LayoutParams dpv = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1));
            dpv.leftMargin = dp(68);
            phoneReceiptsListContainer.addView(div, dpv);
        }
    }

    private void openPhoneReceiptDetail(int idx) {
        selectedReceiptIdx = idx;
        ReceiptEntry r = receipts.get(idx);
        String totalStr = fmtMoney(r.total());
        tvPhoneReceiptDetailNum.setText(r.number);
        tvPhoneReceiptBigTotal.setText(totalStr);
        tvPhoneReceiptItemMeta.setText(r.qty + " x " + fmtMoney(r.unitPrice));
        tvPhoneReceiptItemTotal.setText(totalStr);
        tvPhoneReceiptTotal.setText(totalStr);
        tvPhoneReceiptMethod.setText(r.method);
        tvPhoneReceiptPaid.setText(totalStr);
        tvPhoneReceiptTimestamp.setText(r.timestamp);
        tvPhoneReceiptFooterNum.setText(r.number);
        hideKeyboard();
        screenReceiptDetail.setVisibility(View.VISIBLE);
    }

    // --- Items List Filter Popup & Toolbar Search ---
    private void openItemsFilterPopup() {
        itemsFilterPopupCard.removeAllViews();
        int active = getColor(R.color.drawer_active_bg);
        int textDark = getColor(R.color.text_dark);

        List<String> opts = new ArrayList<>();
        opts.add("All items");
        for (CategoryEntry cat : categories) {
            opts.add(cat.name);
        }
        for (final String label : opts) {
            TextView tv = new TextView(this);
            tv.setText(label);
            tv.setTextColor(textDark);
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
            tv.setGravity(Gravity.CENTER_VERTICAL);
            tv.setPadding(dp(16), 0, dp(16), 0);
            tv.setBackgroundColor(label.equals(selectedItemsFilter) ? active : Color.TRANSPARENT);
            tv.setClickable(true);
            tv.setFocusable(true);
            tv.setForeground(getDrawable(R.drawable.fg_ripple_dark));
            tv.setOnClickListener(v -> {
                selectedItemsFilter = label;
                if (isTablet) {
                    tvTabletItemsRightTitle.setText(label);
                } else if (tvItemsListTitle != null) {
                    tvItemsListTitle.setText(label);
                }
                itemsFilterPopupOverlay.setVisibility(View.GONE);
                applyItemsListFilter(etItemsListSearch != null ? etItemsListSearch.getText().toString() : "");
            });
            itemsFilterPopupCard.addView(tv, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(46)));
        }
        itemsFilterPopupOverlay.setVisibility(View.VISIBLE);
    }

    private void closeItemsListSearch() {
        hideKeyboard(etItemsListSearch);
        if (etItemsListSearch != null) etItemsListSearch.setText("");
        if (itemsListSearchBar != null) itemsListSearchBar.setVisibility(View.GONE);
        if (itemsListNormalBar != null) itemsListNormalBar.setVisibility(View.VISIBLE);
        applyItemsListFilter("");
    }

    private void applyItemsListFilter(String rawQuery) {
        String q = rawQuery == null ? "" : rawQuery.trim().toLowerCase(Locale.US);
        boolean catMatch = "All items".equals(selectedItemsFilter) || "Beverages".equals(selectedItemsFilter);
        boolean queryMatch = q.isEmpty() || "black tea".contains(q);
        rowCatalogBlackTea.setVisibility(catMatch && queryMatch ? View.VISIBLE : View.GONE);
    }

    // --- Create / Edit Item ---
    private void openEditItem(boolean isEdit) {
        if (isEdit) {
            tvEditItemTitle.setText("Edit item");
            etItemName.setText("Black Tea");
            etItemName.setSelection(9);
            itemCatIdx = categories.isEmpty() ? 0 : 1;
            tvItemCategory.setText(itemCatIdx == 0 ? "No category" : categories.get(0).name);
            etItemPrice.setText("₹12.00");
            etItemCost.setText("₹12.00");
            etItemSku.setText("10000");
            etItemBarcode.setText("");
            itemSoldByEach = true;
            itemRepColorShape = false;
            itemImagePreviewWrap.setVisibility(View.VISIBLE);
            btnDeleteItem.setVisibility(View.VISIBLE);
            if (divDeleteItem != null) divDeleteItem.setVisibility(View.VISIBLE);
        } else {
            tvEditItemTitle.setText("Create item");
            etItemName.setText("");
            itemCatIdx = 0;
            tvItemCategory.setText("No category");
            etItemPrice.setText("");
            etItemCost.setText("₹0.00");
            etItemSku.setText("10001");
            etItemBarcode.setText("");
            itemSoldByEach = true;
            itemRepColorShape = true;
            itemSelectedColor = CATEGORY_COLORS[0];
            itemSelectedShape = 0;
            btnDeleteItem.setVisibility(View.GONE);
            if (divDeleteItem != null) divDeleteItem.setVisibility(View.GONE);
        }
        refreshItemRadios();
        renderItemSwatches();
        renderItemShapes();
        screenEditItem.setVisibility(View.VISIBLE);
    }

    private void refreshItemRadios() {
        ivSoldEach.setImageResource(itemSoldByEach ? R.drawable.ic_radio_checked : R.drawable.ic_radio_unchecked);
        ivSoldWeight.setImageResource(itemSoldByEach ? R.drawable.ic_radio_unchecked : R.drawable.ic_radio_checked);
        ivRepColorShape.setImageResource(itemRepColorShape ? R.drawable.ic_radio_checked : R.drawable.ic_radio_unchecked);
        ivRepImage.setImageResource(itemRepColorShape ? R.drawable.ic_radio_unchecked : R.drawable.ic_radio_checked);
        itemColorShapeSection.setVisibility(itemRepColorShape ? View.VISIBLE : View.GONE);
        itemImageSection.setVisibility(itemRepColorShape ? View.GONE : View.VISIBLE);
    }

    private View createItemSwatchView(final int color) {
        android.widget.FrameLayout box = new android.widget.FrameLayout(this);
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.RECTANGLE);
        bg.setCornerRadius(dp(2));
        bg.setColor(color);
        box.setBackground(bg);
        box.setClickable(true);
        box.setFocusable(true);
        box.setForeground(getDrawable(R.drawable.fg_ripple_light));
        if (color == itemSelectedColor) {
            ImageView check = new ImageView(this);
            check.setImageResource(R.drawable.ic_check_white);
            int iconSize = isTablet ? dp(24) : dp(28);
            android.widget.FrameLayout.LayoutParams cp = new android.widget.FrameLayout.LayoutParams(iconSize, iconSize);
            cp.gravity = Gravity.CENTER;
            box.addView(check, cp);
        }
        box.setOnClickListener(v -> {
            itemSelectedColor = color;
            renderItemSwatches();
        });
        return box;
    }

    private void renderItemSwatches() {
        itemSwatchContainer.removeAllViews();
        if (isTablet) {
            // Single horizontal row of 8 square swatches matching x35tmh.png
            for (int i = 0; i < CATEGORY_COLORS.length; i++) {
                View box = createItemSwatchView(CATEGORY_COLORS[i]);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(54), 1f);
                if (i > 0) lp.leftMargin = dp(12);
                itemSwatchContainer.addView(box, lp);
            }
        } else {
            for (int r = 0; r < 2; r++) {
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                if (r > 0) rp.topMargin = dp(12);
                for (int c = 0; c < 4; c++) {
                    View box = createItemSwatchView(CATEGORY_COLORS[r * 4 + c]);
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(72), 1f);
                    if (c > 0) lp.leftMargin = dp(12);
                    row.addView(box, lp);
                }
                itemSwatchContainer.addView(row, rp);
            }
        }
    }

    private void renderItemShapes() {
        itemShapeRow.removeAllViews();
        for (int i = 0; i < ITEM_SHAPE_RES.length; i++) {
            final int idx = i;
            android.widget.FrameLayout box = new android.widget.FrameLayout(this);
            box.setClickable(true);
            box.setFocusable(true);
            box.setForeground(getDrawable(R.drawable.fg_ripple_dark));

            ImageView shape = new ImageView(this);
            shape.setImageResource(ITEM_SHAPE_RES[i]);
            shape.setScaleType(ImageView.ScaleType.FIT_CENTER);
            box.addView(shape, new android.widget.FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

            if (i == itemSelectedShape) {
                ImageView check = new ImageView(this);
                check.setImageResource(R.drawable.ic_check_white);
                check.setColorFilter(getColor(R.color.icon_gray));
                int iconSize = isTablet ? dp(24) : dp(28);
                android.widget.FrameLayout.LayoutParams cp = new android.widget.FrameLayout.LayoutParams(iconSize, iconSize);
                cp.gravity = Gravity.CENTER;
                box.addView(check, cp);
            }

            box.setOnClickListener(v -> {
                itemSelectedShape = idx;
                renderItemShapes();
            });
            LinearLayout.LayoutParams lp = isTablet
                    ? new LinearLayout.LayoutParams(dp(54), dp(54))
                    : new LinearLayout.LayoutParams(0, dp(72), 1f);
            if (i > 0) lp.leftMargin = dp(12);
            itemShapeRow.addView(box, lp);
        }
    }

    private void showKeyboard(View target) {
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.showSoftInput(target, InputMethodManager.SHOW_IMPLICIT);
        }
    }

    private void showScreen(int index) {
        hideKeyboard();
        currentScreen = index;
        int activeGreen = getColor(R.color.drawer_active_green);
        int activeBg = getColor(R.color.drawer_active_bg);
        int iconGray = getColor(R.color.icon_gray);
        int textDark = getColor(R.color.text_dark);

        for (int i = 0; i < screens.length; i++) {
            boolean active = (i == index);
            screens[i].setVisibility(active ? View.VISIBLE : View.GONE);
            drawerRows[i].setBackgroundColor(active ? activeBg : Color.TRANSPARENT);
            drawerIcons[i].setColorFilter(active ? activeGreen : iconGray);
            drawerLabels[i].setTextColor(active ? activeGreen : textDark);
        }

        boolean isSales = (index == SCREEN_SALES);
        if (isTablet) {
            boolean ownSplitHeader = (index == SCREEN_ITEMS || index == SCREEN_RECEIPTS);
            topBar.setVisibility(ownSplitHeader ? View.GONE : View.VISIBLE);
            tabletCatalogHeader.setVisibility(isSales ? View.VISIBLE : View.GONE);
            tabletPaneDivider.setVisibility(isSales ? View.VISIBLE : View.GONE);
            if (isSales) {
                tabletRightPane.setVisibility(tabletSetupMode ? View.GONE : View.VISIBLE);
                tabletSetupRightPane.setVisibility(tabletSetupMode ? View.VISIBLE : View.GONE);
            } else {
                tabletRightPane.setVisibility(View.GONE);
                tabletSetupRightPane.setVisibility(View.GONE);
            }
            tvTitle.setVisibility(isSales ? View.GONE : View.VISIBLE);
        } else {
            if (ticketBadge != null) ticketBadge.setVisibility(isSales ? View.VISIBLE : View.GONE);
            if (salesToolbarActions != null) salesToolbarActions.setVisibility(isSales ? View.VISIBLE : View.GONE);
            tvTitle.setVisibility(View.VISIBLE);
        }

        switch (index) {
            case SCREEN_RECEIPTS:
                tvTitle.setText(R.string.drawer_receipts);
                break;
            case SCREEN_ITEMS:
                tvTitle.setText(R.string.drawer_items);
                break;
            case SCREEN_SETTINGS:
                tvTitle.setText(R.string.drawer_settings);
                break;
            case SCREEN_SUPPORT:
                tvTitle.setText(R.string.drawer_support);
                break;
            case SCREEN_SALES:
            default:
                tvTitle.setText("Checkout");
                break;
        }
    }

    private void openDrawer() {
        if (drawerOpen) return;
        hideKeyboard();
        drawerOpen = true;
        int width = drawerPanel.getWidth();
        if (width <= 0) width = dp(280);
        drawerScrim.setVisibility(View.VISIBLE);
        drawerScrim.setAlpha(0f);
        drawerScrim.animate().alpha(1f).setDuration(220).start();

        drawerPanel.setVisibility(View.VISIBLE);
        drawerPanel.setTranslationX(-width);
        drawerPanel.animate()
                .translationX(0f)
                .setDuration(220)
                .setInterpolator(new DecelerateInterpolator())
                .start();
    }

    private void closeDrawer() {
        if (!drawerOpen) return;
        drawerOpen = false;
        int width = drawerPanel.getWidth();
        if (width <= 0) width = dp(280);
        drawerScrim.animate().alpha(0f).setDuration(180).withEndAction(() -> {
            if (!drawerOpen) drawerScrim.setVisibility(View.GONE);
        }).start();

        drawerPanel.animate()
                .translationX(-width)
                .setDuration(180)
                .setInterpolator(new DecelerateInterpolator())
                .withEndAction(() -> {
                    if (!drawerOpen) drawerPanel.setVisibility(View.GONE);
                })
                .start();
    }

    private int dp(int value) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, value, getResources().getDisplayMetrics()));
    }

    @Override
    public void onBackPressed() {
        if (dialogDeleteItemOverlay.getVisibility() == View.VISIBLE) {
            dialogDeleteItemOverlay.setVisibility(View.GONE);
        } else if (dialogClearTicketOverlay.getVisibility() == View.VISIBLE) {
            dialogClearTicketOverlay.setVisibility(View.GONE);
        } else if (itemsFilterPopupOverlay.getVisibility() == View.VISIBLE) {
            itemsFilterPopupOverlay.setVisibility(View.GONE);
        } else if (salesCategoryPopupOverlay != null && salesCategoryPopupOverlay.getVisibility() == View.VISIBLE) {
            salesCategoryPopupOverlay.setVisibility(View.GONE);
        } else if (receiptMenuOverlay.getVisibility() == View.VISIBLE) {
            receiptMenuOverlay.setVisibility(View.GONE);
        } else if (isTablet && pageOptionsPopupOverlay.getVisibility() == View.VISIBLE) {
            pageOptionsPopupOverlay.setVisibility(View.GONE);
        } else if (isTablet && tabletCategoryPopupOverlay.getVisibility() == View.VISIBLE) {
            tabletCategoryPopupOverlay.setVisibility(View.GONE);
        } else if (ticketMenuOverlay.getVisibility() == View.VISIBLE) {
            ticketMenuOverlay.setVisibility(View.GONE);
        } else if (screenAddItem.getVisibility() == View.VISIBLE) {
            closeAddItemScreen();
        } else if (screenRefund.getVisibility() == View.VISIBLE) {
            hideKeyboard();
            screenRefund.setVisibility(View.GONE);
        } else if (screenReceiptDetail != null && screenReceiptDetail.getVisibility() == View.VISIBLE) {
            hideKeyboard();
            screenReceiptDetail.setVisibility(View.GONE);
        } else if (screenEditItem.getVisibility() == View.VISIBLE) {
            hideKeyboard();
            screenEditItem.setVisibility(View.GONE);
        } else if (screenEditCategory.getVisibility() == View.VISIBLE) {
            hideKeyboard();
            screenEditCategory.setVisibility(View.GONE);
        } else if (screenCategories != null && screenCategories.getVisibility() == View.VISIBLE) {
            hideKeyboard();
            screenCategories.setVisibility(View.GONE);
        } else if (screenItemsList != null && screenItemsList.getVisibility() == View.VISIBLE) {
            if (itemsListSearchBar != null && itemsListSearchBar.getVisibility() == View.VISIBLE) {
                closeItemsListSearch();
            } else {
                hideKeyboard();
                screenItemsList.setVisibility(View.GONE);
            }
        } else if (screenItemLayout.getVisibility() == View.VISIBLE) {
            screenItemLayout.setVisibility(View.GONE);
        } else if (screenGeneral.getVisibility() == View.VISIBLE) {
            screenGeneral.setVisibility(View.GONE);
        } else if (screenCreateTax.getVisibility() == View.VISIBLE) {
            hideKeyboard();
            screenCreateTax.setVisibility(View.GONE);
        } else if (screenTaxes.getVisibility() == View.VISIBLE) {
            screenTaxes.setVisibility(View.GONE);
        } else if (screenCreatePrinter.getVisibility() == View.VISIBLE) {
            hideKeyboard();
            screenCreatePrinter.setVisibility(View.GONE);
        } else if (screenPrinters.getVisibility() == View.VISIBLE) {
            screenPrinters.setVisibility(View.GONE);
        } else if (screenPaymentDone.getVisibility() == View.VISIBLE) {
            hideKeyboard();
            // Match POS flow: back from completed sale starts clean sale
            findViewById(R.id.btnNewSale).performClick();
        } else if (screenSplitPayment.getVisibility() == View.VISIBLE) {
            hideKeyboard();
            screenSplitPayment.setVisibility(View.GONE);
        } else if (screenPayment.getVisibility() == View.VISIBLE) {
            hideKeyboard(etCashReceived);
            screenPayment.setVisibility(View.GONE);
        } else if (countryDropdownOverlay.getVisibility() == View.VISIBLE) {
            countryDropdownOverlay.setVisibility(View.GONE);
        } else if (screenCreateCustomer.getVisibility() == View.VISIBLE) {
            hideKeyboard();
            screenCreateCustomer.setVisibility(View.GONE);
        } else if (screenAddCustomer.getVisibility() == View.VISIBLE) {
            hideKeyboard(etCustSearch);
            screenAddCustomer.setVisibility(View.GONE);
        } else if (screenTicketDetail.getVisibility() == View.VISIBLE) {
            hideKeyboard();
            screenTicketDetail.setVisibility(View.GONE);
        } else if (drawerOpen) {
            closeDrawer();
        } else if (currentScreen == SCREEN_SALES && etSalesSearch != null && etSalesSearch.hasFocus()) {
            closePhoneSalesSearch();
        } else if (currentScreen == SCREEN_SALES && tabletSalesSearch != null && tabletSalesSearch.hasFocus()) {
            hideKeyboard(tabletSalesSearch);
        } else if (currentScreen == SCREEN_RECEIPTS && etPhoneReceiptSearch != null && etPhoneReceiptSearch.hasFocus()) {
            hideKeyboard(etPhoneReceiptSearch);
        } else if (currentScreen == SCREEN_RECEIPTS && etTabletReceiptSearch != null && etTabletReceiptSearch.hasFocus()) {
            hideKeyboard(etTabletReceiptSearch);
        } else if (isTablet && currentScreen == SCREEN_SALES && tabletGridTooltip.getVisibility() == View.VISIBLE) {
            tabletGridTooltip.setVisibility(View.GONE);
        } else if (isTablet && currentScreen == SCREEN_SALES && tabletSetupMode) {
            exitTabletSetupMode();
        } else if (currentScreen != SCREEN_SALES) {
            showScreen(SCREEN_SALES);
        } else {
            hideKeyboard();
            super.onBackPressed();
        }
    }
}
