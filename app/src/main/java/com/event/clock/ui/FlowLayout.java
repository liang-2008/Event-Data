package com.event.clock.ui;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;

import java.util.ArrayList;
import java.util.List;

/**
 * 一个够用的自动换行布局，给事件胶囊和颜色选择器使用。
 */
public class FlowLayout extends ViewGroup {

    private int horizontalSpacing = 0;
    private int verticalSpacing = 0;
    private final List<Integer> rowHeights = new ArrayList<>();
    private final List<Integer> childRows = new ArrayList<>();
    private final List<Integer> childLefts = new ArrayList<>();

    public FlowLayout(Context context) {
        super(context);
        init(context);
    }

    public FlowLayout(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    private void init(Context context) {
        horizontalSpacing = Ui.dp(8);
        verticalSpacing = Ui.dp(8);
    }

    public void setSpacing(int horizontalPx, int verticalPx) {
        horizontalSpacing = horizontalPx;
        verticalSpacing = verticalPx;
        requestLayout();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int widthSize = MeasureSpec.getSize(widthMeasureSpec);
        int widthMode = MeasureSpec.getMode(widthMeasureSpec);
        int available = widthMode == MeasureSpec.UNSPECIFIED
                ? Integer.MAX_VALUE
                : widthSize - getPaddingLeft() - getPaddingRight();

        rowHeights.clear();
        childRows.clear();
        childLefts.clear();

        int lineWidth = 0;
        int lineHeight = 0;
        int totalHeight = 0;
        int row = 0;
        int count = getChildCount();

        for (int i = 0; i < count; i++) {
            View child = getChildAt(i);
            if (child.getVisibility() == GONE) {
                childRows.add(-1);
                childLefts.add(0);
                continue;
            }
            LayoutParams params = child.getLayoutParams();
            int childWidthSpec;
            if (available == Integer.MAX_VALUE) {
                childWidthSpec = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED);
            } else if (params.width == LayoutParams.MATCH_PARENT) {
                childWidthSpec = MeasureSpec.makeMeasureSpec(available, MeasureSpec.EXACTLY);
            } else {
                childWidthSpec = MeasureSpec.makeMeasureSpec(available, MeasureSpec.AT_MOST);
            }
            int childHeightSpec;
            if (params.height >= 0) {
                childHeightSpec = MeasureSpec.makeMeasureSpec(params.height, MeasureSpec.EXACTLY);
            } else {
                childHeightSpec = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED);
            }
            child.measure(childWidthSpec, childHeightSpec);

            int childWidth = child.getMeasuredWidth();
            int childHeight = child.getMeasuredHeight();

            if (lineWidth > 0 && lineWidth + horizontalSpacing + childWidth > available) {
                rowHeights.add(lineHeight);
                totalHeight += lineHeight + verticalSpacing;
                row++;
                lineWidth = 0;
                lineHeight = 0;
            }

            int left = getPaddingLeft() + lineWidth + (lineWidth > 0 ? horizontalSpacing : 0);
            childRows.add(row);
            childLefts.add(left);
            lineWidth += (lineWidth > 0 ? horizontalSpacing : 0) + childWidth;
            lineHeight = Math.max(lineHeight, childHeight);
        }

        if (lineHeight > 0 || count > 0) {
            rowHeights.add(lineHeight);
            totalHeight += lineHeight;
        }

        int desiredHeight = getPaddingTop() + getPaddingBottom() + totalHeight;
        int measuredHeight = resolveSize(desiredHeight, heightMeasureSpec);
        int measuredWidth = widthMode == MeasureSpec.UNSPECIFIED
                ? Math.min(available, getSuggestedMinimumWidth())
                : widthSize;
        setMeasuredDimension(measuredWidth, measuredHeight);
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int top = getPaddingTop();
        for (int row = 0; row < rowHeights.size(); row++) {
            int rowHeight = rowHeights.get(row);
            for (int i = 0; i < getChildCount(); i++) {
                if (i >= childRows.size() || childRows.get(i) != row) {
                    continue;
                }
                View child = getChildAt(i);
                if (child.getVisibility() == GONE) {
                    continue;
                }
                int left = childLefts.get(i);
                int childHeight = child.getMeasuredHeight();
                int childTop = top + (rowHeight - childHeight) / 2;
                child.layout(left, childTop, left + child.getMeasuredWidth(), childTop + childHeight);
            }
            top += rowHeight + verticalSpacing;
        }
    }

    @Override
    public LayoutParams generateLayoutParams(AttributeSet attrs) {
        return new LayoutParams(getContext(), attrs);
    }

    @Override
    protected LayoutParams generateDefaultLayoutParams() {
        return new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
    }

    @Override
    protected LayoutParams generateLayoutParams(LayoutParams p) {
        return new LayoutParams(p);
    }
}
