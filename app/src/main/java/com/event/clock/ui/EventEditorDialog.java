package com.event.clock.ui;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.text.InputFilter;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.event.clock.R;
import com.event.clock.data.AppDatabase;
import com.event.clock.data.Event;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/**
 * 自定义怪事件：选个 emoji、起个名字、挑一种颜色。
 */
public final class EventEditorDialog extends Dialog {

    private static final String[] EMOJIS = {
            "💩", "💦", "🔥", "🌙", "☕", "🍺", "🍜", "🎮",
            "🏃", "📚", "😴", "🩸", "❤️", "🧠", "🐟", "🌀"
    };

    public static final int[] COLORS = {
            0xFF8A5A35, 0xFFC2410C, 0xFFB91C1C, 0xFFBE123C,
            0xFFA21CAF, 0xFF7C3AED, 0xFF4F46E5, 0xFF2563EB,
            0xFF0369A1, 0xFF0F766E, 0xFF15803D, 0xFF4D7C0F,
            0xFFA16207, 0xFF57534E
    };

    private static final String[] INSPIRATIONS = {
            "撸管", "深夜撸串", "准点下班", "喝一杯", "健身", "emo",
            "熬夜", "看书", "约会", "发呆", "喝奶茶", "骂老板",
            "做春梦", "吃火锅", "没有拉出来", "早睡成功"
    };

    private final Activity activity;
    private final AppDatabase database;
    private final Event existing;
    private final Runnable onSaved;
    private final Random random = new Random();

    private String selectedEmoji;
    private int selectedColor;
    private EditText nameInput;
    private TextView preview;
    private TextView previewName;
    private FlowLayout emojiFlow;
    private ColorPickerView colorPicker;

    public EventEditorDialog(Activity activity, AppDatabase database, Event existing, Runnable onSaved) {
        super(activity, R.style.Theme_EventClock_Editor);
        this.activity = activity;
        this.database = database;
        this.existing = existing;
        this.onSaved = onSaved;
        this.selectedEmoji = existing == null ? "🌀" : existing.emoji;
        this.selectedColor = existing == null ? COLORS[5] : existing.color;

        build();
    }

    private void build() {
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout root = Ui.vertical(activity);
        root.setBackground(Ui.rounded(Ui.SURFACE, 26));
        root.setPadding(Ui.dp(20), Ui.dp(18), Ui.dp(20), Ui.dp(14));

        // 顶部小把手
        View handle = new View(activity);
        handle.setBackground(Ui.rounded(Ui.LINE, 2));
        LinearLayout.LayoutParams handleLp = new LinearLayout.LayoutParams(Ui.dp(34), Ui.dp(3));
        handleLp.gravity = Gravity.CENTER_HORIZONTAL;
        handle.setLayoutParams(handleLp);
        root.addView(handle);

        TextView kicker = Ui.text(activity, "EVENT / 自定义", 10, Ui.LIME_DEEP, Ui.SANS_BOLD);
        Ui.setLetterSpacing(kicker, 0.16f);
        LinearLayout.LayoutParams kickerLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        kickerLp.topMargin = Ui.dp(16);
        root.addView(kicker, kickerLp);

        TextView title = Ui.text(activity,
                existing == null ? "造一个怪事件" : "改一下这个事件",
                24, Ui.INK, Ui.SERIF);
        title.setPadding(0, Ui.dp(4), 0, 0);
        root.addView(title);

        TextView subtitle = Ui.text(activity,
                existing == null ? "它会变成日历上的一个颜色圆。" : "名字、表情和颜色都可以重新选。",
                12, Ui.MUTED, Ui.SANS);
        LinearLayout.LayoutParams subtitleLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        subtitleLp.topMargin = Ui.dp(5);
        root.addView(subtitle, subtitleLp);

        // 预览
        LinearLayout previewRow = Ui.horizontal(activity);
        previewRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams previewRowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        previewRowLp.topMargin = Ui.dp(18);
        root.addView(previewRow, previewRowLp);

        preview = new TextView(activity);
        preview.setGravity(Gravity.CENTER);
        preview.setTextSize(26);
        preview.setText(selectedEmoji);
        preview.setBackground(Ui.circle(selectedColor));
        previewRow.addView(preview, new LinearLayout.LayoutParams(Ui.dp(54), Ui.dp(54)));

        LinearLayout previewText = Ui.vertical(activity);
        LinearLayout.LayoutParams previewTextLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        previewTextLp.leftMargin = Ui.dp(13);
        previewRow.addView(previewText, previewTextLp);

        TextView previewLabel = Ui.text(activity, "即将出现在日历上的样子", 10, Ui.MUTED, Ui.SANS_MEDIUM);
        Ui.setLetterSpacing(previewLabel, 0.06f);
        previewText.addView(previewLabel);

        previewName = Ui.text(activity, "某个怪事件", 16, Ui.INK, Ui.SANS_BOLD);
        LinearLayout.LayoutParams previewNameLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        previewNameLp.topMargin = Ui.dp(4);
        previewText.addView(previewName, previewNameLp);

        // 可滚动表单
        ScrollView scroll = new ScrollView(activity);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setClipToPadding(false);
        scroll.setPadding(0, Ui.dp(4), 0, Ui.dp(4));
        LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        scrollLp.topMargin = Ui.dp(6);
        root.addView(scroll, scrollLp);

        LinearLayout form = Ui.vertical(activity);
        scroll.addView(form);

        form.addView(sectionLabel("先挑一个颜色"));
        colorPicker = new ColorPickerView(activity, COLORS, selectedColor);
        colorPicker.setOnColorSelectedListener(color -> {
            selectedColor = color;
            preview.setBackground(Ui.circle(selectedColor));
        });
        LinearLayout.LayoutParams colorLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        colorLp.topMargin = Ui.dp(9);
        form.addView(colorPicker, colorLp);

        form.addView(sectionLabel("给它起个名字"));
        LinearLayout nameRow = Ui.horizontal(activity);
        nameRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams nameRowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nameRowLp.topMargin = Ui.dp(9);
        form.addView(nameRow, nameRowLp);

        nameInput = new EditText(activity);
        nameInput.setSingleLine(true);
        nameInput.setText(existing == null ? "" : existing.name);
        nameInput.setHint("比如：撸管、深夜奶茶、健身……");
        nameInput.setHintTextColor(Ui.alpha(Ui.MUTED, 190));
        nameInput.setTextColor(Ui.INK);
        nameInput.setTextSize(15);
        nameInput.setTypeface(Ui.SANS);
        nameInput.setPadding(Ui.dp(13), Ui.dp(11), Ui.dp(13), Ui.dp(11));
        nameInput.setBackground(Ui.rippleStroke(Ui.SURFACE_SOFT, 14, 1, Ui.LINE, 0x15000000));
        nameInput.setFilters(new InputFilter[]{new InputFilter.LengthFilter(10)});
        nameInput.setImeOptions(EditorInfo.IME_ACTION_DONE);
        nameInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                save();
                return true;
            }
            return false;
        });
        nameInput.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                updatePreviewName();
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {
            }
        });
        nameRow.addView(nameInput, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView inspire = Ui.pill(activity, "灵感", Ui.LIME_SOFT, Ui.INK, 14,
                12, 9, 0x22000000);
        LinearLayout.LayoutParams inspireLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        inspireLp.leftMargin = Ui.dp(8);
        nameRow.addView(inspire, inspireLp);
        inspire.setOnClickListener(v -> fillInspiration());

        form.addView(sectionLabel("选一张脸"));
        emojiFlow = new FlowLayout(activity);
        emojiFlow.setSpacing(Ui.dp(8), Ui.dp(8));
        LinearLayout.LayoutParams emojiLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        emojiLp.topMargin = Ui.dp(9);
        form.addView(emojiFlow, emojiLp);
        for (String emoji : EMOJIS) {
            emojiFlow.addView(makeEmojiButton(emoji));
        }

        // 底部按钮
        LinearLayout buttons = Ui.horizontal(activity);
        buttons.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams buttonsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        buttonsLp.topMargin = Ui.dp(12);
        root.addView(buttons, buttonsLp);

        TextView cancel = Ui.pill(activity, "算了", Ui.SURFACE_SOFT, Ui.INK, 22,
                20, 13, 0x22000000);
        buttons.addView(cancel, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, Ui.dp(48)));
        cancel.setOnClickListener(v -> dismiss());

        View gap = new View(activity);
        buttons.addView(gap, new LinearLayout.LayoutParams(0, 1, 1f));

        TextView save = Ui.pill(activity, existing == null ? "就这个" : "保存", Ui.LIME, Ui.INK, 22,
                24, 13, 0x33000000);
        save.setTypeface(Ui.SANS_BOLD);
        buttons.addView(save, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, Ui.dp(48)));
        save.setOnClickListener(v -> save());

        setContentView(root);
        Window window = getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            window.setDimAmount(0.5f);
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
            window.setGravity(Gravity.CENTER);
            android.util.DisplayMetrics metrics = activity.getResources().getDisplayMetrics();
            window.setLayout(Math.round(metrics.widthPixels * 0.92f),
                    Math.round(metrics.heightPixels * 0.86f));
            window.setWindowAnimations(R.style.EditorAnimation);
        }
        setCanceledOnTouchOutside(true);
        updatePreviewName();
        refreshEmojiSelection();
    }

    private TextView sectionLabel(String text) {
        TextView label = Ui.text(activity, text, 12, Ui.INK_SOFT, Ui.SANS_BOLD);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(18);
        label.setLayoutParams(lp);
        return label;
    }

    private TextView makeEmojiButton(String emoji) {
        TextView button = new TextView(activity);
        button.setText(emoji);
        button.setTextSize(19);
        button.setGravity(Gravity.CENTER);
        button.setTag(emoji);
        button.setBackground(Ui.ripple(Color.TRANSPARENT, 20, 0x22000000));
        button.setOnClickListener(v -> {
            selectedEmoji = emoji;
            preview.setText(selectedEmoji);
            refreshEmojiSelection();
        });
        button.setLayoutParams(new ViewGroup.LayoutParams(Ui.dp(36), Ui.dp(36)));
        return button;
    }

    private void refreshEmojiSelection() {
        if (emojiFlow == null) {
            return;
        }
        for (int i = 0; i < emojiFlow.getChildCount(); i++) {
            TextView button = (TextView) emojiFlow.getChildAt(i);
            boolean selected = selectedEmoji.equals(button.getTag());
            if (selected) {
                button.setBackground(Ui.circle(Ui.LIME_SOFT, 1.4f, Ui.INK));
                button.setScaleX(1.08f);
                button.setScaleY(1.08f);
            } else {
                button.setBackground(Ui.ripple(Color.TRANSPARENT, 20, 0x22000000));
                button.setScaleX(1f);
                button.setScaleY(1f);
            }
        }
    }

    private void updatePreviewName() {
        if (nameInput == null || previewName == null) {
            return;
        }
        String name = nameInput.getText().toString().trim();
        previewName.setText(name.isEmpty() ? "某个怪事件" : name);
    }

    private void fillInspiration() {
        String name = INSPIRATIONS[random.nextInt(INSPIRATIONS.length)];
        selectedEmoji = EMOJIS[random.nextInt(EMOJIS.length)];
        selectedColor = COLORS[random.nextInt(COLORS.length)];
        nameInput.setText(name);
        nameInput.setSelection(name.length());
        preview.setText(selectedEmoji);
        preview.setBackground(Ui.circle(selectedColor));
        refreshEmojiSelection();
        colorPicker.setSelectedColor(selectedColor);
        updatePreviewName();
        nameInput.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK);
    }

    private void save() {
        String name = nameInput.getText().toString().trim();
        if (name.isEmpty()) {
            nameInput.setError("总得给它一个名字");
            nameInput.requestFocus();
            return;
        }
        if (existing == null) {
            database.addEvent(name, selectedEmoji, selectedColor);
        } else {
            database.updateEvent(existing.id, name, selectedEmoji, selectedColor);
        }
        dismiss();
        if (onSaved != null) {
            onSaved.run();
        }
    }
}
