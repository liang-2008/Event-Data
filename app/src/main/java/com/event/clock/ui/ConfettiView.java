package com.event.clock.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * 记录成功时，在屏幕上来一小把彩色纸屑。
 */
public class ConfettiView extends View {

    private static final class Particle {
        float x;
        float y;
        float vx;
        float vy;
        float gravity;
        float size;
        float rotation;
        float spin;
        int color;
        boolean square;
    }

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final List<Particle> particles = new ArrayList<>();
    private final Random random = new Random();
    private ValueAnimator animator;
    private long animStart;

    public ConfettiView(Context context) {
        super(context);
        setClickable(false);
        setFocusable(false);
        setWillNotDraw(true);
    }

    public void burst(float centerX, float centerY, int mainColor) {
        int[] palette = {
                mainColor, Ui.LIME, Ui.INK, Ui.WHITE,
                Ui.alpha(mainColor, 210), Ui.alpha(Ui.LIME, 200)
        };
        for (int i = 0; i < 34; i++) {
            Particle p = new Particle();
            p.x = centerX;
            p.y = centerY;
            double angle = -Math.PI / 2 + (random.nextDouble() - 0.5) * Math.PI * 1.35;
            float speed = Ui.dpf(3.6f) + random.nextFloat() * Ui.dpf(8.2f);
            p.vx = (float) Math.cos(angle) * speed;
            p.vy = (float) Math.sin(angle) * speed;
            p.gravity = Ui.dpf(0.22f);
            p.size = Ui.dpf(2.5f + random.nextFloat() * 4.5f);
            p.rotation = random.nextFloat() * 360f;
            p.spin = (random.nextFloat() - 0.5f) * 22f;
            p.color = palette[random.nextInt(palette.length)];
            p.square = random.nextBoolean();
            particles.add(p);
        }
        setWillNotDraw(false);
        if (animator != null) {
            animator.cancel();
        }
        animStart = 0;
        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(900);
        animator.setInterpolator(new DecelerateInterpolator(0.7f));
        animator.addUpdateListener(animation -> {
            long now = animation.getCurrentPlayTime();
            float dt = animStart == 0 ? 1f : Math.min(3f, (now - animStart) / 16f);
            animStart = now;
            for (Particle p : particles) {
                p.x += p.vx * dt;
                p.y += p.vy * dt;
                p.vy += p.gravity * dt;
                p.vx *= 0.995f;
                p.rotation += p.spin * dt;
            }
            invalidate();
        });
        animator.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                particles.clear();
                setWillNotDraw(true);
                invalidate();
            }
        });
        animator.start();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        for (Iterator<Particle> iterator = particles.iterator(); iterator.hasNext(); ) {
            Particle p = iterator.next();
            paint.setColor(p.color);
            if (p.square) {
                canvas.save();
                canvas.rotate(p.rotation, p.x, p.y);
                rect.set(p.x - p.size / 2, p.y - p.size / 2, p.x + p.size / 2, p.y + p.size / 2);
                canvas.drawRect(rect, paint);
                canvas.restore();
            } else {
                canvas.drawCircle(p.x, p.y, p.size * 0.45f, paint);
            }
        }
    }
}
