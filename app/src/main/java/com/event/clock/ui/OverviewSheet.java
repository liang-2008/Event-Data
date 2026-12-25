package com.event.clock.ui;

import android.app.Activity;
import android.app.Dialog;
import android.content.ClipData;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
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
import com.event.clock.data.RecordEntry;
import com.event.clock.data.StatsReport;
import com.event.clock.share.ShareFileProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/**
 * 全览：本月 / 今年的记录次数、事件排行、年度称号、怪奇档案。
 */
public final class OverviewSheet extends Dialog {

    private final Activity activity;
    private final AppDatabase database;
    private final StatsReport report;

    private ScrollView scroll;
    private LinearLayout body;
    private boolean yearMode = false;

    public OverviewSheet(Activity activity, AppDatabase database) {
        super(activity, R.style.Theme_EventClock_Sheet);
        this.activity = activity;
        this.database = database;
        LocalDate today = LocalDate.now();
        YearMonth month = YearMonth.from(today);
        List<Event> events = EventVisibility.visible(database.getEvents(),
                HiddenPrefs.isShowHidden(activity));
        List<RecordEntry> records = database.getRecordsForYear(today.getYear());
        this.report = StatsReport.build(month, events, records, today);
        build();
        render();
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
        header.setPadding(Ui.dp(20), Ui.dp(14), Ui.dp(16), Ui.dp(2));
        root.addView(header, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout titleCol = Ui.vertical(activity);
        header.addView(titleCol, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView kicker = Ui.text(activity, "OVERVIEW / 全览", 10, Ui.LIME_DEEP, Ui.SANS_BOLD);
        Ui.setLetterSpacing(kicker, 0.16f);
        titleCol.addView(kicker);

        TextView title = Ui.text(activity, "把日子翻个底朝天", 24, Ui.INK, Ui.SERIF);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        titleLp.topMargin = Ui.dp(4);
        titleCol.addView(title, titleLp);

        TextView close = Ui.pill(activity, "✕", Ui.SURFACE_SOFT, Ui.INK, 18,
                11, 6, 0x22000000);
        close.setGravity(Gravity.CENTER);
        header.addView(close, new LinearLayout.LayoutParams(Ui.dp(34), Ui.dp(34)));
        close.setOnClickListener(v -> dismiss());

        scroll = new ScrollView(activity);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setClipToPadding(false);
        scroll.setPadding(0, Ui.dp(8), 0, 0);
        root.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        body = Ui.vertical(activity);
        body.setPadding(Ui.dp(20), 0, Ui.dp(20), Ui.dp(16));
        scroll.addView(body, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout footer = Ui.horizontal(activity);
        footer.setGravity(Gravity.CENTER_VERTICAL);
        footer.setPadding(Ui.dp(20), Ui.dp(10), Ui.dp(20), Ui.dp(16));
        footer.setBackgroundColor(Ui.SURFACE);
        root.addView(footer, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView note = Ui.text(activity, "数据只住在本机", 10.5f, Ui.MUTED, Ui.SANS);
        footer.addView(note, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView share = Ui.pill(activity, "分享战报 ↗", Ui.INK, Ui.LIME, 22,
                18, 12, 0x33FFFFFF);
        share.setTypeface(Ui.SANS_BOLD);
        footer.addView(share, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, Ui.dp(46)));
        share.setOnClickListener(v -> shareReport());

        setContentView(root);
        Window window = getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            window.setDimAmount(0.45f);
            window.setGravity(Gravity.BOTTOM);
            android.util.DisplayMetrics metrics = activity.getResources().getDisplayMetrics();
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT,
                    Math.round(metrics.heightPixels * 0.9f));
            window.setWindowAnimations(R.style.SheetAnimation);
        }
        setCanceledOnTouchOutside(true);
    }

    private void render() {
        if (body == null) {
            return;
        }
        int oldScroll = scroll.getScrollY();
        body.removeAllViews();
        fillReport(body, false);
        scroll.post(() -> scroll.scrollTo(0, oldScroll));
    }

    private void fillReport(LinearLayout target, boolean forShare) {
        target.addView(buildHero(forShare));
        target.addView(sectionHeader("事件现场", yearMode ? "看今年 · 也留着本月" : "看本月 · 也留着今年",
                true));

        int maxSelected = 1;
        for (Event event : report.sortedEvents) {
            maxSelected = Math.max(maxSelected, selectedCount(event));
        }
        if (report.sortedEvents.isEmpty()) {
            target.addView(buildEmptyEvents());
        } else {
            for (Event event : report.sortedEvents) {
                target.addView(buildEventRow(event, maxSelected));
            }
        }

        target.addView(sectionHeader("年度称号", "由今年的痕迹颁发", true));
        target.addView(buildTitleCard());

        target.addView(sectionHeader("怪奇档案", "一些没什么用但挺好玩的事实", true));
        target.addView(buildStatsGrid());

        target.addView(sectionHeader("这一年的节奏", "每个月留下了多少痕迹", true));
        target.addView(buildYearChart());
    }

    private View buildHero(boolean forShare) {
        LinearLayout hero = Ui.vertical(activity);
        hero.setBackground(Ui.rounded(Ui.INK, 24));
        hero.setPadding(Ui.dp(18), Ui.dp(16), Ui.dp(18), Ui.dp(16));
        LinearLayout.LayoutParams heroLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        heroLp.bottomMargin = Ui.dp(6);
        hero.setLayoutParams(heroLp);

        LinearLayout top = Ui.horizontal(activity);
        top.setGravity(Gravity.CENTER_VERTICAL);
        hero.addView(top, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView kicker = Ui.text(activity,
                yearMode ? report.year + " / 年度观察" : report.year + " / " + report.month.getMonthValue() + "月观察",
                9.5f, Ui.alpha(Ui.WHITE, 170), Ui.SANS_BOLD);
        Ui.setLetterSpacing(kicker, 0.12f);
        top.addView(kicker, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        if (forShare) {
            TextView badge = Ui.text(activity, yearMode ? "今年" : "本月",
                    11, Ui.INK, Ui.SANS_BOLD);
            badge.setGravity(Gravity.CENTER);
            badge.setBackground(Ui.rounded(Ui.LIME, 14));
            top.addView(badge, new LinearLayout.LayoutParams(Ui.dp(48), Ui.dp(28)));
        } else {
            LinearLayout toggle = Ui.horizontal(activity);
            toggle.setPadding(Ui.dp(3), Ui.dp(3), Ui.dp(3), Ui.dp(3));
            toggle.setBackground(Ui.rounded(0xFF2A2530, 16));
            top.addView(toggle, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            TextView monthButton = toggleButton("本月", !yearMode);
            toggle.addView(monthButton, new LinearLayout.LayoutParams(
                    Ui.dp(48), Ui.dp(28)));
            monthButton.setOnClickListener(v -> {
                if (yearMode) {
                    yearMode = false;
                    render();
                }
            });

            TextView yearButton = toggleButton("今年", yearMode);
            LinearLayout.LayoutParams yearButtonLp = new LinearLayout.LayoutParams(
                    Ui.dp(48), Ui.dp(28));
            yearButtonLp.leftMargin = Ui.dp(2);
            toggle.addView(yearButton, yearButtonLp);
            yearButton.setOnClickListener(v -> {
                if (!yearMode) {
                    yearMode = true;
                    render();
                }
            });
        }

        LinearLayout numberRow = Ui.horizontal(activity);
        numberRow.setGravity(Gravity.BOTTOM);
        LinearLayout.LayoutParams numberRowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        numberRowLp.topMargin = Ui.dp(10);
        hero.addView(numberRow, numberRowLp);

        int bigNumber = yearMode ? report.yearTotal : report.monthTotal;
        TextView total = Ui.text(activity, String.valueOf(bigNumber), 52, Ui.LIME, Ui.SERIF);
        total.setIncludeFontPadding(false);
        numberRow.addView(total);

        TextView unit = Ui.text(activity, "次记录", 12, Ui.alpha(Ui.WHITE, 210), Ui.SANS_MEDIUM);
        LinearLayout.LayoutParams unitLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        unitLp.leftMargin = Ui.dp(8);
        unitLp.bottomMargin = Ui.dp(11);
        numberRow.addView(unit, unitLp);

        View spacer = new View(activity);
        numberRow.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1f));

        TextView period = Ui.text(activity,
                yearMode ? report.year + " 全年" : report.month.getMonthValue() + " 月",
                11, Ui.alpha(Ui.WHITE, 160), Ui.SANS);
        LinearLayout.LayoutParams periodLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        periodLp.bottomMargin = Ui.dp(8);
        numberRow.addView(period, periodLp);

        LinearLayout metrics = Ui.horizontal(activity);
        LinearLayout.LayoutParams metricsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        metricsLp.topMargin = Ui.dp(13);
        hero.addView(metrics, metricsLp);

        int monthAttendance = Math.round(report.monthActiveDays * 100f
                / report.month.lengthOfMonth());
        metrics.addView(heroMetric(yearMode ? String.valueOf(report.yearActiveDays) : String.valueOf(report.monthActiveDays),
                "天有痕迹"), metricLp(true));
        metrics.addView(heroMetric(
                (yearMode ? report.yearAttendancePercent : monthAttendance) + "%",
                yearMode ? "年度出勤率" : "本月出勤率"), metricLp(false));
        metrics.addView(heroMetric(report.longestStreak + " 天",
                "年度最长连击"), metricLp(false));

        return hero;
    }

    private LinearLayout.LayoutParams metricLp(boolean first) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        if (!first) {
            lp.leftMargin = Ui.dp(8);
        }
        return lp;
    }

    private View heroMetric(String value, String label) {
        LinearLayout box = Ui.vertical(activity);
        box.setPadding(Ui.dp(10), Ui.dp(8), Ui.dp(10), Ui.dp(8));
        box.setBackground(Ui.rounded(0xFF2A2530, 13));
        TextView valueView = Ui.text(activity, value, 18, Ui.WHITE, Ui.SERIF);
        box.addView(valueView);
        TextView labelView = Ui.text(activity, label, 9.5f, Ui.alpha(Ui.WHITE, 150), Ui.SANS);
        LinearLayout.LayoutParams labelLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        labelLp.topMargin = Ui.dp(2);
        box.addView(labelView, labelLp);
        return box;
    }

    private TextView toggleButton(String label, boolean selected) {
        TextView view = Ui.text(activity, label, 11, selected ? Ui.INK : Ui.alpha(Ui.WHITE, 170),
                selected ? Ui.SANS_BOLD : Ui.SANS_MEDIUM);
        view.setGravity(Gravity.CENTER);
        if (selected) {
            view.setBackground(Ui.rounded(Ui.LIME, 14));
        }
        view.setClickable(true);
        view.setFocusable(true);
        return view;
    }

    private int selectedCount(Event event) {
        return yearMode
                ? report.yearCounts.getOrDefault(event.id, 0)
                : report.monthCounts.getOrDefault(event.id, 0);
    }

    private View sectionHeader(String title, String note, boolean withTopMargin) {
        LinearLayout row = Ui.horizontal(activity);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = withTopMargin ? Ui.dp(18) : Ui.dp(4);
        row.setLayoutParams(lp);

        TextView titleView = Ui.text(activity, title, 16, Ui.INK, Ui.SANS_BOLD);
        row.addView(titleView, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView noteView = Ui.text(activity, note, 10, Ui.MUTED, Ui.SANS);
        row.addView(noteView);
        return row;
    }

    private View buildEventRow(Event event, int maxSelected) {
        LinearLayout row = Ui.horizontal(activity);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.dp(13), Ui.dp(12), Ui.dp(13), Ui.dp(12));
        row.setBackground(Ui.rounded(Ui.SURFACE_SOFT, 18));
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rowLp.topMargin = Ui.dp(8);
        row.setLayoutParams(rowLp);

        TextView emblem = new TextView(activity);
        emblem.setText(event.emoji);
        emblem.setGravity(Gravity.CENTER);
        emblem.setTextSize(17);
        emblem.setBackground(Ui.circle(event.color));
        row.addView(emblem, new LinearLayout.LayoutParams(Ui.dp(36), Ui.dp(36)));

        LinearLayout middle = Ui.vertical(activity);
        LinearLayout.LayoutParams middleLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        middleLp.leftMargin = Ui.dp(11);
        row.addView(middle, middleLp);

        TextView name = Ui.text(activity, Ui.ellipsize(event.name, 9), 14, Ui.INK, Ui.SANS_BOLD);
        middle.addView(name);

        LinearLayout bar = Ui.horizontal(activity);
        bar.setBackground(Ui.rounded(Ui.PAPER_DEEP, 3));
        LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(6));
        barLp.topMargin = Ui.dp(7);
        middle.addView(bar, barLp);
        int selected = selectedCount(event);
        float ratio = selected <= 0 ? 0.025f : Math.max(0.05f, selected / (float) maxSelected);
        View fill = new View(activity);
        fill.setBackground(Ui.rounded(event.color, 3));
        bar.addView(fill, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, ratio));
        View rest = new View(activity);
        bar.addView(rest, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT,
                Math.max(0.01f, 1f - ratio)));

        LinearLayout counts = Ui.horizontal(activity);
        counts.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(counts, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        counts.addView(countColumn("本月", report.monthCounts.getOrDefault(event.id, 0)));
        View divider = new View(activity);
        divider.setBackgroundColor(Ui.LINE);
        LinearLayout.LayoutParams dividerLp = new LinearLayout.LayoutParams(
                Math.max(1, Ui.dp(0.7f)), Ui.dp(28));
        dividerLp.leftMargin = Ui.dp(9);
        dividerLp.rightMargin = Ui.dp(9);
        counts.addView(divider, dividerLp);
        counts.addView(countColumn("今年", report.yearCounts.getOrDefault(event.id, 0)));

        return row;
    }

    private View countColumn(String label, int count) {
        LinearLayout box = Ui.vertical(activity);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView countView = Ui.text(activity, String.valueOf(count), 17, Ui.INK, Ui.SERIF);
        countView.setGravity(Gravity.CENTER_HORIZONTAL);
        // 不用 setSingleLine：它会把 TextView 变成横向滚动，在离屏生成分享长图时
        // 文字会整块画不出来。maxLines=1 在界面和长图里都能正常绘制。
        countView.setMaxLines(1);
        // 竖排 LinearLayout 的默认子布局宽度是 MATCH_PARENT；
        // 如果这里不显式 wrap_content，数字列会被下面的「本月」标签撑窄，
        // 22、100 这类较宽的数字会被截断。
        box.addView(countView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        TextView labelView = Ui.text(activity, label, 9, Ui.MUTED, Ui.SANS);
        labelView.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams labelLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        labelLp.topMargin = Ui.dp(1);
        box.addView(labelView, labelLp);
        return box;
    }

    private View buildEmptyEvents() {
        LinearLayout empty = Ui.vertical(activity);
        empty.setGravity(Gravity.CENTER);
        empty.setPadding(Ui.dp(14), Ui.dp(22), Ui.dp(14), Ui.dp(22));
        empty.setBackground(Ui.rounded(Ui.SURFACE_SOFT, 18));
        TextView title = Ui.text(activity, "事件簿还是空的。", 17, Ui.INK, Ui.SERIF);
        title.setGravity(Gravity.CENTER);
        empty.addView(title);
        TextView desc = Ui.text(activity, "关掉全览，去「事件」里造一个。", 11.5f, Ui.MUTED, Ui.SANS);
        desc.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams descLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        descLp.topMargin = Ui.dp(5);
        empty.addView(desc, descLp);
        return empty;
    }

    private View buildTitleCard() {
        LinearLayout card = Ui.horizontal(activity);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(Ui.dp(18), Ui.dp(17), Ui.dp(16), Ui.dp(17));
        card.setBackground(Ui.rounded(Ui.LIME, 22));
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardLp.topMargin = Ui.dp(8);
        card.setLayoutParams(cardLp);

        LinearLayout texts = Ui.vertical(activity);
        card.addView(texts, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView kicker = Ui.text(activity, report.year + " 年度称号", 9, Ui.LIME_DEEP, Ui.SANS_BOLD);
        Ui.setLetterSpacing(kicker, 0.12f);
        texts.addView(kicker);

        TextView title = Ui.text(activity, report.annualTitle, 25, Ui.INK, Ui.SERIF);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        titleLp.topMargin = Ui.dp(3);
        texts.addView(title, titleLp);

        TextView desc = Ui.text(activity, report.annualTitleDesc, 11, Ui.INK_SOFT, Ui.SANS);
        desc.setLineSpacing(Ui.dp(2), 1f);
        LinearLayout.LayoutParams descLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        descLp.topMargin = Ui.dp(5);
        texts.addView(desc, descLp);

        TextView stamp = new TextView(activity);
        stamp.setText("👁");
        stamp.setTextSize(30);
        stamp.setGravity(Gravity.CENTER);
        stamp.setBackground(Ui.circle(0x33FFFFFF, 1, Ui.alpha(Ui.INK, 100)));
        LinearLayout.LayoutParams stampLp = new LinearLayout.LayoutParams(Ui.dp(52), Ui.dp(52));
        stampLp.leftMargin = Ui.dp(12);
        card.addView(stamp, stampLp);
        return card;
    }

    private View buildStatsGrid() {
        LinearLayout grid = Ui.vertical(activity);
        LinearLayout.LayoutParams gridLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        gridLp.topMargin = Ui.dp(8);
        grid.setLayoutParams(gridLp);

        LinearLayout row1 = Ui.horizontal(activity);
        grid.addView(row1);
        row1.addView(statCell("最长连击", report.longestStreak + " 天", "一天不落的那种", false),
                statCellLp(true));
        row1.addView(statCell("最常出勤", report.topWeekday, "今年最给你面子的星期", false),
                statCellLp(false));

        LinearLayout row2 = Ui.horizontal(activity);
        LinearLayout.LayoutParams row2Lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        row2Lp.topMargin = Ui.dp(8);
        grid.addView(row2, row2Lp);
        row2.addView(statCell("单日最多", report.busiestDayCount + " 件",
                report.busiestDayLabel, false), statCellLp(true));
        row2.addView(statCell("年度出勤", report.yearAttendancePercent + "%",
                "今年已经过了 " + LocalDate.now().getDayOfYear() + " 天", true),
                statCellLp(false));
        return grid;
    }

    private LinearLayout.LayoutParams statCellLp(boolean first) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        if (!first) {
            lp.leftMargin = Ui.dp(8);
        }
        return lp;
    }

    private View statCell(String label, String value, String note, boolean accent) {
        LinearLayout cell = Ui.vertical(activity);
        cell.setPadding(Ui.dp(13), Ui.dp(12), Ui.dp(13), Ui.dp(12));
        cell.setBackground(accent
                ? Ui.rounded(0xFFF5FACF, 18, 1, 0xFFDDEAAF)
                : Ui.rounded(Ui.SURFACE_SOFT, 18));
        TextView labelView = Ui.text(activity, label, 9.5f, Ui.MUTED, Ui.SANS_MEDIUM);
        Ui.setLetterSpacing(labelView, 0.08f);
        cell.addView(labelView);
        TextView valueView = Ui.text(activity, value, 20, Ui.INK, Ui.SERIF);
        LinearLayout.LayoutParams valueLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        valueLp.topMargin = Ui.dp(4);
        cell.addView(valueView, valueLp);
        TextView noteView = Ui.text(activity, note, 9.5f, Ui.MUTED, Ui.SANS);
        LinearLayout.LayoutParams noteLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        noteLp.topMargin = Ui.dp(2);
        cell.addView(noteView, noteLp);
        return cell;
    }

    private View buildYearChart() {
        LinearLayout card = Ui.vertical(activity);
        card.setPadding(Ui.dp(13), Ui.dp(12), Ui.dp(13), Ui.dp(10));
        card.setBackground(Ui.rounded(Ui.SURFACE_SOFT, 20));
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardLp.topMargin = Ui.dp(8);
        card.setLayoutParams(cardLp);

        MonthBarsView chart = new MonthBarsView(activity, report.monthlyTotals,
                LocalDate.now().getMonthValue());
        card.addView(chart, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(118)));

        int peakMonth = 1;
        int peak = 0;
        for (int i = 0; i < report.monthlyTotals.length; i++) {
            if (report.monthlyTotals[i] > peak) {
                peak = report.monthlyTotals[i];
                peakMonth = i + 1;
            }
        }
        TextView caption = Ui.text(activity, peak == 0
                        ? "还没有起伏，全年安静。"
                        : "最忙的是 " + peakMonth + " 月 · " + peak + " 次记录",
                10.5f, Ui.MUTED, Ui.SANS);
        LinearLayout.LayoutParams captionLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        captionLp.topMargin = Ui.dp(2);
        card.addView(caption, captionLp);
        return card;
    }

    /**
     * 生成一张和全览页同款的长图。用 360dp 宽排版，再放大到 1080px，
     * 这样在手机上排版稳定，拿到社交软件里也不会糊。
     */
    private View buildPoster() {
        LinearLayout poster = Ui.vertical(activity);
        poster.setBackgroundColor(Ui.PAPER);
        poster.setPadding(Ui.dp(20), Ui.dp(24), Ui.dp(20), Ui.dp(20));

        TextView kicker = Ui.text(activity, "日怪 / DAY MONSTER", 10, Ui.LIME_DEEP, Ui.SANS_BOLD);
        Ui.setLetterSpacing(kicker, 0.16f);
        poster.addView(kicker);

        TextView title = Ui.text(activity, "把日子翻个底朝天", 27, Ui.INK, Ui.SERIF);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        titleLp.topMargin = Ui.dp(4);
        poster.addView(title, titleLp);

        TextView subtitle = Ui.text(activity,
                report.year + " 年 " + report.month.getMonthValue() + " 月 · OVERVIEW / 全览",
                10.5f, Ui.MUTED, Ui.SANS_MEDIUM);
        Ui.setLetterSpacing(subtitle, 0.04f);
        LinearLayout.LayoutParams subtitleLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        subtitleLp.topMargin = Ui.dp(6);
        poster.addView(subtitle, subtitleLp);

        poster.addView(Ui.spacer(activity, 16));
        fillReport(poster, true);
        poster.addView(buildPosterFooter());
        return poster;
    }

    private View buildPosterFooter() {
        LinearLayout footer = Ui.vertical(activity);
        LinearLayout.LayoutParams footerLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        footerLp.topMargin = Ui.dp(22);
        footer.setLayoutParams(footerLp);

        View line = new View(activity);
        line.setBackgroundColor(Ui.LINE);
        footer.addView(line, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Ui.dp(0.8f))));

        LinearLayout brand = Ui.horizontal(activity);
        brand.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams brandLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        brandLp.topMargin = Ui.dp(12);
        footer.addView(brand, brandLp);

        TextView emblem = new TextView(activity);
        emblem.setText("👁");
        emblem.setTextSize(15);
        emblem.setGravity(Gravity.CENTER);
        emblem.setBackground(Ui.circle(Ui.LIME));
        brand.addView(emblem, new LinearLayout.LayoutParams(Ui.dp(34), Ui.dp(34)));

        LinearLayout brandText = Ui.vertical(activity);
        LinearLayout.LayoutParams brandTextLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        brandTextLp.leftMargin = Ui.dp(10);
        brand.addView(brandText, brandTextLp);

        TextView name = Ui.text(activity, "日怪 · DAY MONSTER", 9.5f, Ui.INK, Ui.SANS_BOLD);
        Ui.setLetterSpacing(name, 0.08f);
        brandText.addView(name);

        TextView tagline = Ui.text(activity, "把奇怪的每一天，收进日历。", 9, Ui.MUTED, Ui.SANS);
        LinearLayout.LayoutParams taglineLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        taglineLp.topMargin = Ui.dp(2);
        brandText.addView(tagline, taglineLp);

        TextView period = Ui.text(activity,
                report.year + "." + String.format(java.util.Locale.ROOT, "%02d",
                        report.month.getMonthValue()),
                9.5f, Ui.MUTED, Ui.MONO);
        brand.addView(period);

        TextView repository = Ui.text(activity,
                "github.com/liang-2008/Event-Data", 8.5f, Ui.MUTED, Ui.MONO);
        LinearLayout.LayoutParams repositoryLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        repositoryLp.topMargin = Ui.dp(9);
        footer.addView(repository, repositoryLp);
        return footer;
    }

    private Bitmap buildShareBitmap() {
        View poster = buildPoster();
        int width = Ui.dp(360);
        poster.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        int height = poster.getMeasuredHeight();
        if (height <= 0) {
            throw new IllegalStateException("战报高度异常");
        }
        poster.layout(0, 0, width, height);

        Bitmap raw = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(raw);
        canvas.drawColor(Ui.PAPER);
        poster.draw(canvas);

        int outputWidth = 1080;
        if (width == outputWidth) {
            return raw;
        }
        int outputHeight = Math.max(1, Math.round(height * (outputWidth / (float) width)));
        Bitmap scaled = Bitmap.createScaledBitmap(raw, outputWidth, outputHeight, true);
        raw.recycle();
        return scaled;
    }

    private File writeShareImage(Bitmap bitmap) throws IOException {
        File directory = new File(activity.getCacheDir(), "share");
        if (!directory.isDirectory() && !directory.mkdirs()) {
            throw new IOException("无法创建缓存目录");
        }

        File[] oldFiles = directory.listFiles();
        if (oldFiles != null) {
            long cutoff = System.currentTimeMillis() - 24L * 60L * 60L * 1000L;
            for (File old : oldFiles) {
                if (old.isFile() && old.lastModified() < cutoff) {
                    // 只清理自己产生的旧战报，避免缓存无限长大。
                    old.delete();
                }
            }
        }

        File file = new File(directory, "riguai-report-" + System.currentTimeMillis() + ".png");
        try (FileOutputStream output = new FileOutputStream(file)) {
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                throw new IOException("PNG 编码失败");
            }
        }
        return file;
    }

    private void shareReport() {
        Bitmap bitmap = null;
        try {
            bitmap = buildShareBitmap();
            File file = writeShareImage(bitmap);
            Uri uri = ShareFileProvider.uriFor(activity, file);

            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("image/png");
            send.putExtra(Intent.EXTRA_STREAM, uri);
            send.putExtra(Intent.EXTRA_SUBJECT, activity.getString(R.string.share_subject));
            send.putExtra(Intent.EXTRA_TEXT, "日怪 · " + report.year + " 年 "
                    + report.month.getMonthValue() + " 月战报");
            send.setClipData(ClipData.newRawUri("日怪战报", uri));
            send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            activity.startActivity(Intent.createChooser(send,
                    activity.getString(R.string.share_chooser)));
        } catch (Exception e) {
            Toast.makeText(activity, "战报图片没生成出来，再试一次", Toast.LENGTH_SHORT).show();
        } finally {
            if (bitmap != null) {
                bitmap.recycle();
            }
        }
    }

    private static GradientDrawable topRounded(int color, float radiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        float r = Ui.dpf(radiusDp);
        drawable.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        return drawable;
    }

    /**
     * 十二个月的小柱状图。没有第三方库，画起来也很轻。
     */
    private static final class MonthBarsView extends View {
        private final int[] values;
        private final int currentMonth;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();

        MonthBarsView(Activity context, int[] values, int currentMonth) {
            super(context);
            this.values = values;
            this.currentMonth = currentMonth;
            labelPaint.setTextAlign(Paint.Align.CENTER);
            labelPaint.setTextSize(Ui.sp(8.5f));
            labelPaint.setTypeface(Ui.SANS);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float left = Ui.dpf(2);
            float right = getWidth() - Ui.dpf(2);
            float top = Ui.dpf(14);
            float bottom = getHeight() - Ui.dpf(17);
            float slot = (right - left) / 12f;
            float barWidth = slot * 0.52f;
            int max = 1;
            int peakMonth = 1;
            for (int i = 0; i < 12; i++) {
                if (values[i] > max) {
                    max = values[i];
                }
                if (values[i] > values[peakMonth - 1]) {
                    peakMonth = i + 1;
                }
            }
            float baseY = bottom;
            final float labelSize = Ui.sp(8.5f);
            for (int i = 0; i < 12; i++) {
                float cx = left + slot * i + slot / 2f;
                float h = values[i] == 0 ? Ui.dpf(2) : (bottom - top) * values[i] / max;
                if (h < Ui.dpf(3)) {
                    h = Ui.dpf(3);
                }
                rect.set(cx - barWidth / 2f, baseY - h, cx + barWidth / 2f, baseY);
                if (i + 1 == currentMonth) {
                    paint.setColor(Ui.LIME);
                    canvas.drawRoundRect(rect, Ui.dpf(3), Ui.dpf(3), paint);
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(Ui.dpf(1.2f));
                    paint.setColor(Ui.INK);
                    canvas.drawRoundRect(rect, Ui.dpf(3), Ui.dpf(3), paint);
                    paint.setStyle(Paint.Style.FILL);
                } else if (i + 1 == peakMonth && max > 0) {
                    paint.setColor(Ui.INK);
                    canvas.drawRoundRect(rect, Ui.dpf(3), Ui.dpf(3), paint);
                } else {
                    paint.setColor(Ui.PAPER_DEEP);
                    canvas.drawRoundRect(rect, Ui.dpf(3), Ui.dpf(3), paint);
                }
                labelPaint.setColor(i + 1 == currentMonth ? Ui.INK : Ui.MUTED);
                labelPaint.setTypeface(i + 1 == currentMonth ? Ui.SANS_MEDIUM : Ui.SANS);
                labelPaint.setTextSize(labelSize);
                canvas.drawText(String.valueOf(i + 1), cx, getHeight() - Ui.dpf(3), labelPaint);
                if (i + 1 == peakMonth && max > 0 && values[i] > 0) {
                    String peakLabel = String.valueOf(values[i]);
                    labelPaint.setColor(Ui.INK);
                    labelPaint.setTypeface(Ui.SANS_BOLD);
                    labelPaint.setTextSize(labelSize);
                    float maxWidth = Math.max(Ui.dpf(5), slot - Ui.dpf(3));
                    float textWidth = labelPaint.measureText(peakLabel);
                    if (textWidth > maxWidth) {
                        // 三位数以上的峰值标签不能和相邻月份撞在一起。
                        labelPaint.setTextSize(Math.max(Ui.sp(5.5f),
                                labelSize * maxWidth / textWidth));
                    }
                    canvas.drawText(peakLabel, cx, baseY - h - Ui.dpf(4), labelPaint);
                }
            }
        }
    }
}
