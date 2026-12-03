package com.event.clock.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;

/**
 * 自绘取色器。
 *
 * 直接用坐标命中，不依赖子 View 的点击分发，避免色块在 Dialog/ScrollView 里
 * 出现“看得到但点不动”的问题。
 */
public class ColorPickerView extends View {

    public interface OnColorSelectedListener {
        void onColorSelected(int color);
    }

    private static final int COLUMNS = 7;

    private final int[] colors;
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint checkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path checkPath = new Path();

    private int selectedIndex;
    private int pressedIndex = -1;
    private float downX;
    private float downY;
    private int cellSize;
    private int gap;
    private int gridWidth;
    private int gridHeight;
    private float touchSlop;

    private OnColorSelectedListener listener;

    public ColorPickerView(Context context, int[] colors, int selectedColor) {
        super(context);
        this.colors = colors.clone();
        this.selectedIndex = indexOf(selectedColor);
        if (selectedIndex < 0) {
            selectedIndex = 0;
        }
        this.touchSlop = android.view.ViewConfiguration.get(context).getScaledTouchSlop();
        fillPaint.setStyle(Paint.Style.FILL);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(Ui.dpf(1.6f));
        strokePaint.setColor(Ui.INK);
        checkPaint.setStyle(Paint.Style.STROKE);
        checkPaint.setStrokeWidth(Ui.dpf(2.2f));
        checkPaint.setColor(Ui.WHITE);
        checkPaint.setStrokeCap(Paint.Cap.ROUND);
        checkPaint.setStrokeJoin(Paint.Join.ROUND);
        setClickable(true);
        setFocusable(true);
        setContentDescription("颜色选择，共 " + colors.length + " 种颜色");
    }

    public void setOnColorSelectedListener(OnColorSelectedListener listener) {
        this.listener = listener;
    }

    public int getSelectedColor() {
        return colors[selectedIndex];
    }

    public void setSelectedColor(int color) {
        int index = indexOf(color);
        if (index >= 0) {
            selectedIndex = index;
            invalidate();
        }
    }

    private int indexOf(int color) {
        for (int i = 0; i < colors.length; i++) {
            if (colors[i] == color) {
                return i;
            }
        }
        return -1;
    }

    private int rows() {
        return (colors.length + COLUMNS - 1) / COLUMNS;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int widthMode = MeasureSpec.getMode(widthMeasureSpec);
        int widthSize = MeasureSpec.getSize(widthMeasureSpec);
        if (widthMode == MeasureSpec.UNSPECIFIED) {
            widthSize = Ui.dp(280);
        }
        gap = Ui.dp(9);
        int available = Math.max(0, widthSize - getPaddingLeft() - getPaddingRight());
        cellSize = (available - gap * (COLUMNS - 1)) / COLUMNS;
        cellSize = Math.max(Ui.dp(26), Math.min(cellSize, Ui.dp(40)));
        gridWidth = cellSize * COLUMNS + gap * (COLUMNS - 1);
        gridHeight = cellSize * rows() + gap * (rows() - 1);
        int desiredHeight = getPaddingTop() + getPaddingBottom() + gridHeight;
        setMeasuredDimension(
                resolveSize(widthSize, widthMeasureSpec),
                resolveSize(desiredHeight, heightMeasureSpec));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float startX = getPaddingLeft()
                + (getWidth() - getPaddingLeft() - getPaddingRight() - gridWidth) / 2f;
        float startY = getPaddingTop();

        for (int i = 0; i < colors.length; i++) {
            int row = i / COLUMNS;
            int col = i % COLUMNS;
            float cx = startX + col * (cellSize + gap) + cellSize / 2f;
            float cy = startY + row * (cellSize + gap) + cellSize / 2f;
            float radius = cellSize / 2f - Ui.dpf(1.5f);

            fillPaint.setColor(colors[i]);
            if (pressedIndex == i) {
                // 按下时轻轻放大
                canvas.drawCircle(cx, cy, radius + Ui.dpf(1.5f), fillPaint);
            } else {
                canvas.drawCircle(cx, cy, radius, fillPaint);
            }

            if (i == selectedIndex) {
                canvas.drawCircle(cx, cy, radius + Ui.dpf(3.4f), strokePaint);
                float r = radius;
                checkPath.reset();
                checkPath.moveTo(cx - r * 0.38f, cy + r * 0.02f);
                checkPath.lineTo(cx - r * 0.08f, cy + r * 0.32f);
                checkPath.lineTo(cx + r * 0.42f, cy - r * 0.3f);
                canvas.drawPath(checkPath, checkPaint);
            }
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = event.getX();
                downY = event.getY();
                pressedIndex = hitIndex(event.getX(), event.getY());
                invalidate();
                return true;
            case MotionEvent.ACTION_MOVE:
                if (Math.abs(event.getX() - downX) > touchSlop
                        || Math.abs(event.getY() - downY) > touchSlop) {
                    pressedIndex = -1;
                    invalidate();
                }
                return true;
            case MotionEvent.ACTION_UP:
                int hit = hitIndex(event.getX(), event.getY());
                if (pressedIndex >= 0 && pressedIndex == hit) {
                    select(pressedIndex);
                }
                pressedIndex = -1;
                invalidate();
                performClick();
                return true;
            case MotionEvent.ACTION_CANCEL:
                pressedIndex = -1;
                invalidate();
                return true;
            default:
                return super.onTouchEvent(event);
        }
    }

    @Override
    public boolean performClick() {
        super.performClick();
        return true;
    }

    private void select(int index) {
        if (index < 0 || index >= colors.length) {
            return;
        }
        selectedIndex = index;
        invalidate();
        performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        if (listener != null) {
            listener.onColorSelected(colors[index]);
        }
    }

    private int hitIndex(float x, float y) {
        float startX = getPaddingLeft()
                + (getWidth() - getPaddingLeft() - getPaddingRight() - gridWidth) / 2f;
        float startY = getPaddingTop();
        if (x < startX || y < startY) {
            return -1;
        }
        int col = (int) ((x - startX) / (cellSize + gap));
        int row = (int) ((y - startY) / (cellSize + gap));
        if (col < 0 || col >= COLUMNS || row < 0 || row >= rows()) {
            return -1;
        }
        float localX = (x - startX) - col * (float) (cellSize + gap);
        float localY = (y - startY) - row * (float) (cellSize + gap);
        if (localX > cellSize || localY > cellSize) {
            return -1;
        }
        int index = row * COLUMNS + col;
        return index < colors.length ? index : -1;
    }
}
