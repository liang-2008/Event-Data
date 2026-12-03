package com.event.clock.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * 一点手绘感的 UI 小工具。整个 App 不依赖任何第三方 UI 库。
 */
public final class Ui {

    public static final int PAPER = Color.rgb(242, 237, 226);
    public static final int PAPER_DEEP = Color.rgb(232, 225, 211);
    public static final int SURFACE = Color.rgb(255, 253, 248);
    public static final int SURFACE_SOFT = Color.rgb(247, 242, 232);
    public static final int INK = Color.rgb(23, 20, 27);
    public static final int INK_SOFT = Color.rgb(76, 70, 82);
    public static final int MUTED = Color.rgb(112, 104, 93);
    public static final int LINE = Color.rgb(221, 212, 197);
    public static final int LIME = Color.rgb(201, 244, 92);
    public static final int LIME_SOFT = Color.rgb(234, 248, 199);
    public static final int LIME_DEEP = Color.rgb(90, 104, 28);
    public static final int DANGER = Color.rgb(200, 67, 53);
    public static final int WHITE = Color.WHITE;

    public static final Typeface SANS = Typeface.create("sans-serif", Typeface.NORMAL);
    public static final Typeface SANS_MEDIUM = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    public static final Typeface SANS_BOLD = Typeface.create("sans-serif", Typeface.BOLD);
    public static final Typeface SERIF = Typeface.create("serif", Typeface.BOLD);
    public static final Typeface SERIF_REGULAR = Typeface.create("serif", Typeface.NORMAL);
    public static final Typeface MONO = Typeface.create("monospace", Typeface.NORMAL);

    private Ui() {
    }

    public static int dp(float value) {
        return Math.round(value * android.content.res.Resources.getSystem().getDisplayMetrics().density);
    }

    public static float dpf(float value) {
        return value * android.content.res.Resources.getSystem().getDisplayMetrics().density;
    }

    public static int sp(float value) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP,
                value,
                android.content.res.Resources.getSystem().getDisplayMetrics()));
    }

    public static GradientDrawable rounded(int fill, float radiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setColor(fill);
        drawable.setCornerRadius(dpf(radiusDp));
        return drawable;
    }

    public static GradientDrawable rounded(int fill, float radiusDp, float strokeDp, int strokeColor) {
        GradientDrawable drawable = rounded(fill, radiusDp);
        drawable.setStroke(Math.max(1, dp(strokeDp)), strokeColor);
        return drawable;
    }

    public static GradientDrawable circle(int fill) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.OVAL);
        drawable.setColor(fill);
        return drawable;
    }

    public static GradientDrawable circle(int fill, float strokeDp, int strokeColor) {
        GradientDrawable drawable = circle(fill);
        drawable.setStroke(Math.max(1, dp(strokeDp)), strokeColor);
        return drawable;
    }

    public static RippleDrawable ripple(int fillColor, float radiusDp, int rippleColor) {
        GradientDrawable content = rounded(fillColor, radiusDp);
        return new RippleDrawable(ColorStateList.valueOf(rippleColor), content, null);
    }

    public static RippleDrawable rippleStroke(int fillColor, float radiusDp,
                                              float strokeDp, int strokeColor, int rippleColor) {
        GradientDrawable content = rounded(fillColor, radiusDp, strokeDp, strokeColor);
        return new RippleDrawable(ColorStateList.valueOf(rippleColor), content, null);
    }

    public static TextView text(Context context, CharSequence value, float sp, int color, int style) {
        TextView view = new TextView(context);
        view.setText(value);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        view.setTextColor(color);
        view.setTypeface(style == 0 ? SANS : style == 1 ? SANS_MEDIUM : SANS_BOLD);
        view.setIncludeFontPadding(false);
        view.setLineSpacing(dp(2), 1f);
        return view;
    }

    public static TextView text(Context context, CharSequence value, float sp, int color, Typeface typeface) {
        TextView view = new TextView(context);
        view.setText(value);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        view.setTextColor(color);
        view.setTypeface(typeface);
        view.setIncludeFontPadding(false);
        view.setLineSpacing(dp(2), 1f);
        return view;
    }

    public static TextView pill(Context context, CharSequence label, int fill, int textColor,
                                float radiusDp, int paddingHorizontalDp, int paddingVerticalDp,
                                int rippleColor) {
        TextView view = text(context, label, 12, textColor, SANS_MEDIUM);
        view.setGravity(Gravity.CENTER);
        view.setPadding(dp(paddingHorizontalDp), dp(paddingVerticalDp),
                dp(paddingHorizontalDp), dp(paddingVerticalDp));
        view.setBackground(ripple(fill, radiusDp, rippleColor));
        view.setClickable(true);
        view.setFocusable(true);
        return view;
    }

    public static LinearLayout vertical(Context context) {
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    public static LinearLayout horizontal(Context context) {
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.HORIZONTAL);
        return layout;
    }

    public static View spacer(Context context, int heightDp) {
        View view = new View(context);
        view.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(heightDp)));
        return view;
    }

    public static View hSpacer(Context context, int widthDp) {
        View view = new View(context);
        view.setLayoutParams(new LinearLayout.LayoutParams(dp(widthDp), 1));
        return view;
    }

    public static LinearLayout.LayoutParams lp(int width, int height) {
        return new LinearLayout.LayoutParams(width, height);
    }

    public static LinearLayout.LayoutParams lpm(int width, int height, float weight) {
        return new LinearLayout.LayoutParams(width, height, weight);
    }

    public static void margins(View view, int leftDp, int topDp, int rightDp, int bottomDp) {
        ViewGroup.LayoutParams params = view.getLayoutParams();
        if (params instanceof ViewGroup.MarginLayoutParams) {
            ViewGroup.MarginLayoutParams margin = (ViewGroup.MarginLayoutParams) params;
            margin.setMargins(dp(leftDp), dp(topDp), dp(rightDp), dp(bottomDp));
            view.setLayoutParams(margin);
        }
    }

    public static void setMargins(View view, int leftDp, int topDp, int rightDp, int bottomDp) {
        ViewGroup.LayoutParams params = view.getLayoutParams();
        if (params instanceof ViewGroup.MarginLayoutParams) {
            ((ViewGroup.MarginLayoutParams) params).setMargins(
                    dp(leftDp), dp(topDp), dp(rightDp), dp(bottomDp));
            view.setLayoutParams(params);
        }
    }

    public static View divider(Context context, int color) {
        View view = new View(context);
        view.setBackgroundColor(color);
        view.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(0.7f))));
        return view;
    }

    public static void setLetterSpacing(TextView textView, float spacing) {
        textView.setLetterSpacing(spacing);
    }

    public static String ellipsize(String text, int max) {
        if (text == null) {
            return "";
        }
        return text.length() <= max ? text : text.substring(0, max) + "…";
    }

    public static int alpha(int color, int alpha) {
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color));
    }

    public static int mix(int colorA, int colorB, float ratio) {
        int r = Math.round(Color.red(colorA) * (1f - ratio) + Color.red(colorB) * ratio);
        int g = Math.round(Color.green(colorA) * (1f - ratio) + Color.green(colorB) * ratio);
        int b = Math.round(Color.blue(colorA) * (1f - ratio) + Color.blue(colorB) * ratio);
        return Color.rgb(r, g, b);
    }

    public static boolean isEmpty(CharSequence value) {
        return TextUtils.isEmpty(value) || value.toString().trim().isEmpty();
    }
}
