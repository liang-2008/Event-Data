package com.event.clock.ui;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import com.event.clock.R;
import com.event.clock.data.AppDatabase;
import com.event.clock.data.Event;
import com.event.clock.data.HiddenPrefs;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 隐藏栏：把事件搬进 / 搬出隐藏区，并控制它们能不能出现在明面上。
 *
 * 只有连续点左上角 logo 五次才能打开。默认开关是关的。
 */
public final class HiddenEventsSheet extends Dialog {

    private final Activity activity;
    private final AppDatabase database;
    private final Runnable onChanged;

    private LinearLayout listContainer;
    private TextView countLabel;
    private TextView switchState;
    private Switch showSwitch;

    public HiddenEventsSheet(Activity activity, AppDatabase database, Runnable onChanged) {
        super(activity, R.style.Theme_EventClock_Sheet);
        this.activity = activity;
        this.database = database;
        this.onChanged = onChanged;
        build();
        reload();
    }

    private void build() {
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout root = Ui.vertical(activity);
        root.setBackground(topRounded(Ui.SURFACE, 28));

        View handle = new View(activity);
        handle.setBackground(Ui.rounded(Ui.LINE, 2));
        LinearLayout.LayoutParams handleLp = new LinearLayout.LayoutParams(Ui.dp(38), Ui.dp(4));
        handleLp.gravity = Gravity.CENTER_HORIZONTAL;
        handleLp.topMargin = Ui.dp(10);
        root.addView(handle, handleLp);

        LinearLayout header = Ui.horizontal(activity);
        header.setGravity(Gravity.TOP);
        header.setPadding(Ui.dp(20), Ui.dp(14), Ui.dp(16), 0);
        root.addView(header, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout titleCol = Ui.vertical(activity);
        header.addView(titleCol, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView kicker = Ui.text(activity, "PRIVATE / 隐藏栏", 10, Ui.LIME_DEEP, Ui.SANS_BOLD);
        Ui.setLetterSpacing(kicker, 0.16f);
        titleCol.addView(kicker);

        TextView title = Ui.text(activity, "收好不想被看见的", 24, Ui.INK, Ui.SERIF);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        titleLp.topMargin = Ui.dp(4);
        titleCol.addView(title, titleLp);

        TextView subtitle = Ui.text(activity, "入口：点左上角 logo 五次。这里只负责藏，不删记录。",
                11, Ui.MUTED, Ui.SANS);
        LinearLayout.LayoutParams subtitleLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        subtitleLp.topMargin = Ui.dp(5);
        titleCol.addView(subtitle, subtitleLp);

        TextView close = Ui.pill(activity, "✕", Ui.SURFACE_SOFT, Ui.INK, 18,
                11, 6, 0x22000000);
        close.setGravity(Gravity.CENTER);
        header.addView(close, new LinearLayout.LayoutParams(Ui.dp(34), Ui.dp(34)));
        close.setOnClickListener(v -> dismiss());

        LinearLayout switchCard = Ui.vertical(activity);
        switchCard.setPadding(Ui.dp(16), Ui.dp(14), Ui.dp(14), Ui.dp(14));
        switchCard.setBackground(Ui.rounded(Ui.LIME_SOFT, 20, 1, 0xFFDDEAAF));
        LinearLayout.LayoutParams switchCardLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        switchCardLp.topMargin = Ui.dp(16);
        switchCardLp.leftMargin = Ui.dp(20);
        switchCardLp.rightMargin = Ui.dp(20);
        switchCard.setLayoutParams(switchCardLp);
        root.addView(switchCard);

        LinearLayout switchRow = Ui.horizontal(activity);
        switchRow.setGravity(Gravity.CENTER_VERTICAL);
        switchCard.addView(switchRow, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout switchText = Ui.vertical(activity);
        switchRow.addView(switchText, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView switchTitle = Ui.text(activity, "隐藏开/关", 16, Ui.INK, Ui.SANS_BOLD);
        switchText.addView(switchTitle);

        switchState = Ui.text(activity, "", 11, Ui.LIME_DEEP, Ui.SANS_MEDIUM);
        LinearLayout.LayoutParams switchStateLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        switchStateLp.topMargin = Ui.dp(3);
        switchText.addView(switchState, switchStateLp);

        showSwitch = new Switch(activity);
        showSwitch.setShowText(false);
        showSwitch.setChecked(HiddenPrefs.isShowHidden(activity));
        switchRow.addView(showSwitch, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView switchNote = Ui.text(activity,
                "开：隐藏事件也会出现在日历、事件胶囊、全览和分享里。\n关：任何公开页面都看不到它们。",
                10, Ui.INK_SOFT, Ui.SANS);
        switchNote.setLineSpacing(Ui.dp(2), 1f);
        LinearLayout.LayoutParams switchNoteLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        switchNoteLp.topMargin = Ui.dp(9);
        switchCard.addView(switchNote, switchNoteLp);

        showSwitch.setOnCheckedChangeListener((buttonView, checked) -> {
            HiddenPrefs.setShowHidden(activity, checked);
            updateSwitchState(checked);
            if (onChanged != null) {
                onChanged.run();
            }
        });
        switchCard.setOnClickListener(v -> showSwitch.toggle());
        updateSwitchState(HiddenPrefs.isShowHidden(activity));

        LinearLayout metaRow = Ui.horizontal(activity);
        metaRow.setGravity(Gravity.CENTER_VERTICAL);
        metaRow.setPadding(Ui.dp(20), Ui.dp(13), Ui.dp(20), 0);
        root.addView(metaRow, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        countLabel = Ui.text(activity, "", 10.5f, Ui.MUTED, Ui.SANS_MEDIUM);
        Ui.setLetterSpacing(countLabel, 0.06f);
        metaRow.addView(countLabel, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView changePin = Ui.pill(activity, "改密码", Ui.SURFACE_SOFT, Ui.INK, 14,
                10, 5, 0x22000000);
        metaRow.addView(changePin, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        changePin.setOnClickListener(v -> new PinGateDialog(activity, true,
                () -> Toast.makeText(activity, "密码已更新", Toast.LENGTH_SHORT).show()).show());

        ScrollView scroll = new ScrollView(activity);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setClipToPadding(false);
        scroll.setPadding(0, Ui.dp(10), 0, 0);
        LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        root.addView(scroll, scrollLp);

        listContainer = Ui.vertical(activity);
        listContainer.setPadding(Ui.dp(20), Ui.dp(4), Ui.dp(20), Ui.dp(14));
        scroll.addView(listContainer, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView footer = Ui.text(activity,
                "想要它们重新隐身，记得回来把开关关掉。\n隐藏不是删除，数据仍然只在这台手机里。",
                10, Ui.MUTED, Ui.SANS);
        footer.setGravity(Gravity.CENTER);
        footer.setLineSpacing(Ui.dp(3), 1f);
        LinearLayout.LayoutParams footerLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        footerLp.leftMargin = Ui.dp(20);
        footerLp.rightMargin = Ui.dp(20);
        footerLp.topMargin = Ui.dp(8);
        footerLp.bottomMargin = Ui.dp(18);
        root.addView(footer, footerLp);

        setContentView(root);
        Window window = getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            window.setDimAmount(0.45f);
            window.setGravity(Gravity.BOTTOM);
            android.util.DisplayMetrics metrics = activity.getResources().getDisplayMetrics();
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT,
                    Math.round(metrics.heightPixels * 0.88f));
            window.setWindowAnimations(R.style.SheetAnimation);
        }
        setCanceledOnTouchOutside(true);
    }

    private void updateSwitchState(boolean checked) {
        if (switchState == null) {
            return;
        }
        switchState.setText(checked ? "当前：开 · 外面看得见" : "当前：关 · 外面完全看不见");
    }

    private void reload() {
        if (listContainer == null) {
            return;
        }
        listContainer.removeAllViews();
        List<Event> events = database.getEvents();
        int hiddenCount = 0;
        for (Event event : events) {
            if (event.hidden) {
                hiddenCount++;
            }
        }
        countLabel.setText(events.size() + " 个事件 · " + hiddenCount + " 个在隐藏栏");

        int year = LocalDate.now().getYear();
        Map<Long, Integer> yearCounts = database.getCountsForYear(year);

        if (events.isEmpty()) {
            LinearLayout empty = Ui.vertical(activity);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(Ui.dp(14), Ui.dp(26), Ui.dp(14), Ui.dp(26));
            empty.setBackground(Ui.rounded(Ui.SURFACE_SOFT, 20));
            TextView emptyTitle = Ui.text(activity, "这里还空着。", 18, Ui.INK, Ui.SERIF);
            emptyTitle.setGravity(Gravity.CENTER);
            empty.addView(emptyTitle);
            TextView emptyText = Ui.text(activity, "先去「事件」里造一个，\n再回来把它藏起来。",
                    12, Ui.MUTED, Ui.SANS);
            emptyText.setGravity(Gravity.CENTER);
            emptyText.setLineSpacing(Ui.dp(3), 1f);
            LinearLayout.LayoutParams emptyTextLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            emptyTextLp.topMargin = Ui.dp(8);
            empty.addView(emptyText, emptyTextLp);
            listContainer.addView(empty, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            return;
        }

        for (Event event : events) {
            LinearLayout row = Ui.horizontal(activity);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(Ui.dp(12), Ui.dp(11), Ui.dp(10), Ui.dp(11));
            row.setBackground(Ui.rounded(event.hidden ? Ui.SURFACE_SOFT : Ui.SURFACE,
                    20, 1, event.hidden ? 0xFFDDEAAF : Ui.LINE));
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rowLp.bottomMargin = Ui.dp(9);
            listContainer.addView(row, rowLp);

            TextView emblem = new TextView(activity);
            emblem.setText(event.emoji);
            emblem.setTextSize(18);
            emblem.setGravity(Gravity.CENTER);
            emblem.setBackground(Ui.circle(event.color));
            row.addView(emblem, new LinearLayout.LayoutParams(Ui.dp(42), Ui.dp(42)));

            LinearLayout texts = Ui.vertical(activity);
            LinearLayout.LayoutParams textsLp = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            textsLp.leftMargin = Ui.dp(12);
            row.addView(texts, textsLp);

            TextView name = Ui.text(activity, Ui.ellipsize(event.name, 12), 15, Ui.INK, Ui.SANS_BOLD);
            texts.addView(name);

            TextView meta = Ui.text(activity,
                    (event.hidden ? "在隐藏栏" : "在明面") + " · 今年 "
                            + yearCounts.getOrDefault(event.id, 0) + " 次",
                    10.5f, Ui.MUTED, Ui.SANS);
            LinearLayout.LayoutParams metaLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            metaLp.topMargin = Ui.dp(3);
            texts.addView(meta, metaLp);

            TextView action = Ui.pill(activity, event.hidden ? "移出" : "移入",
                    event.hidden ? Ui.LIME : Ui.SURFACE_SOFT, Ui.INK, 16,
                    12, 7, 0x22000000);
            row.addView(action, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            action.setOnClickListener(v -> {
                database.setEventHidden(event.id, !event.hidden);
                reload();
                if (onChanged != null) {
                    onChanged.run();
                }
            });
        }
    }

    private static GradientDrawable topRounded(int color, float radiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        float r = Ui.dpf(radiusDp);
        drawable.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        return drawable;
    }
}
