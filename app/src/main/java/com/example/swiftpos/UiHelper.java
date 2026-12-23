package com.example.swiftpos;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public final class UiHelper {
    public static final String[] SWATCH_COLORS = {
            "#0D9488", "#0F766E", "#2563EB", "#7C3AED",
            "#D97706", "#E11D48", "#16A34A", "#475569"
    };

    private UiHelper() {}

    public static int dp(Context ctx, float value) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, value, ctx.getResources().getDisplayMetrics()));
    }

    public static int col(Context ctx, int resId) {
        return ctx.getColor(resId);
    }

    public static int parseColor(String hex, int fallback) {
        try {
            if (hex != null && !hex.isEmpty()) return Color.parseColor(hex);
        } catch (IllegalArgumentException ignored) {}
        return fallback;
    }

    public static GradientDrawable roundRect(int fillColor, float radiusDp, Context ctx) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fillColor);
        d.setCornerRadius(dp(ctx, radiusDp));
        return d;
    }

    public static GradientDrawable cardBg(Context ctx, float radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(col(ctx, R.color.bg_surface));
        d.setCornerRadius(dp(ctx, radiusDp));
        d.setStroke(dp(ctx, 1), col(ctx, R.color.border_subtle));
        return d;
    }

    public static GradientDrawable borderedRect(Context ctx, int fillColor, int strokeColor, float radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fillColor);
        d.setCornerRadius(dp(ctx, radiusDp));
        d.setStroke(dp(ctx, 1), strokeColor);
        return d;
    }

    public static RippleDrawable rippleCard(Context ctx, int fillColor, int strokeColor, float radiusDp) {
        GradientDrawable content = borderedRect(ctx, fillColor, strokeColor, radiusDp);
        return new RippleDrawable(ColorStateList.valueOf(col(ctx, R.color.ripple_neutral)), content, null);
    }

    public static RippleDrawable rippleSolid(Context ctx, int fillColor, float radiusDp) {
        GradientDrawable content = roundRect(fillColor, radiusDp, ctx);
        return new RippleDrawable(ColorStateList.valueOf(col(ctx, R.color.ripple_accent)), content, null);
    }

    public static TextView label(Context ctx, String text, float sizeSp, int colorRes, boolean medium) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp);
        tv.setTextColor(col(ctx, colorRes));
        if (medium) {
            tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        }
        return tv;
    }

    public static TextView labelColor(Context ctx, String text, float sizeSp, int color, boolean medium) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp);
        tv.setTextColor(color);
        if (medium) {
            tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        }
        return tv;
    }

    public static TextView badge(Context ctx, String text, int fgColor, int bgColor) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        tv.setTextColor(fgColor);
        tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        tv.setPadding(dp(ctx, 8), dp(ctx, 3), dp(ctx, 8), dp(ctx, 3));
        tv.setBackground(roundRect(bgColor, 99, ctx));
        return tv;
    }

    public static TextView pillButton(Context ctx, String text, boolean primary) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setGravity(Gravity.CENTER);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        tv.setPadding(dp(ctx, 14), dp(ctx, 10), dp(ctx, 14), dp(ctx, 10));
        tv.setClickable(true);
        tv.setFocusable(true);
        if (primary) {
            tv.setTextColor(col(ctx, R.color.on_accent));
            tv.setBackground(rippleSolid(ctx, col(ctx, R.color.accent), 12));
        } else {
            tv.setTextColor(col(ctx, R.color.text_primary));
            tv.setBackground(rippleCard(ctx, col(ctx, R.color.bg_surface_alt), col(ctx, R.color.border_subtle), 12));
        }
        return tv;
    }

    public static EditText input(Context ctx, String hint, String value, int inputType) {
        EditText et = new EditText(ctx);
        et.setHint(hint);
        if (value != null) et.setText(value);
        et.setInputType(inputType);
        et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
        et.setTextColor(col(ctx, R.color.text_primary));
        et.setHintTextColor(col(ctx, R.color.text_muted));
        et.setBackground(borderedRect(ctx, col(ctx, R.color.bg_surface_alt), col(ctx, R.color.border_subtle), 12));
        et.setPadding(dp(ctx, 12), dp(ctx, 10), dp(ctx, 12), dp(ctx, 10));
        return et;
    }

    public static LinearLayout vBox(Context ctx) {
        LinearLayout ll = new LinearLayout(ctx);
        ll.setOrientation(LinearLayout.VERTICAL);
        return ll;
    }

    public static LinearLayout hBox(Context ctx) {
        LinearLayout ll = new LinearLayout(ctx);
        ll.setOrientation(LinearLayout.HORIZONTAL);
        ll.setGravity(Gravity.CENTER_VERTICAL);
        return ll;
    }

    public static LinearLayout.LayoutParams lp(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    public static LinearLayout.LayoutParams lp(int w, int h, float weight) {
        return new LinearLayout.LayoutParams(w, h, weight);
    }

    public static LinearLayout.LayoutParams lpMargins(Context ctx, int w, int h, int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.setMargins(dp(ctx, l), dp(ctx, t), dp(ctx, r), dp(ctx, b));
        return p;
    }

    public static View spacer(Context ctx, int heightDp) {
        View v = new View(ctx);
        v.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, heightDp)));
        return v;
    }

    public static View hSpacer(Context ctx, int widthDp) {
        View v = new View(ctx);
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(ctx, widthDp), 1));
        return v;
    }

    public static void toast(Context ctx, String msg) {
        Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show();
    }

    public static void shareText(Context ctx, String subject, String body) {
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_SUBJECT, subject);
        send.putExtra(Intent.EXTRA_TEXT, body);
        ctx.startActivity(Intent.createChooser(send, subject));
    }

    public static double parseDouble(String raw, double fallback) {
        if (raw == null) return fallback;
        String clean = raw.trim().replace(",", "");
        if (clean.isEmpty()) return fallback;
        try {
            return Double.parseDouble(clean);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public static int parseInt(String raw, int fallback) {
        if (raw == null) return fallback;
        String clean = raw.trim().replace(",", "");
        if (clean.isEmpty()) return fallback;
        try {
            return Integer.parseInt(clean);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public static void confirm(Context ctx, String title, String message, String positiveLabel, Runnable onYes) {
        new AlertDialog.Builder(ctx)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(positiveLabel, (d, w) -> onYes.run())
                .setNegativeButton("Cancel", null)
                .show();
    }

    public static LinearLayout dialogShell(Context ctx, String title) {
        LinearLayout box = vBox(ctx);
        box.setBackground(borderedRect(ctx, col(ctx, R.color.bg_surface), col(ctx, R.color.border_subtle), 20));
        box.setPadding(dp(ctx, 20), dp(ctx, 18), dp(ctx, 20), dp(ctx, 18));
        if (title != null && !title.isEmpty()) {
            TextView tv = label(ctx, title, 18, R.color.text_primary, true);
            box.addView(tv, lpMargins(ctx, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 12));
        }
        return box;
    }

    public static android.app.Dialog makeDialog(Context ctx, View content) {
        android.app.Dialog d = new android.app.Dialog(ctx, R.style.RoundedDialogTheme);
        d.setContentView(content);
        if (d.getWindow() != null) {
            int maxW = Math.min(ctx.getResources().getDisplayMetrics().widthPixels - dp(ctx, 28), dp(ctx, 440));
            d.getWindow().setLayout(maxW, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        return d;
    }
}
