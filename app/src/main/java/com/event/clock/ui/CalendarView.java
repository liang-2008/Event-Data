package com.event.clock.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 手绘风格的月历。日子里有记录时，用事件颜色填充圆形色块，数字变白。
 * 同一天有多个事件时，圆会被切成几块颜色。
 */
public class CalendarView extends View {

    public interface OnDateSelectedListener {
        void onDateSelected(LocalDate date);
    }

    public interface OnMonthSwipedListener {
        void onMonthSwiped(int monthDelta);
    }

    private static final String[] WEEKDAYS = {"一", "二", "三", "四", "五", "六", "日"};

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dayPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint weekPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint badgePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint badgeTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF arcRect = new RectF();
    private final GestureDetector gestureDetector;

    private YearMonth month = YearMonth.now();
    private LocalDate today = LocalDate.now();
    private LocalDate selected = LocalDate.now();
    private Map<LocalDate, List<Integer>> dayColors = new HashMap<>();
    private Map<LocalDate, Integer> dayTotals = new HashMap<>();

    private float cellWidth;
    private float cellHeight;
    private float weekHeight;

    private OnDateSelectedListener dateSelectedListener;
    private OnMonthSwipedListener monthSwipedListener;

    public CalendarView(Context context) {
        super(context);
        setClickable(true);
        setFocusable(true);
        setWillNotDraw(false);
        setLayerType(LAYER_TYPE_SOFTWARE, null);

        fillPaint.setStyle(Paint.Style.FILL);
        strokePaint.setStyle(Paint.Style.STROKE);
        dayPaint.setTextAlign(Paint.Align.CENTER);
        dayPaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        weekPaint.setTextAlign(Paint.Align.CENTER);
        weekPaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        weekPaint.setTextSize(Ui.sp(10.5f));
        weekPaint.setLetterSpacing(0.08f);
        dotPaint.setStyle(Paint.Style.FILL);
        badgePaint.setStyle(Paint.Style.FILL);
        badgeTextPaint.setTextAlign(Paint.Align.CENTER);
        badgeTextPaint.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        shadowPaint.setStyle(Paint.Style.FILL);
        shadowPaint.setColor(0x1A000000);
        shadowPaint.setMaskFilter(new android.graphics.BlurMaskFilter(Ui.dpf(1.8f), android.graphics.BlurMaskFilter.Blur.NORMAL));

        gestureDetector = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onDown(MotionEvent e) {
                return true;
            }

            @Override
            public boolean onSingleTapUp(MotionEvent e) {
                handleTap(e.getX(), e.getY());
                return true;
            }

            @Override
            public boolean onFling(MotionEvent e1, MotionEvent e2, float velocityX, float velocityY) {
                if (e1 == null || e2 == null) {
                    return false;
                }
                float dx = e2.getX() - e1.getX();
                float dy = e2.getY() - e1.getY();
                if (Math.abs(dx) > Ui.dp(38)
                        && Math.abs(dx) > Math.abs(dy) * 1.4f
                        && Math.abs(velocityX) > Math.abs(velocityY)) {
                    if (dx < 0) {
                        swipe(1);
                    } else {
                        swipe(-1);
                    }
                    return true;
                }
                return false;
            }

            @Override
            public void onLongPress(MotionEvent e) {
                // 留白：长按不做奇怪的事。
            }
        });
    }

    public void setOnDateSelectedListener(OnDateSelectedListener listener) {
        this.dateSelectedListener = listener;
    }

    public void setOnMonthSwipedListener(OnMonthSwipedListener listener) {
        this.monthSwipedListener = listener;
    }

    public void setContent(YearMonth month, LocalDate selected, LocalDate today,
                           Map<LocalDate, List<Integer>> dayColors,
                           Map<LocalDate, Integer> dayTotals) {
        this.month = month;
        this.selected = selected;
        this.today = today;
        this.dayColors = dayColors == null ? Collections.emptyMap() : dayColors;
        this.dayTotals = dayTotals == null ? Collections.emptyMap() : dayTotals;
        setContentDescription(month.getYear() + "年" + month.getMonthValue() + "月日历");
        invalidate();
    }

    public YearMonth getMonth() {
        return month;
    }

    private void swipe(int delta) {
        if (monthSwipedListener != null) {
            monthSwipedListener.onMonthSwiped(delta);
        }
    }

    private void handleTap(float x, float y) {
        if (y < getPaddingTop() + weekHeight) {
            return;
        }
        float gridLeft = getPaddingLeft();
        float gridTop = getPaddingTop() + weekHeight;
        int col = (int) ((x - gridLeft) / cellWidth);
        int row = (int) ((y - gridTop) / cellHeight);
        if (col < 0 || col > 6 || row < 0 || row > 5) {
            return;
        }
        LocalDate first = month.atDay(1);
        int offset = first.getDayOfWeek().getValue() - 1;
        LocalDate date = first.minusDays(offset).plusDays(row * 7L + col);
        performClick();
        if (dateSelectedListener != null) {
            dateSelectedListener.onDateSelected(date);
        }
    }

    @Override
    public boolean performClick() {
        super.performClick();
        return true;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        getParent().requestDisallowInterceptTouchEvent(false);
        boolean handled = gestureDetector.onTouchEvent(event);
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            return true;
        }
        return handled || super.onTouchEvent(event);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        int innerWidth = Math.max(1, width - getPaddingLeft() - getPaddingRight());
        weekHeight = Ui.dpf(27);
        cellWidth = innerWidth / 7f;
        cellHeight = Math.max(Ui.dpf(42), cellWidth * 0.95f);
        int desiredHeight = getPaddingTop() + getPaddingBottom()
                + Math.round(weekHeight + cellHeight * 6);
        setMeasuredDimension(
                resolveSize(width, widthMeasureSpec),
                resolveSize(desiredHeight, heightMeasureSpec));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float innerWidth = getWidth() - getPaddingLeft() - getPaddingRight();
        float innerHeight = getHeight() - getPaddingTop() - getPaddingBottom();
        cellWidth = innerWidth / 7f;
        weekHeight = Ui.dpf(27);
        cellHeight = Math.max(Ui.dpf(40), (innerHeight - weekHeight) / 6f);
        float gridTop = getPaddingTop() + weekHeight;

        drawWeekHeader(canvas);
        drawDays(canvas, gridTop);
    }

    private void drawWeekHeader(Canvas canvas) {
        float baseline = getPaddingTop() + weekHeight / 2f
                - (weekPaint.ascent() + weekPaint.descent()) / 2f;
        for (int i = 0; i < 7; i++) {
            int color = (i >= 5) ? Ui.MUTED : Ui.INK_SOFT;
            weekPaint.setColor(color);
            float centerX = getPaddingLeft() + cellWidth * i + cellWidth / 2f;
            canvas.drawText(WEEKDAYS[i], centerX, baseline, weekPaint);
        }
    }

    private void drawDays(Canvas canvas, float gridTop) {
        LocalDate first = month.atDay(1);
        int offset = first.getDayOfWeek().getValue() - 1; // 周一 = 0
        LocalDate gridStart = first.minusDays(offset);

        for (int row = 0; row < 6; row++) {
            for (int col = 0; col < 7; col++) {
                LocalDate date = gridStart.plusDays(row * 7L + col);
                float centerX = getPaddingLeft() + cellWidth * col + cellWidth / 2f;
                float centerY = gridTop + cellHeight * row + cellHeight / 2f;
                boolean inMonth = YearMonth.from(date).equals(month);
                boolean isSelected = inMonth && date.equals(selected);
                boolean isToday = date.equals(today);

                if (isSelected) {
                    fillPaint.setColor(Ui.LIME_SOFT);
                    float halfW = cellWidth / 2f - Ui.dpf(1.5f);
                    float halfH = cellHeight / 2f - Ui.dpf(1.5f);
                    RectF selectedRect = new RectF(
                            centerX - halfW, centerY - halfH,
                            centerX + halfW, centerY + halfH);
                    canvas.drawRoundRect(selectedRect, Ui.dpf(13), Ui.dpf(13), fillPaint);
                }

                List<Integer> colors = inMonth
                        ? dayColors.getOrDefault(date, Collections.emptyList())
                        : Collections.emptyList();

                float radius = Math.min(cellWidth, cellHeight) * 0.335f;
                radius = Math.min(radius, Ui.dpf(18));

                if (!colors.isEmpty()) {
                    drawEventDisk(canvas, centerX, centerY, radius, colors);
                }

                if (isToday) {
                    dotPaint.setColor(isSelected ? Ui.INK : Ui.LIME_DEEP);
                    canvas.drawCircle(centerX, centerY + radius + Ui.dpf(4.3f),
                            Ui.dpf(1.65f), dotPaint);
                }

                // 日期数字最后画，保证永远压在上面。
                int numberColor;
                int textSize = Math.min(Ui.sp(14), Math.round(cellWidth * 0.31f));
                if (!colors.isEmpty()) {
                    numberColor = Ui.WHITE;
                    dayPaint.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
                } else if (!inMonth) {
                    numberColor = Ui.alpha(Ui.MUTED, 118);
                    dayPaint.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
                } else if (isToday) {
                    numberColor = Ui.INK;
                    dayPaint.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
                } else {
                    numberColor = Ui.INK;
                    dayPaint.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
                }
                dayPaint.setColor(numberColor);
                dayPaint.setTextSize(textSize);
                if (!colors.isEmpty()) {
                    dayPaint.setShadowLayer(Ui.dpf(2), 0, Ui.dpf(0.5f), 0x33000000);
                } else {
                    dayPaint.clearShadowLayer();
                }
                float baseline = centerY - (dayPaint.ascent() + dayPaint.descent()) / 2f;
                canvas.drawText(String.valueOf(date.getDayOfMonth()), centerX, baseline, dayPaint);
                dayPaint.clearShadowLayer();

                if (!colors.isEmpty()) {
                    int total = dayTotals.getOrDefault(date, 0);
                    if (total > 1) {
                        drawCountBadge(canvas, centerX, centerY, radius, total);
                    }
                }
            }
        }
    }

    private void drawCountBadge(Canvas canvas, float centerX, float centerY,
                                float radius, int total) {
        String label = total > 9 ? "9+" : String.valueOf(total);
        float bx = centerX + radius * 0.95f;
        float by = centerY - radius * 0.85f;
        float badgeRadius = total > 9 ? Ui.dpf(6.2f) : Ui.dpf(5.3f);
        badgePaint.setColor(Ui.INK);
        canvas.drawCircle(bx, by, badgeRadius, badgePaint);
        badgeTextPaint.setColor(Ui.WHITE);
        badgeTextPaint.setTextSize(Ui.sp(total > 9 ? 6.2f : 7.2f));
        float baseline = by - (badgeTextPaint.ascent() + badgeTextPaint.descent()) / 2f;
        canvas.drawText(label, bx, baseline, badgeTextPaint);
    }

    private void drawEventDisk(Canvas canvas, float cx, float cy, float radius, List<Integer> colors) {
        if (colors.size() == 1) {
            fillPaint.setColor(colors.get(0));
            canvas.drawCircle(cx, cy, radius, fillPaint);
            return;
        }

        // 多事件：把圆切成颜色相等的披萨。
        int shown = Math.min(colors.size(), 4);
        arcRect.set(cx - radius, cy - radius, cx + radius, cy + radius);
        float sweep = 360f / shown;
        for (int i = 0; i < shown; i++) {
            fillPaint.setColor(colors.get(i));
            canvas.drawArc(arcRect, -90f + sweep * i, sweep + 0.6f, true, fillPaint);
        }
        strokePaint.setColor(0xCCFFFFFF);
        strokePaint.setStrokeWidth(Ui.dpf(1.1f));
        canvas.drawCircle(cx, cy, radius - Ui.dpf(0.3f), strokePaint);
    }
}
