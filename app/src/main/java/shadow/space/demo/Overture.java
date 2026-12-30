package shadow.space.demo;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.RectF;
import android.view.View;
import android.view.animation.LinearInterpolator;

/** A single continuous, hand-plotted hello. No font or image reveal. */
public final class Overture extends View {
    private final Paint pen = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path handwriting = new Path();
    private final Path visible = new Path();
    private final PathMeasure measure = new PathMeasure();
    private final RectF bounds = new RectF();
    private final ValueAnimator clock = ValueAnimator.ofFloat(0f, 1f);
    private final Runnable completion = this::finish;
    private final int paper;
    private Runnable end;
    private float progress, length, scale;
    private boolean done;

    public Overture(Context context, int paper, int ink, int accent, Runnable end) {
        super(context);
        this.paper = paper;
        this.end = end;
        pen.setColor(ink);
        pen.setStyle(Paint.Style.STROKE);
        pen.setStrokeWidth(3.6f);
        pen.setStrokeCap(Paint.Cap.ROUND);
        pen.setStrokeJoin(Paint.Join.ROUND);
        // A connected pen trajectory: ascender h, open e, two looped l's, o.
        handwriting.moveTo(12, 91);
        handwriting.cubicTo(27, 83, 50, 37, 43, 21);
        handwriting.cubicTo(35, 5, 21, 59, 25, 99);
        handwriting.cubicTo(26, 108, 28, 80, 40, 71);
        handwriting.cubicTo(56, 60, 51, 87, 48, 96);
        handwriting.cubicTo(45, 111, 61, 101, 70, 87);
        handwriting.cubicTo(91, 77, 89, 64, 78, 70);
        handwriting.cubicTo(61, 79, 68, 110, 88, 99);
        handwriting.cubicTo(103, 91, 128, 36, 120, 19);
        handwriting.cubicTo(109, 3, 95, 88, 103, 99);
        handwriting.cubicTo(111, 114, 140, 62, 145, 33);
        handwriting.cubicTo(151, 0, 135, 13, 130, 41);
        handwriting.cubicTo(125, 65, 121, 108, 139, 100);
        handwriting.cubicTo(149, 96, 154, 80, 162, 74);
        handwriting.cubicTo(180, 60, 189, 79, 179, 94);
        handwriting.cubicTo(165, 114, 147, 103, 154, 84);
        handwriting.cubicTo(158, 70, 174, 67, 181, 77);
        handwriting.cubicTo(184, 85, 194, 86, 204, 76);
        handwriting.computeBounds(bounds, true);
        measure.setPath(handwriting, false);
        length = measure.getLength();
        setContentDescription("hello, tap to skip");
        setOnClickListener(view -> finish());
        clock.setDuration(2500);
        clock.setInterpolator(new LinearInterpolator());
        clock.addUpdateListener(animation -> {
            float time = (float) animation.getAnimatedValue();
            progress = smooth(.06f, .72f, time);
            pen.setAlpha(Math.round(255f * (1f - smooth(.88f, 1f, time))));
            invalidate();
        });
        clock.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animator) {
                if (isAttachedToWindow()) finish();
            }
        });
    }

    private static float smooth(float start, float finish, float value) {
        float x = Math.max(0f, Math.min(1f, (value - start) / (finish - start)));
        return x * x * (3f - 2f * x);
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (done) return;
        if (ValueAnimator.areAnimatorsEnabled()) clock.start();
        else post(completion);
    }

    @Override protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);
        scale = Math.min(width * .55f / bounds.width(), height * .24f / bounds.height());
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawColor(paper);
        if (done || scale <= 0f || progress <= 0f) return;
        visible.rewind();
        measure.getSegment(0f, length * progress, visible, true);
        int saved = canvas.save();
        canvas.translate(getWidth() * .5f, getHeight() * .48f);
        canvas.scale(scale, scale);
        canvas.translate(-bounds.centerX(), -bounds.centerY());
        canvas.drawPath(visible, pen);
        canvas.restoreToCount(saved);
    }

    private void release() {
        removeCallbacks(completion);
        clock.removeAllListeners();
        clock.removeAllUpdateListeners();
        clock.cancel();
    }

    private void finish() {
        if (done) return;
        done = true;
        Runnable callback = end;
        end = null;
        release();
        setVisibility(GONE);
        if (callback != null) callback.run();
    }

    @Override protected void onDetachedFromWindow() {
        done = true;
        end = null;
        release();
        super.onDetachedFromWindow();
    }
}
