package com.event.clock.ui;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.event.clock.R;

/**
 * 统一风格的小确认框。
 */
public final class ConfirmDialog {

    private ConfirmDialog() {
    }

    public static void show(Activity activity, String title, String message,
                            String confirmText, boolean destructive, Runnable onConfirm) {
        Dialog dialog = new Dialog(activity, R.style.Theme_EventClock_Editor);
        LinearLayout root = Ui.vertical(activity);
        root.setBackground(Ui.rounded(Ui.SURFACE, 24));
        root.setPadding(Ui.dp(22), Ui.dp(22), Ui.dp(22), Ui.dp(16));

        TextView kicker = Ui.text(activity, destructive ? "REMOVE / 移除" : "CONFIRM / 确认",
                9.5f, destructive ? Ui.DANGER : Ui.LIME_DEEP, Ui.SANS_BOLD);
        Ui.setLetterSpacing(kicker, 0.16f);
        root.addView(kicker);

        TextView titleView = Ui.text(activity, title, 21, Ui.INK, Ui.SERIF);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        titleLp.topMargin = Ui.dp(7);
        root.addView(titleView, titleLp);

        TextView messageView = Ui.text(activity, message, 13, Ui.INK_SOFT, Ui.SANS);
        messageView.setLineSpacing(Ui.dp(3), 1f);
        LinearLayout.LayoutParams messageLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        messageLp.topMargin = Ui.dp(9);
        root.addView(messageView, messageLp);

        LinearLayout buttons = Ui.horizontal(activity);
        buttons.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams buttonsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        buttonsLp.topMargin = Ui.dp(20);
        root.addView(buttons, buttonsLp);

        TextView cancel = Ui.pill(activity, "先算了", Ui.SURFACE_SOFT, Ui.INK, 20,
                18, 12, 0x22000000);
        buttons.addView(cancel, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, Ui.dp(44)));
        cancel.setOnClickListener(v -> dialog.dismiss());

        buttons.addView(new android.view.View(activity),
                new LinearLayout.LayoutParams(0, 1, 1f));

        TextView confirm = Ui.pill(activity, confirmText,
                destructive ? Ui.DANGER : Ui.LIME,
                destructive ? Ui.WHITE : Ui.INK,
                20, 18, 12, 0x33000000);
        confirm.setTypeface(Ui.SANS_BOLD);
        buttons.addView(confirm, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, Ui.dp(44)));
        confirm.setOnClickListener(v -> {
            dialog.dismiss();
            if (onConfirm != null) {
                onConfirm.run();
            }
        });

        dialog.setContentView(root);
        dialog.setCanceledOnTouchOutside(true);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            window.setDimAmount(0.5f);
            window.setGravity(Gravity.CENTER);
            android.util.DisplayMetrics metrics = activity.getResources().getDisplayMetrics();
            window.setLayout(Math.round(metrics.widthPixels * 0.86f),
                    WindowManager.LayoutParams.WRAP_CONTENT);
            window.setWindowAnimations(R.style.EditorAnimation);
        }
        dialog.show();
    }
}
