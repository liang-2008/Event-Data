package com.event.clock.ui;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.event.clock.R;
import com.event.clock.data.HiddenPrefs;

/**
 * 隐藏栏的六位数字锁。
 *
 * setup=true 时走「输入两次」的设置流程；否则验证已有密码。
 * 密码只在本地保存为加盐 SHA-256，不存明文。
 */
public final class PinGateDialog extends Dialog {

    private static final int PIN_LENGTH = 6;

    private final Activity activity;
    private final boolean setup;
    private final Runnable onSuccess;
    private final StringBuilder entry = new StringBuilder();

    private boolean confirming;
    private String firstPin;
    private TextView title;
    private TextView subtitle;
    private TextView error;
    private View[] dots;

    public PinGateDialog(Activity activity, boolean setup, Runnable onSuccess) {
        super(activity, R.style.Theme_EventClock_Editor);
        this.activity = activity;
        this.setup = setup;
        this.onSuccess = onSuccess;
        build();
    }

    private void build() {
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout root = Ui.vertical(activity);
        root.setBackground(Ui.rounded(Ui.SURFACE, 26, 1, Ui.LINE));
        root.setPadding(Ui.dp(22), Ui.dp(20), Ui.dp(22), Ui.dp(14));

        TextView kicker = Ui.text(activity,
                setup ? "PRIVATE / 设置密码" : "PRIVATE / 验证密码",
                10, Ui.LIME_DEEP, Ui.SANS_BOLD);
        Ui.setLetterSpacing(kicker, 0.16f);
        root.addView(kicker);

        title = Ui.text(activity, setup ? "给隐藏栏上把锁" : "隐藏栏要密码",
                23, Ui.INK, Ui.SERIF);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        titleLp.topMargin = Ui.dp(5);
        root.addView(title, titleLp);

        subtitle = Ui.text(activity,
                setup ? "六位数字。点左上角 logo 五次后需要它。" : "输入六位数字密码。",
                11, Ui.MUTED, Ui.SANS);
        LinearLayout.LayoutParams subtitleLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        subtitleLp.topMargin = Ui.dp(5);
        root.addView(subtitle, subtitleLp);

        LinearLayout dotsRow = Ui.horizontal(activity);
        dotsRow.setGravity(Gravity.CENTER);
        dotsRow.setPadding(0, Ui.dp(20), 0, Ui.dp(4));
        root.addView(dotsRow, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        dots = new View[PIN_LENGTH];
        for (int i = 0; i < PIN_LENGTH; i++) {
            View dot = new View(activity);
            dots[i] = dot;
            LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(
                    Ui.dp(15), Ui.dp(15));
            dotLp.leftMargin = Ui.dp(5);
            dotLp.rightMargin = Ui.dp(5);
            dotsRow.addView(dot, dotLp);
        }
        updateDots();

        error = Ui.text(activity, "", 10.5f, Ui.DANGER, Ui.SANS_MEDIUM);
        error.setGravity(Gravity.CENTER);
        error.setMinHeight(Ui.dp(20));
        root.addView(error, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        addKeypad(root);

        TextView cancel = Ui.text(activity, "取消", 12, Ui.MUTED, Ui.SANS_MEDIUM);
        cancel.setGravity(Gravity.CENTER);
        cancel.setBackground(Ui.ripple(Ui.SURFACE_SOFT, 18, 0x22000000));
        LinearLayout.LayoutParams cancelLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(42));
        cancelLp.topMargin = Ui.dp(8);
        root.addView(cancel, cancelLp);
        cancel.setOnClickListener(v -> dismiss());

        setContentView(root);
        Window window = getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            window.setDimAmount(0.52f);
            window.setGravity(Gravity.CENTER);
            android.util.DisplayMetrics metrics = activity.getResources().getDisplayMetrics();
            window.setLayout(Math.round(metrics.widthPixels * 0.88f),
                    ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        setCanceledOnTouchOutside(true);
    }

    private void addKeypad(LinearLayout root) {
        String[][] keys = {
                {"1", "2", "3"},
                {"4", "5", "6"},
                {"7", "8", "9"},
                {"", "0", "⌫"}
        };
        for (String[] rowKeys : keys) {
            LinearLayout row = Ui.horizontal(activity);
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rowLp.topMargin = Ui.dp(6);
            root.addView(row, rowLp);

            for (String key : rowKeys) {
                if (key.isEmpty()) {
                    View spacer = new View(activity);
                    row.addView(spacer, new LinearLayout.LayoutParams(0, Ui.dp(58), 1f));
                    continue;
                }
                TextView button = Ui.text(activity, key,
                        "⌫".equals(key) ? 18 : 21, Ui.INK, Ui.SERIF_REGULAR);
                button.setGravity(Gravity.CENTER);
                button.setBackground(Ui.ripple(Ui.SURFACE_SOFT, 18, 0x22000000));
                LinearLayout.LayoutParams buttonLp = new LinearLayout.LayoutParams(
                        0, Ui.dp(58), 1f);
                buttonLp.leftMargin = Ui.dp(4);
                buttonLp.rightMargin = Ui.dp(4);
                row.addView(button, buttonLp);
                button.setOnClickListener(v -> onKey(key));
            }
        }
    }

    private void onKey(String key) {
        if ("⌫".equals(key)) {
            if (entry.length() > 0) {
                entry.setLength(entry.length() - 1);
                error.setText("");
                updateDots();
            }
            return;
        }
        if (entry.length() >= PIN_LENGTH) {
            return;
        }
        entry.append(key);
        error.setText("");
        updateDots();
        if (entry.length() == PIN_LENGTH) {
            submit();
        }
    }

    private void submit() {
        String pin = entry.toString();
        if (!setup) {
            if (HiddenPrefs.verifyPin(activity, pin)) {
                dismiss();
                if (onSuccess != null) {
                    onSuccess.run();
                }
            } else {
                entry.setLength(0);
                updateDots();
                error.setText("密码不对，再试一次。");
            }
            return;
        }

        if (!confirming) {
            firstPin = pin;
            confirming = true;
            entry.setLength(0);
            updateDots();
            title.setText("再输一次");
            subtitle.setText("和刚才的六位数字保持一致。");
            error.setText("");
            return;
        }

        if (!pin.equals(firstPin)) {
            firstPin = null;
            confirming = false;
            entry.setLength(0);
            updateDots();
            title.setText("给隐藏栏上把锁");
            subtitle.setText("六位数字。点左上角 logo 五次后需要它。");
            error.setText("两次不一样，重新来。");
            return;
        }

        HiddenPrefs.setPin(activity, pin);
        dismiss();
        if (onSuccess != null) {
            onSuccess.run();
        }
    }

    private void updateDots() {
        for (int i = 0; i < dots.length; i++) {
            dots[i].setBackground(i < entry.length()
                    ? Ui.circle(Ui.INK)
                    : Ui.circle(Ui.SURFACE, 1.2f, Ui.LINE));
        }
    }
}
