package com.example.swiftpos;

import android.app.Activity;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {

    public static final int TAB_SALES = 0;
    public static final int TAB_RECEIPTS = 1;
    public static final int TAB_ITEMS = 2;
    public static final int TAB_SHIFT = 3;
    public static final int TAB_MORE = 4;

    private PosRepository repo;
    private FrameLayout tabContainer;

    private ImageView[] navIcons;
    private TextView[] navLabels;

    private SalesController salesController;
    private ReceiptsController receiptsController;
    private ItemsController itemsController;
    private ShiftController shiftController;
    private MoreController moreController;

    private int activeTab = TAB_SALES;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        repo = new PosRepository(this);
        tabContainer = findViewById(R.id.tabContainer);

        navIcons = new ImageView[]{
                findViewById(R.id.ivNavSales),
                findViewById(R.id.ivNavReceipts),
                findViewById(R.id.ivNavItems),
                findViewById(R.id.ivNavShift),
                findViewById(R.id.ivNavMore)
        };
        navLabels = new TextView[]{
                findViewById(R.id.tvNavSales),
                findViewById(R.id.tvNavReceipts),
                findViewById(R.id.tvNavItems),
                findViewById(R.id.tvNavShift),
                findViewById(R.id.tvNavMore)
        };

        salesController = new SalesController(this, repo);
        receiptsController = new ReceiptsController(this, repo);
        itemsController = new ItemsController(this, repo);
        shiftController = new ShiftController(this, repo);
        moreController = new MoreController(this, repo);

        findViewById(R.id.navSales).setOnClickListener(v -> showTab(TAB_SALES));
        findViewById(R.id.navReceipts).setOnClickListener(v -> showTab(TAB_RECEIPTS));
        findViewById(R.id.navItems).setOnClickListener(v -> showTab(TAB_ITEMS));
        findViewById(R.id.navShift).setOnClickListener(v -> showTab(TAB_SHIFT));
        findViewById(R.id.navMore).setOnClickListener(v -> showTab(TAB_MORE));

        applyInsets();
        showTab(TAB_SALES);
    }

    private void applyInsets() {
        final View root = findViewById(R.id.rootLayout);
        final View bottomNav = findViewById(R.id.bottomNav);
        final int baseBottomPad = UiHelper.dp(this, 6);
        final int baseNavHeight = UiHelper.dp(this, 62);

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
            v.setPadding(left, top, right, 0);
            bottomNav.setPadding(0, UiHelper.dp(this, 6), 0, baseBottomPad + bottom);
            ViewGroup.LayoutParams p = bottomNav.getLayoutParams();
            p.height = baseNavHeight + bottom;
            bottomNav.setLayoutParams(p);
            return insets;
        });
    }

    public void showTab(int tab) {
        activeTab = tab;
        int accent = UiHelper.col(this, R.color.accent);
        int muted = UiHelper.col(this, R.color.text_muted);

        for (int i = 0; i < navIcons.length; i++) {
            int c = (i == tab) ? accent : muted;
            navIcons[i].setColorFilter(c);
            navLabels[i].setTextColor(c);
        }

        tabContainer.removeAllViews();
        View view;
        switch (tab) {
            case TAB_RECEIPTS:
                view = receiptsController.buildView();
                break;
            case TAB_ITEMS:
                view = itemsController.buildView();
                break;
            case TAB_SHIFT:
                view = shiftController.buildView();
                break;
            case TAB_MORE:
                view = moreController.buildView();
                break;
            case TAB_SALES:
            default:
                view = salesController.buildView();
                break;
        }
        tabContainer.addView(view, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));
    }

    public void refreshActiveTab() {
        showTab(activeTab);
    }

    public PosRepository getRepo() {
        return repo;
    }

    public void onSaleDataChanged() {
        // Hook if needed for cross-tab refreshes
    }
}
