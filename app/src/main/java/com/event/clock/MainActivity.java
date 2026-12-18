package com.event.clock;

import android.app.Activity;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.event.clock.data.AppDatabase;
import com.event.clock.data.Event;
import com.event.clock.data.EventVisibility;
import com.event.clock.data.HiddenPrefs;
import com.event.clock.data.RecordEntry;
import com.event.clock.ui.CalendarView;
import com.event.clock.ui.ConfettiView;
import com.event.clock.ui.EventManagerSheet;
import com.event.clock.ui.FlowLayout;
import com.event.clock.ui.HiddenEventsSheet;
import com.event.clock.ui.OverviewSheet;
import com.event.clock.ui.PinGateDialog;
import com.event.clock.ui.Ui;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 日怪：把每一天圈起来。
 *
 * 单 Activity + 纯原生 View，不联网、不申请权限，数据只在本机 SQLite。
 */
public class MainActivity extends Activity {

    private static final String STATE_MONTH = "state_month";
    private static final String STATE_SELECTED = "state_selected";
    private static final String STATE_QUOTE = "state_quote";

    private static final String[] MONTH_NOTES = {
            "把新日历撕开一道口子",
            "最短的月份，最长的心事",
            "万物复苏，也包括怪事",
            "春天负责开花，你负责记录",
            "假期和日常搅在一起",
            "半年过去，痕迹还在",
            "热到只想躺着记录",
            "夏天的尾巴有点黏",
            "秋天开始记账",
            "一年开始收口",
            "风变凉了，日子变厚",
            "一年快到头了，怪事还没完"
    };

    private static final String[] QUOTES = {
            "每一次记录，都是给时间钉了一颗小图钉。",
            "生活没有草稿，但日历可以有颜色。",
            "便秘是身体的沉默，日历替你开口。",
            "别小看这一天，它已经被你圈住了。",
            "人类的本质，是反复做同一件事，然后截图留证。",
            "空白的一天，也有资格被记住。",
            "如果日子有形状，你的应该是一个圆。",
            "马桶是第二办公桌，日历是工作汇报。",
            "你记录的不是拉屎，是生命的节奏。",
            "奇怪的不是事件，是坚持记录的我们。",
            "今天没有发生什么，也是一种发生。",
            "有些日子适合纪念，有些日子适合冲水。",
            "日历不会说话，但颜色会。",
            "人固有一屎，或重于泰山，或轻于鸿毛。",
            "别问意义，先把它圈起来。",
            "你已连续多日当一个正常人，请注意休息。"
    };

    private AppDatabase database;
    private List<Event> events = new ArrayList<>();
    private final Map<Long, Event> eventMap = new LinkedHashMap<>();
    private final Map<LocalDate, List<Integer>> monthDayColors = new LinkedHashMap<>();
    private final Map<LocalDate, Integer> monthDayTotals = new LinkedHashMap<>();
    private final Map<Long, Integer> monthCounts = new HashMap<>();

    private YearMonth displayedMonth = YearMonth.now();
    private LocalDate selectedDate = LocalDate.now();
    private int monthTotal;
    private int monthActiveDays;
    private int quoteIndex;

    private FrameLayout root;
    private ScrollView scrollView;
    private CalendarView calendarView;
    private FlowLayout chips;
    private FlowLayout monthReportPills;
    private LinearLayout legendContainer;
    private TextView monthTitle;
    private TextView monthNote;
    private TextView todayCaption;
    private TextView dayKicker;
    private TextView dayTitle;
    private TextView dayStatus;
    private TextView jumpToday;
    private TextView monthReportTotal;
    private TextView monthReportDays;
    private TextView monthReportPeriod;
    private TextView monthReportKicker;
    private TextView quoteText;
    private View quickCard;
    private ConfettiView confetti;
    private View activeSnack;
    private LocalDate lastKnownToday = LocalDate.now();
    private int logoTapCount;
    private long firstLogoTapAt;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        database = new AppDatabase(this);

        if (savedInstanceState != null) {
            String month = savedInstanceState.getString(STATE_MONTH);
            String selected = savedInstanceState.getString(STATE_SELECTED);
            if (month != null) {
                try {
                    displayedMonth = YearMonth.parse(month);
                } catch (Exception ignored) {
                    displayedMonth = YearMonth.now();
                }
            }
            if (selected != null) {
                try {
                    selectedDate = LocalDate.parse(selected);
                } catch (Exception ignored) {
                    selectedDate = LocalDate.now();
                }
            }
            quoteIndex = savedInstanceState.getInt(STATE_QUOTE, LocalDate.now().getDayOfYear());
        } else {
            displayedMonth = YearMonth.now();
            selectedDate = LocalDate.now();
            quoteIndex = LocalDate.now().getDayOfYear();
        }
        if (!YearMonth.from(selectedDate).equals(displayedMonth)) {
            selectedDate = displayedMonth.equals(YearMonth.now())
                    ? LocalDate.now()
                    : displayedMonth.atDay(1);
        }

        reloadEvents();
        buildUi();
        refreshMonth();
        updateQuote();
    }

    @Override
    protected void onResume() {
        super.onResume();
        LocalDate now = LocalDate.now();
        if (!now.equals(lastKnownToday)) {
            lastKnownToday = now;
            if (YearMonth.from(selectedDate).equals(displayedMonth)
                    && YearMonth.from(now).equals(displayedMonth)) {
                selectedDate = now;
            }
            refreshMonth();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_MONTH, displayedMonth.toString());
        outState.putString(STATE_SELECTED, selectedDate.toString());
        outState.putInt(STATE_QUOTE, quoteIndex);
    }

    @Override
    protected void onDestroy() {
        if (database != null) {
            database.close();
        }
        super.onDestroy();
    }

    private void reloadEvents() {
        events = EventVisibility.visible(database.getEvents(), HiddenPrefs.isShowHidden(this));
        eventMap.clear();
        for (Event event : events) {
            eventMap.put(event.id, event);
        }
    }

    private void buildUi() {
        FrameLayout frame = new FrameLayout(this);
        frame.setBackgroundColor(Ui.PAPER);

        scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);
        scrollView.setClipToPadding(false);
        scrollView.setVerticalScrollBarEnabled(false);
        scrollView.setOverScrollMode(View.OVER_SCROLL_NEVER);
        frame.addView(scrollView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout content = Ui.vertical(this);
        content.setPadding(Ui.dp(18), Ui.dp(8), Ui.dp(18), Ui.dp(30));
        scrollView.addView(content, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        content.addView(buildHeader());
        content.addView(buildMonthHero());
        content.addView(buildCalendarCard());
        quickCard = buildQuickCard();
        content.addView(quickCard);
        content.addView(buildMonthReportCard());
        content.addView(buildQuoteCard());
        content.addView(buildFooter());

        confetti = new ConfettiView(this);
        frame.addView(confetti, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        root = frame;
        setContentView(frame);
    }

    private View buildHeader() {
        LinearLayout header = Ui.horizontal(this);
        header.setGravity(Gravity.CENTER_VERTICAL);

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.logo_mark);
        logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        logo.setOnClickListener(this::onLogoTapped);
        header.addView(logo, new LinearLayout.LayoutParams(Ui.dp(44), Ui.dp(44)));

        LinearLayout titleCol = Ui.vertical(this);
        LinearLayout.LayoutParams titleColLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        titleColLp.leftMargin = Ui.dp(12);
        header.addView(titleCol, titleColLp);

        TextView brand = Ui.text(this, "日怪", 26, Ui.INK, Ui.SERIF);
        brand.setLetterSpacing(-0.02f);
        titleCol.addView(brand);

        TextView tagline = Ui.text(this, "DAY MONSTER · 怪日子收集器", 8.5f, Ui.MUTED, Ui.SANS_MEDIUM);
        tagline.setLetterSpacing(0.1f);
        LinearLayout.LayoutParams taglineLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        taglineLp.topMargin = Ui.dp(2);
        titleCol.addView(tagline, taglineLp);

        TextView overview = Ui.pill(this, "全览", Ui.INK, Ui.WHITE, 20, 15, 9, 0x33FFFFFF);
        overview.setTypeface(Ui.SANS_BOLD);
        header.addView(overview, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, Ui.dp(36)));
        overview.setOnClickListener(v -> openOverview());

        TextView manage = Ui.pill(this, "事件", Ui.SURFACE, Ui.INK, 20, 14, 9, 0x22000000);
        manage.setBackground(Ui.rippleStroke(Ui.SURFACE, 20, 1, Ui.LINE, 0x22000000));
        manage.setTypeface(Ui.SANS_BOLD);
        LinearLayout.LayoutParams manageLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, Ui.dp(36));
        manageLp.leftMargin = Ui.dp(7);
        header.addView(manage, manageLp);
        manage.setOnClickListener(v -> openEvents());

        return header;
    }

    private View buildMonthHero() {
        LinearLayout hero = Ui.horizontal(this);
        hero.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams heroLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        heroLp.topMargin = Ui.dp(23);
        hero.setLayoutParams(heroLp);

        LinearLayout left = Ui.vertical(this);
        hero.addView(left, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        monthNote = Ui.text(this, "", 9.5f, Ui.LIME_DEEP, Ui.SANS_BOLD);
        monthNote.setLetterSpacing(0.08f);
        monthNote.setSingleLine(true);
        left.addView(monthNote);

        LinearLayout monthRow = Ui.horizontal(this);
        monthRow.setGravity(Gravity.BOTTOM);
        LinearLayout.LayoutParams monthRowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        monthRowLp.topMargin = Ui.dp(2);
        left.addView(monthRow, monthRowLp);

        monthTitle = Ui.text(this, "", 43, Ui.INK, Ui.SERIF);
        monthTitle.setLetterSpacing(-0.03f);
        monthTitle.setIncludeFontPadding(false);
        monthRow.addView(monthTitle);

        View limeDot = new View(this);
        limeDot.setBackground(Ui.circle(Ui.LIME));
        LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(Ui.dp(9), Ui.dp(9));
        dotLp.leftMargin = Ui.dp(7);
        dotLp.bottomMargin = Ui.dp(10);
        monthRow.addView(limeDot, dotLp);

        todayCaption = Ui.text(this, "", 10.5f, Ui.MUTED, Ui.SANS);
        LinearLayout.LayoutParams captionLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        captionLp.topMargin = Ui.dp(1);
        left.addView(todayCaption, captionLp);

        LinearLayout controls = Ui.horizontal(this);
        controls.setGravity(Gravity.CENTER_VERTICAL);
        hero.addView(controls, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView todayButton = Ui.pill(this, "今天", Ui.LIME_SOFT, Ui.INK, 17,
                13, 8, 0x22000000);
        todayButton.setTypeface(Ui.SANS_BOLD);
        controls.addView(todayButton, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, Ui.dp(34)));
        todayButton.setOnClickListener(v -> jumpToToday());

        TextView prev = Ui.pill(this, "‹", Ui.SURFACE, Ui.INK, 17, 8, 2, 0x22000000);
        prev.setTextSize(24);
        prev.setGravity(Gravity.CENTER);
        prev.setBackground(Ui.rippleStroke(Ui.SURFACE, 17, 1, Ui.LINE, 0x22000000));
        LinearLayout.LayoutParams prevLp = new LinearLayout.LayoutParams(Ui.dp(34), Ui.dp(34));
        prevLp.leftMargin = Ui.dp(6);
        controls.addView(prev, prevLp);
        prev.setOnClickListener(v -> changeMonth(-1, true));

        TextView next = Ui.pill(this, "›", Ui.SURFACE, Ui.INK, 17, 8, 2, 0x22000000);
        next.setTextSize(24);
        next.setGravity(Gravity.CENTER);
        next.setBackground(Ui.rippleStroke(Ui.SURFACE, 17, 1, Ui.LINE, 0x22000000));
        LinearLayout.LayoutParams nextLp = new LinearLayout.LayoutParams(Ui.dp(34), Ui.dp(34));
        nextLp.leftMargin = Ui.dp(6);
        controls.addView(next, nextLp);
        next.setOnClickListener(v -> changeMonth(1, true));

        return hero;
    }

    /**
     * 隐藏栏的秘密入口：连续点左上角 logo 五次。
     * 不画提示、不弹 toast，避免被旁人一眼发现。
     */
    private void onLogoTapped(View logo) {
        long now = SystemClock.uptimeMillis();
        if (logoTapCount == 0 || now - firstLogoTapAt > 3500L) {
            logoTapCount = 0;
            firstLogoTapAt = now;
        }
        logoTapCount++;
        if (logoTapCount >= 5) {
            logoTapCount = 0;
            firstLogoTapAt = 0;
            logo.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            requestHiddenAccess();
        }
    }

    private View buildCalendarCard() {
        LinearLayout card = Ui.vertical(this);
        card.setBackground(Ui.rounded(Ui.SURFACE, 25, 1, Ui.LINE));
        card.setElevation(Ui.dpf(1.5f));
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardLp.topMargin = Ui.dp(13);
        card.setLayoutParams(cardLp);
        card.setPadding(Ui.dp(8), Ui.dp(10), Ui.dp(8), 0);

        calendarView = new CalendarView(this);
        calendarView.setOnDateSelectedListener(this::onDateTapped);
        calendarView.setOnMonthSwipedListener(delta -> changeMonth(delta, true));
        card.addView(calendarView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout legendDivider = Ui.horizontal(this);
        legendDivider.setPadding(Ui.dp(8), Ui.dp(5), Ui.dp(8), 0);
        View line = new View(this);
        line.setBackgroundColor(Ui.LINE);
        legendDivider.addView(line, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Ui.dp(0.7f))));
        card.addView(legendDivider, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        HorizontalScrollView legendScroll = new HorizontalScrollView(this);
        legendScroll.setHorizontalScrollBarEnabled(false);
        legendScroll.setClipToPadding(false);
        legendContainer = Ui.horizontal(this);
        legendContainer.setPadding(Ui.dp(9), Ui.dp(9), Ui.dp(9), Ui.dp(10));
        legendScroll.addView(legendContainer, new HorizontalScrollView.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        card.addView(legendScroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        return card;
    }

    private View buildQuickCard() {
        LinearLayout card = Ui.vertical(this);
        card.setBackground(Ui.rounded(Ui.SURFACE, 24, 1, Ui.LINE));
        card.setPadding(Ui.dp(17), Ui.dp(16), Ui.dp(17), Ui.dp(15));
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardLp.topMargin = Ui.dp(13);
        card.setLayoutParams(cardLp);

        LinearLayout header = Ui.horizontal(this);
        header.setGravity(Gravity.TOP);
        card.addView(header, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout titles = Ui.vertical(this);
        header.addView(titles, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        dayKicker = Ui.text(this, "", 9.5f, Ui.LIME_DEEP, Ui.SANS_BOLD);
        dayKicker.setLetterSpacing(0.1f);
        titles.addView(dayKicker);

        dayTitle = Ui.text(this, "", 20, Ui.INK, Ui.SERIF);
        LinearLayout.LayoutParams dayTitleLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dayTitleLp.topMargin = Ui.dp(3);
        titles.addView(dayTitle, dayTitleLp);

        dayStatus = Ui.text(this, "", 11, Ui.MUTED, Ui.SANS);
        dayStatus.setLineSpacing(Ui.dp(2), 1f);
        dayStatus.setMaxLines(2);
        LinearLayout.LayoutParams statusLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        statusLp.topMargin = Ui.dp(4);
        titles.addView(dayStatus, statusLp);

        jumpToday = Ui.pill(this, "回到今天", Ui.SURFACE_SOFT, Ui.INK, 16,
                10, 7, 0x22000000);
        header.addView(jumpToday, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        jumpToday.setOnClickListener(v -> jumpToToday());

        chips = new FlowLayout(this);
        chips.setSpacing(Ui.dp(8), Ui.dp(8));
        LinearLayout.LayoutParams chipsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        chipsLp.topMargin = Ui.dp(15);
        card.addView(chips, chipsLp);

        TextView hint = Ui.text(this,
                "点一下事件 +1，长按 −1。同一天可以记很多次，日历圆会显示总次数。",
                9.8f, Ui.MUTED, Ui.SANS);
        hint.setLineSpacing(Ui.dp(2), 1f);
        LinearLayout.LayoutParams hintLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hintLp.topMargin = Ui.dp(12);
        card.addView(hint, hintLp);

        return card;
    }

    private View buildMonthReportCard() {
        LinearLayout card = Ui.vertical(this);
        card.setBackground(Ui.rounded(Ui.INK, 24));
        card.setPadding(Ui.dp(18), Ui.dp(16), Ui.dp(18), Ui.dp(16));
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardLp.topMargin = Ui.dp(13);
        card.setLayoutParams(cardLp);

        LinearLayout header = Ui.horizontal(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        card.addView(header, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        monthReportKicker = Ui.text(this, "", 9.5f, Ui.LIME, Ui.SANS_BOLD);
        monthReportKicker.setLetterSpacing(0.12f);
        header.addView(monthReportKicker, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView all = Ui.pill(this, "全览 →", 0x22FFFFFF, Ui.LIME, 16,
                11, 6, 0x33FFFFFF);
        all.setTypeface(Ui.SANS_BOLD);
        header.addView(all, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        all.setOnClickListener(v -> openOverview());

        LinearLayout metrics = Ui.horizontal(this);
        metrics.setGravity(Gravity.BOTTOM);
        LinearLayout.LayoutParams metricsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        metricsLp.topMargin = Ui.dp(9);
        card.addView(metrics, metricsLp);

        monthReportTotal = Ui.text(this, "0", 46, Ui.LIME, Ui.SERIF);
        monthReportTotal.setIncludeFontPadding(false);
        metrics.addView(monthReportTotal);

        TextView totalLabel = Ui.text(this, " 次记录", 11, Ui.alpha(Ui.WHITE, 180), Ui.SANS);
        LinearLayout.LayoutParams totalLabelLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        totalLabelLp.bottomMargin = Ui.dp(8);
        metrics.addView(totalLabel, totalLabelLp);

        View separator = new View(this);
        separator.setBackgroundColor(0xFF3A3541);
        LinearLayout.LayoutParams separatorLp = new LinearLayout.LayoutParams(
                Math.max(1, Ui.dp(0.7f)), Ui.dp(39));
        separatorLp.leftMargin = Ui.dp(16);
        separatorLp.rightMargin = Ui.dp(16);
        separatorLp.bottomMargin = Ui.dp(4);
        metrics.addView(separator, separatorLp);

        monthReportDays = Ui.text(this, "0", 26, Ui.WHITE, Ui.SERIF);
        LinearLayout.LayoutParams daysLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        daysLp.bottomMargin = Ui.dp(5);
        metrics.addView(monthReportDays, daysLp);

        TextView daysLabel = Ui.text(this, " 天有痕迹", 10.5f, Ui.alpha(Ui.WHITE, 165), Ui.SANS);
        LinearLayout.LayoutParams daysLabelLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        daysLabelLp.bottomMargin = Ui.dp(7);
        metrics.addView(daysLabel, daysLabelLp);

        monthReportPeriod = Ui.text(this, "", 9.5f, Ui.alpha(Ui.WHITE, 130), Ui.SANS);
        monthReportPeriod.setLetterSpacing(0.08f);
        LinearLayout.LayoutParams periodLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        periodLp.topMargin = Ui.dp(2);
        card.addView(monthReportPeriod, periodLp);

        monthReportPills = new FlowLayout(this);
        monthReportPills.setSpacing(Ui.dp(6), Ui.dp(6));
        LinearLayout.LayoutParams pillsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        pillsLp.topMargin = Ui.dp(11);
        card.addView(monthReportPills, pillsLp);

        return card;
    }

    private View buildQuoteCard() {
        LinearLayout card = Ui.vertical(this);
        card.setBackground(Ui.rounded(Ui.LIME_SOFT, 24, 1, 0xFFD9E8AF));
        card.setPadding(Ui.dp(18), Ui.dp(15), Ui.dp(18), Ui.dp(15));
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardLp.topMargin = Ui.dp(13);
        card.setLayoutParams(cardLp);

        LinearLayout header = Ui.horizontal(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        card.addView(header, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView kicker = Ui.text(this, "ODD NOTE / 今日怪话", 9.5f, Ui.LIME_DEEP, Ui.SANS_BOLD);
        kicker.setLetterSpacing(0.12f);
        header.addView(kicker, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView change = Ui.pill(this, "换一句 ↻", Ui.INK, Ui.LIME, 16,
                11, 6, 0x33FFFFFF);
        change.setTypeface(Ui.SANS_BOLD);
        header.addView(change, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        change.setOnClickListener(v -> {
            quoteIndex++;
            updateQuote();
            v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        });

        quoteText = Ui.text(this, "", 15, Ui.INK, Ui.SERIF_REGULAR);
        quoteText.setLineSpacing(Ui.dp(4), 1f);
        LinearLayout.LayoutParams quoteLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        quoteLp.topMargin = Ui.dp(11);
        card.addView(quoteText, quoteLp);

        return card;
    }

    private View buildFooter() {
        TextView footer = Ui.text(this, "日怪 · 用颜色收留日子", 9.5f, Ui.MUTED, Ui.SANS_MEDIUM);
        footer.setGravity(Gravity.CENTER);
        footer.setLetterSpacing(0.12f);
        LinearLayout.LayoutParams footerLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        footerLp.topMargin = Ui.dp(22);
        footer.setLayoutParams(footerLp);
        return footer;
    }

    private void refreshMonth() {
        LocalDate today = LocalDate.now();
        lastKnownToday = today;
        if (!YearMonth.from(selectedDate).equals(displayedMonth)) {
            selectedDate = displayedMonth.equals(YearMonth.from(today))
                    ? today
                    : displayedMonth.atDay(Math.min(selectedDate.getDayOfMonth(),
                    displayedMonth.lengthOfMonth()));
        }

        monthDayColors.clear();
        monthDayTotals.clear();
        monthCounts.clear();
        monthTotal = 0;

        List<RecordEntry> records = database.getRecords(
                displayedMonth.atDay(1), displayedMonth.atEndOfMonth());
        for (RecordEntry record : records) {
            Event event = eventMap.get(record.eventId);
            if (event == null) {
                continue;
            }
            int amount = Math.max(1, record.count);
            monthDayColors.computeIfAbsent(record.date, key -> new ArrayList<>()).add(event.color);
            monthDayTotals.merge(record.date, amount, Integer::sum);
            monthCounts.merge(event.id, amount, Integer::sum);
            monthTotal += amount;
        }
        monthActiveDays = monthDayColors.size();

        calendarView.setContent(displayedMonth, selectedDate, today, monthDayColors, monthDayTotals);
        updateHero(today);
        updateLegend();
        updateDayCard(today);
        updateMonthReport();
    }

    private void updateHero(LocalDate today) {
        monthTitle.setText(displayedMonth.getMonthValue() + "月");
        String yearPrefix = displayedMonth.getYear() + " · ";
        monthNote.setText(yearPrefix + MONTH_NOTES[displayedMonth.getMonthValue() - 1]);
        todayCaption.setText("今天 " + String.format(Locale.CHINA, "%02d.%02d",
                today.getMonthValue(), today.getDayOfMonth()) + " · " + weekdayCn(today.getDayOfWeek()));
    }

    private void updateLegend() {
        if (legendContainer == null) {
            return;
        }
        legendContainer.removeAllViews();
        if (events.isEmpty()) {
            TextView empty = Ui.text(this, "还没有颜色。事件簿等你开张。", 10, Ui.MUTED, Ui.SANS);
            legendContainer.addView(empty);
            return;
        }
        for (Event event : events) {
            LinearLayout item = Ui.horizontal(this);
            item.setGravity(Gravity.CENTER_VERTICAL);
            item.setBackground(Ui.rounded(Ui.SURFACE_SOFT, 20));
            item.setPadding(Ui.dp(9), Ui.dp(5), Ui.dp(10), Ui.dp(5));
            LinearLayout.LayoutParams itemLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            itemLp.rightMargin = Ui.dp(6);
            legendContainer.addView(item, itemLp);

            View dot = new View(this);
            dot.setBackground(Ui.circle(event.color));
            item.addView(dot, new LinearLayout.LayoutParams(Ui.dp(7), Ui.dp(7)));

            TextView name = Ui.text(this, Ui.ellipsize(event.name, 8), 10, Ui.INK_SOFT, Ui.SANS_MEDIUM);
            LinearLayout.LayoutParams nameLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            nameLp.leftMargin = Ui.dp(5);
            item.addView(name, nameLp);
        }
    }

    private void updateDayCard(LocalDate today) {
        Map<Long, Integer> recorded = database.getRecordCountsForDate(selectedDate);
        long diff = ChronoUnit.DAYS.between(today, selectedDate);
        boolean isToday = diff == 0;

        if (isToday) {
            dayKicker.setText("TODAY / 今天");
            dayTitle.setText(formatDay(selectedDate));
        } else if (diff < 0) {
            dayKicker.setText("REWIND / 回看 · " + (-diff) + " 天前");
            dayTitle.setText(formatDay(selectedDate));
        } else {
            dayKicker.setText("PREVIEW / 预习 · " + diff + " 天后");
            dayTitle.setText(formatDay(selectedDate));
        }

        int totalCount = 0;
        int eventKinds = 0;
        for (Event event : events) {
            int count = recorded.getOrDefault(event.id, 0);
            if (count > 0) {
                eventKinds++;
                totalCount += count;
            }
        }

        if (events.isEmpty()) {
            dayStatus.setText("事件簿还是空的。先造一个怪事件，日历才有颜色。");
        } else if (totalCount == 0) {
            if (isToday) {
                dayStatus.setText("今天还什么都没有发生。点一个事件，把这一天圈起来。");
            } else if (diff < 0) {
                dayStatus.setText("那天没有留下记录。现在补上也来得及。");
            } else {
                dayStatus.setText("未来还是空白。可以先偷偷圈上，假装有计划。");
            }
        } else {
            dayStatus.setText("已留下 " + totalCount + " 次痕迹 · " + eventKinds + " 种事件"
                    + (isToday ? " · 今天没白过。" : diff < 0 ? " · 那天也算数。" : " · 先把未来框住。"));
        }

        jumpToday.setVisibility(isToday ? View.GONE : View.VISIBLE);

        chips.removeAllViews();
        if (events.isEmpty()) {
            TextView create = makeChip("＋  造一个事件", Ui.LIME_SOFT, Ui.INK, 0xFFB8D37A);
            create.setOnClickListener(v -> openEvents());
            chips.addView(create);
            return;
        }

        for (Event event : events) {
            int count = recorded.getOrDefault(event.id, 0);
            boolean on = count > 0;
            String text = event.emoji + "  " + event.name + (on ? "  ×" + count : "");
            TextView chip = makeChip(text, on ? event.color : Ui.SURFACE,
                    on ? Ui.WHITE : Ui.INK,
                    on ? Ui.alpha(Ui.WHITE, 120) : Ui.alpha(event.color, 190));
            if (!on) {
                GradientDrawable dot = Ui.circle(event.color);
                dot.setSize(Ui.dp(6), Ui.dp(6));
                chip.setCompoundDrawablesRelativeWithIntrinsicBounds(dot, null, null, null);
                chip.setCompoundDrawablePadding(Ui.dp(6));
            }
            chip.setTag(event.id);
            chip.setOnClickListener(v -> incrementEvent(event, v));
            chip.setLongClickable(true);
            chip.setOnLongClickListener(v -> {
                decrementEvent(event);
                return true;
            });
            chips.addView(chip);
        }

        TextView create = makeChip("＋  新事件", Ui.LIME_SOFT, Ui.INK, 0xFFB8D37A);
        create.setOnClickListener(v -> openEvents());
        chips.addView(create);
    }

    private TextView makeChip(String text, int fill, int textColor, int strokeColor) {
        TextView chip = Ui.text(this, text, 12, textColor, Ui.SANS_MEDIUM);
        chip.setGravity(Gravity.CENTER);
        chip.setPadding(Ui.dp(13), Ui.dp(9), Ui.dp(13), Ui.dp(9));
        chip.setBackground(Ui.rippleStroke(fill, 19, 1.2f, strokeColor, 0x22000000));
        chip.setClickable(true);
        chip.setFocusable(true);
        return chip;
    }

    private void updateMonthReport() {
        monthReportTotal.setText(String.valueOf(monthTotal));
        monthReportDays.setText(String.valueOf(monthActiveDays));
        String period = String.format(Locale.CHINA, "%02d.%02d — %02d.%02d",
                displayedMonth.getMonthValue(), 1,
                displayedMonth.getMonthValue(), displayedMonth.lengthOfMonth());
        monthReportPeriod.setText(period + "  ·  " + monthActiveDays + " 天有记录");
        monthReportKicker.setText("MONTHLY / " + displayedMonth.getMonthValue() + "月痕迹");

        monthReportPills.removeAllViews();
        if (monthTotal == 0) {
            TextView empty = Ui.text(this, "这个月还一片空白。空白也是一种记录。",
                    10.5f, Ui.alpha(Ui.WHITE, 150), Ui.SANS);
            monthReportPills.addView(empty);
            return;
        }

        List<Event> sorted = new ArrayList<>(events);
        sorted.sort((a, b) -> Integer.compare(
                monthCounts.getOrDefault(b.id, 0),
                monthCounts.getOrDefault(a.id, 0)));

        int shown = 0;
        for (Event event : sorted) {
            int count = monthCounts.getOrDefault(event.id, 0);
            if (count == 0) {
                continue;
            }
            if (shown >= 4) {
                break;
            }
            LinearLayout pill = Ui.horizontal(this);
            pill.setGravity(Gravity.CENTER_VERTICAL);
            pill.setPadding(Ui.dp(9), Ui.dp(5), Ui.dp(10), Ui.dp(5));
            pill.setBackground(Ui.rounded(0x1AFFFFFF, 18));
            monthReportPills.addView(pill);

            View dot = new View(this);
            dot.setBackground(Ui.circle(event.color));
            pill.addView(dot, new LinearLayout.LayoutParams(Ui.dp(7), Ui.dp(7)));

            TextView label = Ui.text(this, event.emoji + " " + Ui.ellipsize(event.name, 6)
                    + "  ×" + count, 10, Ui.alpha(Ui.WHITE, 220), Ui.SANS_MEDIUM);
            LinearLayout.LayoutParams labelLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            labelLp.leftMargin = Ui.dp(5);
            pill.addView(label, labelLp);
            shown++;
        }
        int remaining = 0;
        for (Event event : events) {
            if (monthCounts.getOrDefault(event.id, 0) > 0) {
                remaining++;
            }
        }
        remaining -= shown;
        if (remaining > 0) {
            TextView more = Ui.text(this, "还有 " + remaining + " 种", 10,
                    Ui.alpha(Ui.WHITE, 140), Ui.SANS);
            more.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams moreLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, Ui.dp(25));
            more.setBackground(Ui.rounded(0x14FFFFFF, 16));
            more.setPadding(Ui.dp(9), 0, Ui.dp(9), 0);
            moreLp.leftMargin = Ui.dp(2);
            monthReportPills.addView(more, moreLp);
        }
    }

    private void updateQuote() {
        if (quoteText == null) {
            return;
        }
        int index = Math.floorMod(quoteIndex, QUOTES.length);
        quoteText.setText(QUOTES[index]);
    }

    private void incrementEvent(Event event, View anchor) {
        int[] anchorLocation = new int[2];
        int[] rootLocation = new int[2];
        anchor.getLocationInWindow(anchorLocation);
        root.getLocationInWindow(rootLocation);
        float burstX = anchorLocation[0] - rootLocation[0] + anchor.getWidth() / 2f;
        float burstY = anchorLocation[1] - rootLocation[1] + anchor.getHeight() / 2f;

        int newCount = database.incrementRecord(event.id, selectedDate);
        anchor.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        refreshMonth();

        View newChip = chips.findViewWithTag(event.id);
        if (newChip != null) {
            newChip.setScaleX(0.92f);
            newChip.setScaleY(0.92f);
            newChip.animate().scaleX(1f).scaleY(1f).setDuration(180).start();
        }

        if (newCount == 1) {
            confetti.burst(burstX, burstY, event.color);
            showSnack("圈住了「" + event.name + "」 · " + shortDate(selectedDate)
                    + " 第 1 次", event.color);
        } else {
            showSnack("又 +1 ·「" + event.name + "」今天第 " + newCount + " 次", event.color);
        }
    }

    private void decrementEvent(Event event) {
        int newCount = database.decrementRecord(event.id, selectedDate);
        if (newCount < 0) {
            showSnack("「" + event.name + "」这天还没有记录。", Ui.MUTED);
            return;
        }
        chips.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        refreshMonth();
        if (newCount == 0) {
            showSnack("撤销了最后一次「" + event.name + "」 · 已清空", Ui.MUTED);
        } else {
            showSnack("撤销一次「" + event.name + "」 · 还剩 " + newCount + " 次", Ui.MUTED);
        }
    }

    private void onDateTapped(LocalDate date) {
        if (!YearMonth.from(date).equals(displayedMonth)) {
            displayedMonth = YearMonth.from(date);
        }
        selectedDate = date;
        refreshMonth();
    }

    private void changeMonth(int delta, boolean animate) {
        YearMonth target = displayedMonth.plusMonths(delta);
        LocalDate today = LocalDate.now();
        LocalDate targetSelected;
        if (target.equals(YearMonth.from(today))) {
            targetSelected = today;
        } else {
            targetSelected = target.atDay(Math.min(selectedDate.getDayOfMonth(), target.lengthOfMonth()));
        }

        if (!animate || calendarView == null) {
            displayedMonth = target;
            selectedDate = targetSelected;
            refreshMonth();
            return;
        }
        calendarView.animate().cancel();
        calendarView.animate()
                .alpha(0f)
                .translationX(-delta * Ui.dpf(14))
                .setDuration(85)
                .withEndAction(() -> {
                    displayedMonth = target;
                    selectedDate = targetSelected;
                    refreshMonth();
                    calendarView.setTranslationX(delta * Ui.dpf(18));
                    calendarView.animate()
                            .alpha(1f)
                            .translationX(0f)
                            .setDuration(150)
                            .start();
                })
                .start();
    }

    private void jumpToToday() {
        LocalDate today = LocalDate.now();
        YearMonth target = YearMonth.from(today);
        if (displayedMonth.equals(target) && selectedDate.equals(today)) {
            showSnack("你已经在今天了。", Ui.LIME_DEEP);
            return;
        }
        displayedMonth = target;
        selectedDate = today;
        refreshMonth();
        scrollView.smoothScrollTo(0, 0);
        showSnack("回到今天 · " + shortDate(today), Ui.LIME_DEEP);
    }

    private void openOverview() {
        new OverviewSheet(this, database).show();
    }

    private void openEvents() {
        EventManagerSheet sheet = new EventManagerSheet(this, database, () -> {
            reloadEvents();
            refreshMonth();
        });
        sheet.show();
    }

    private void openHidden() {
        HiddenEventsSheet sheet = new HiddenEventsSheet(this, database, () -> {
            reloadEvents();
            refreshMonth();
        });
        sheet.show();
    }

    private void requestHiddenAccess() {
        if (HiddenPrefs.hasPin(this)) {
            new PinGateDialog(this, false, this::openHidden).show();
        } else {
            new PinGateDialog(this, true, this::openHidden).show();
        }
    }

    private void showSnack(String message, int dotColor) {
        if (root == null) {
            return;
        }
        if (activeSnack != null && activeSnack.getParent() != null) {
            root.removeView(activeSnack);
        }
        LinearLayout bar = Ui.horizontal(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(Ui.dp(13), Ui.dp(10), Ui.dp(15), Ui.dp(10));
        bar.setBackground(Ui.rounded(Ui.INK, 20));
        bar.setElevation(Ui.dpf(8));
        bar.setClickable(false);

        View dot = new View(this);
        dot.setBackground(Ui.circle(dotColor));
        bar.addView(dot, new LinearLayout.LayoutParams(Ui.dp(7), Ui.dp(7)));

        TextView text = Ui.text(this, message, 11.5f, Ui.WHITE, Ui.SANS_MEDIUM);
        text.setMaxWidth(Ui.dp(280));
        text.setMaxLines(2);
        LinearLayout.LayoutParams textLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        textLp.leftMargin = Ui.dp(8);
        bar.addView(text, textLp);

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        lp.leftMargin = Ui.dp(22);
        lp.rightMargin = Ui.dp(22);
        lp.bottomMargin = Ui.dp(22);
        root.addView(bar, lp);
        activeSnack = bar;

        bar.setAlpha(0f);
        bar.setTranslationY(Ui.dpf(12));
        bar.animate().alpha(1f).translationY(0f).setDuration(180).start();
        bar.postDelayed(() -> {
            if (bar.getParent() == null) {
                return;
            }
            bar.animate().alpha(0f).translationY(Ui.dpf(8)).setDuration(180)
                    .withEndAction(() -> {
                        if (bar.getParent() != null) {
                            root.removeView(bar);
                        }
                        if (activeSnack == bar) {
                            activeSnack = null;
                        }
                    }).start();
        }, 2200);
    }

    private static String formatDay(LocalDate date) {
        return date.getMonthValue() + "月" + date.getDayOfMonth() + "日 · "
                + weekdayCn(date.getDayOfWeek());
    }

    private static String shortDate(LocalDate date) {
        return String.format(Locale.CHINA, "%02d.%02d",
                date.getMonthValue(), date.getDayOfMonth());
    }

    private static String weekdayCn(DayOfWeek day) {
        switch (day) {
            case MONDAY:
                return "周一";
            case TUESDAY:
                return "周二";
            case WEDNESDAY:
                return "周三";
            case THURSDAY:
                return "周四";
            case FRIDAY:
                return "周五";
            case SATURDAY:
                return "周六";
            case SUNDAY:
                return "周日";
            default:
                return "";
        }
    }
}
