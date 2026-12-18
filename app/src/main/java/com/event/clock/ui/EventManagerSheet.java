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
import android.widget.TextView;
import android.widget.Toast;

import com.event.clock.R;
import com.event.clock.data.AppDatabase;
import com.event.clock.data.Event;
import com.event.clock.data.EventVisibility;
import com.event.clock.data.HiddenPrefs;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 事件簿：管理自定义事件。
 */
public final class EventManagerSheet extends Dialog {

    private static final int MAX_EVENTS = 12;

    private final Activity activity;
    private final AppDatabase database;
    private final Runnable onChanged;

    private LinearLayout listContainer;
    private TextView countLabel;

    public EventManagerSheet(Activity activity, AppDatabase database, Runnable onChanged) {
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

        TextView kicker = Ui.text(activity, "EVENTS / 事件簿", 10, Ui.LIME_DEEP, Ui.SANS_BOLD);
        Ui.setLetterSpacing(kicker, 0.16f);
        titleCol.addView(kicker);

        TextView title = Ui.text(activity, "你都在记录什么", 24, Ui.INK, Ui.SERIF);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        titleLp.topMargin = Ui.dp(4);
        titleCol.addView(title, titleLp);

        TextView subtitle = Ui.text(activity, "一个事件一种颜色，最多 12 个。", 12, Ui.MUTED, Ui.SANS);
        LinearLayout.LayoutParams subtitleLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        subtitleLp.topMargin = Ui.dp(5);
        titleCol.addView(subtitle, subtitleLp);

        TextView close = Ui.pill(activity, "✕", Ui.SURFACE_SOFT, Ui.INK, 18,
                11, 6, 0x22000000);
        close.setGravity(Gravity.CENTER);
        header.addView(close, new LinearLayout.LayoutParams(Ui.dp(34), Ui.dp(34)));
        close.setOnClickListener(v -> dismiss());

        LinearLayout metaRow = Ui.horizontal(activity);
        metaRow.setGravity(Gravity.CENTER_VERTICAL);
        metaRow.setPadding(Ui.dp(20), Ui.dp(12), Ui.dp(20), 0);
        root.addView(metaRow, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        countLabel = Ui.text(activity, "", 10.5f, Ui.MUTED, Ui.SANS_MEDIUM);
        Ui.setLetterSpacing(countLabel, 0.06f);
        metaRow.addView(countLabel, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView hint = Ui.text(activity, "颜色越深，责任越大", 10.5f, Ui.MUTED, Ui.SANS);
        metaRow.addView(hint);

        ScrollView scroll = new ScrollView(activity);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setClipToPadding(false);
        scroll.setPadding(0, Ui.dp(10), 0, 0);
        LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        root.addView(scroll, scrollLp);

        listContainer = Ui.vertical(activity);
        listContainer.setPadding(Ui.dp(20), Ui.dp(6), Ui.dp(20), Ui.dp(14));
        scroll.addView(listContainer, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout footer = Ui.vertical(activity);
        footer.setPadding(Ui.dp(20), Ui.dp(8), Ui.dp(20), Ui.dp(18));
        footer.setBackgroundColor(Ui.SURFACE);
        root.addView(footer, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView add = Ui.text(activity, "＋  造一个新的怪事件", 14, Ui.INK, Ui.SANS_BOLD);
        add.setGravity(Gravity.CENTER);
        add.setBackground(Ui.ripple(Ui.LIME, 22, 0x33000000));
        footer.addView(add, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(50)));
        add.setOnClickListener(v -> openEditor(null));

        TextView note = Ui.text(activity, "数据只住在这台手机里。删掉，就真的删掉了。",
                10.5f, Ui.MUTED, Ui.SANS);
        note.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams noteLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        noteLp.topMargin = Ui.dp(10);
        footer.addView(note, noteLp);

        setContentView(root);
        Window window = getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            window.setDimAmount(0.45f);
            window.setGravity(Gravity.BOTTOM);
            android.util.DisplayMetrics metrics = activity.getResources().getDisplayMetrics();
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT,
                    Math.round(metrics.heightPixels * 0.84f));
            window.setWindowAnimations(R.style.SheetAnimation);
        }
        setCanceledOnTouchOutside(true);
    }

    private void reload() {
        if (listContainer == null) {
            return;
        }
        listContainer.removeAllViews();
        List<Event> events = EventVisibility.visible(database.getEvents(),
                HiddenPrefs.isShowHidden(activity));
        countLabel.setText(events.size() + " / " + MAX_EVENTS + "  个事件");
        int year = LocalDate.now().getYear();
        Map<Long, Integer> yearCounts = database.getCountsForYear(year);

        if (events.isEmpty()) {
            LinearLayout empty = Ui.vertical(activity);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(Ui.dp(14), Ui.dp(26), Ui.dp(14), Ui.dp(26));
            empty.setBackground(Ui.rounded(Ui.SURFACE_SOFT, 20));
            TextView emptyTitle = Ui.text(activity, "事件簿空白。", 18, Ui.INK, Ui.SERIF);
            emptyTitle.setGravity(Gravity.CENTER);
            empty.addView(emptyTitle);
            TextView emptyText = Ui.text(activity, "日历现在是一张白纸，\n去造一个怪事件吧。",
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
            row.setBackground(Ui.rippleStroke(Ui.SURFACE, 20, 1, Ui.LINE, 0x10000000));
            row.setClickable(true);
            row.setOnClickListener(v -> openEditor(event));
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
                    "今年 " + yearCounts.getOrDefault(event.id, 0) + " 次 · 一个颜色，一种怪"
                            + (event.hidden ? " · 已隐藏" : ""),
                    10.5f, Ui.MUTED, Ui.SANS);
            LinearLayout.LayoutParams metaLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            metaLp.topMargin = Ui.dp(3);
            texts.addView(meta, metaLp);

            TextView edit = Ui.pill(activity, "改", Ui.SURFACE_SOFT, Ui.INK, 16,
                    11, 7, 0x22000000);
            row.addView(edit, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            edit.setOnClickListener(v -> openEditor(event));

            TextView delete = Ui.pill(activity, "删", Ui.SURFACE, Ui.DANGER, 16,
                    10, 7, 0x22000000);
            LinearLayout.LayoutParams deleteLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            deleteLp.leftMargin = Ui.dp(5);
            row.addView(delete, deleteLp);
            delete.setOnClickListener(v -> confirmDelete(event));
        }
    }

    private void openEditor(Event existing) {
        if (existing == null && database.getEventCount() >= MAX_EVENTS) {
            Toast.makeText(activity, "最多只能养 12 个事件，日历会累。", Toast.LENGTH_SHORT).show();
            return;
        }
        EventEditorDialog dialog = new EventEditorDialog(activity, database, existing, () -> {
            reload();
            if (onChanged != null) {
                onChanged.run();
            }
        });
        dialog.show();
    }

    private void confirmDelete(Event event) {
        ConfirmDialog.show(activity,
                "删掉「" + event.name + "」？",
                "它在日历上的所有记录会一起消失，没有回收站，也没有后悔药。",
                "删掉它", true,
                () -> {
                    database.deleteEvent(event.id);
                    reload();
                    if (onChanged != null) {
                        onChanged.run();
                    }
                });
    }

    private static GradientDrawable topRounded(int color, float radiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        float r = Ui.dpf(radiusDp);
        drawable.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        return drawable;
    }
}
