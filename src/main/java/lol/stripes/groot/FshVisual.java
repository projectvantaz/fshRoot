package lol.stripes.groot;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import java.io.InputStream;
import java.util.Random;
import org.json.JSONObject;

/** Animated monochrome fsh logo frames, splash screen and falling-fish overlay. */
final class FshVisual {
    private static final String[] PHASES = {"checking device", "verifying firmware", "reading root state"};
    private static final long PHASE_MS = 620L;
    private static Bitmap[] frames;
    private static long frameDurationMs = 50L;
    private static int frameWidth = 1;
    private static int frameHeight = 1;
    private static boolean loaded;

    private FshVisual() {
    }

    private static synchronized void load(Context context) {
        if (loaded) {
            return;
        }
        loaded = true;
        try {
            InputStream metaIn = context.getAssets().open("fsh_logo/frames.json");
            String json;
            try (InputStream in = metaIn) {
                java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
                byte[] buf = new byte[4096];
                int n;
                while ((n = in.read(buf)) > 0) {
                    out.write(buf, 0, n);
                }
                json = out.toString("UTF-8");
            }
            JSONObject meta = new JSONObject(json);
            int count = meta.getInt("frame_count");
            frameDurationMs = Math.max(16L, meta.optLong("duration_ms", 50L));
            String pattern = meta.optString("frame_pattern", "frame_%02d.png");
            frameWidth = Math.max(1, meta.getInt("width"));
            frameHeight = Math.max(1, meta.getInt("height"));
            frames = new Bitmap[count];
            for (int i = 0; i < count; i++) {
                try (InputStream in = context.getAssets().open("fsh_logo/" + String.format(pattern, i))) {
                    frames[i] = BitmapFactory.decodeStream(in);
                }
            }
        } catch (Exception ignored) {
            frames = new Bitmap[0];
        }
    }

    static int frameCount(Context context) {
        load(context);
        return frames == null ? 0 : frames.length;
    }

    /** Animated brand mark using the keyed monochrome logo frames. */
    static ImageView logo(Context context, int sizeDp) {
        load(context);
        final int px = Ui.dp(context, sizeDp);
        final ImageView view = new ImageView(context) {
            private ValueAnimator animator;

            @Override
            protected void onAttachedToWindow() {
                super.onAttachedToWindow();
                if (frames != null && frames.length > 1) {
                    animator = ValueAnimator.ofInt(0, frames.length - 1);
                    animator.setDuration(frameDurationMs * frames.length);
                    animator.setRepeatCount(ValueAnimator.INFINITE);
                    animator.setInterpolator(new LinearInterpolator());
                    animator.addUpdateListener(a -> setImageBitmap(frames[(Integer) a.getAnimatedValue()]));
                    animator.start();
                }
            }

            @Override
            protected void onDetachedFromWindow() {
                if (animator != null) {
                    animator.cancel();
                    animator = null;
                }
                super.onDetachedFromWindow();
            }
        };
        view.setScaleType(ImageView.ScaleType.FIT_CENTER);
        if (frames != null && frames.length > 0 && frames[0] != null) {
            view.setImageBitmap(frames[0]);
        }
        view.setLayoutParams(new FrameLayout.LayoutParams(px, px, Gravity.CENTER));
        return view;
    }

    /** Splash with animated fish logo, phase captions and monochrome progress bar. */
    static View splash(Context context, Runnable onDone) {
        return new SplashView(context, onDone);
    }

    /** Non-interactive falling fish particles overlaid on the root layout. */
    static void overlayFish(FrameLayout root) {
        load(root.getContext());
        if (frames == null || frames.length == 0) {
            return;
        }
        root.addView(new FishRainView(root.getContext()), new FrameLayout.LayoutParams(-1, -1));
    }

    private static final class SplashView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint bar = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final long startMs = System.currentTimeMillis();
        private final Runnable done;
        private ValueAnimator ticker;

        SplashView(Context context, Runnable done) {
            super(context);
            this.done = done;
            setBackgroundColor(Ui.BG);
            bar.setColor(Color.WHITE);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTypeface(Typeface.DEFAULT_BOLD);
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            ticker = ValueAnimator.ofFloat(0f, 1f);
            ticker.setDuration(PHASE_MS * PHASES.length);
            ticker.setInterpolator(new LinearInterpolator());
            ticker.addUpdateListener(a -> invalidate());
            ticker.start();
            postDelayed(() -> {
                if (done != null) {
                    done.run();
                }
            }, PHASE_MS * PHASES.length);
        }

        @Override
        protected void onDetachedFromWindow() {
            if (ticker != null) {
                ticker.cancel();
                ticker = null;
            }
            super.onDetachedFromWindow();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            long elapsed = System.currentTimeMillis() - startMs;
            int phase = Math.min(PHASES.length - 1, (int) (elapsed / PHASE_MS));
            int cx = getWidth() / 2;
            int cy = getHeight() / 2;

            int size = Ui.dp(getContext(), 180.0f);
            Bitmap frame = null;
            if (frames != null && frames.length > 0) {
                int idx = (int) ((elapsed / Math.max(1L, frameDurationMs)) % frames.length);
                frame = frames[idx];
            }
            if (frame != null) {
                float scale = Math.min((float) size / frameWidth, (float) size / frameHeight);
                int w = Math.round(frameWidth * scale);
                int h = Math.round(frameHeight * scale);
                paint.setAlpha(255);
                canvas.drawBitmap(frame, null,
                        new Rect(cx - w / 2, cy - h / 2 - Ui.dp(getContext(), 58.0f),
                                cx + w / 2, cy + h / 2 - Ui.dp(getContext(), 58.0f)), paint);
            }

            paint.setColor(Color.WHITE);
            paint.setAlpha(255);
            paint.setTextSize(Ui.dp(getContext(), 28.0f));
            canvas.drawText("fsh", cx, cy + Ui.dp(getContext(), 86.0f), paint);

            paint.setAlpha(190);
            paint.setTextSize(Ui.dp(getContext(), 13.0f));
            canvas.drawText(PHASES[phase], cx, cy + Ui.dp(getContext(), 112.0f), paint);

            int bw = Ui.dp(getContext(), 180.0f);
            int bh = Ui.dp(getContext(), 3.0f);
            int top = cy + Ui.dp(getContext(), 136.0f);
            paint.setAlpha(60);
            canvas.drawRect(cx - bw / 2, top, cx + bw / 2, top + bh, paint);
            paint.setAlpha(255);
            float progress = (phase + 1) / (float) PHASES.length;
            canvas.drawRect(cx - bw / 2, top, cx - bw / 2 + bw * progress, top + bh, bar);
        }
    }

    private static final class FishRainView extends View {
        private static final int COUNT = 20;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float[] xFraction = new float[COUNT];
        private final float[] yFraction = new float[COUNT];
        private final float[] scale = new float[COUNT];
        private final float[] rotation = new float[COUNT];
        private final float[] speedDpPerSec = new float[COUNT];
        private final float[] alpha = new float[COUNT];
        private final int[] frameOffset = new int[COUNT];
        private final Handler tick = new Handler(Looper.getMainLooper());
        private long lastMs;
        private int frameTick;
        private final Runnable loop = new Runnable() {
            @Override
            public void run() {
                long now = System.currentTimeMillis();
                float deltaMs = Math.max(0f, Math.min(100f, now - lastMs));
                lastMs = now;
                float heightDp = Math.max(1f, getHeight() / Math.max(1f, Ui.dp(getContext(), 1.0f)));
                float seconds = deltaMs / 1000f;
                for (int i = 0; i < COUNT; i++) {
                    yFraction[i] += speedDpPerSec[i] * seconds / heightDp;
                    if (yFraction[i] > 1.12f) {
                        yFraction[i] = -0.12f;
                    }
                }
                frameTick++;
                invalidate();
                tick.postDelayed(this, 33L);
            }
        };

        FishRainView(Context context) {
            super(context);
            Random rnd = new Random(0x5F46L);
            int n = frames == null ? 1 : frames.length;
            for (int i = 0; i < COUNT; i++) {
                xFraction[i] = rnd.nextFloat();
                yFraction[i] = rnd.nextFloat() * 1.2f - 0.1f;
                scale[i] = 0.35f + rnd.nextFloat() * 0.55f;
                rotation[i] = (rnd.nextFloat() - 0.5f) * 36f;
                speedDpPerSec[i] = 8f + rnd.nextFloat() * 14f;
                alpha[i] = 0.05f + rnd.nextFloat() * 0.09f;
                frameOffset[i] = rnd.nextInt(n);
            }
            setClickable(false);
            setFocusable(false);
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            lastMs = System.currentTimeMillis();
            tick.postDelayed(loop, 33L);
        }

        @Override
        protected void onDetachedFromWindow() {
            tick.removeCallbacks(loop);
            super.onDetachedFromWindow();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            if (frames == null || frames.length == 0) {
                return;
            }
            int baseW = Ui.dp(getContext(), 92.0f);
            int baseH = Math.max(1, Math.round(baseW * (float) frameHeight / Math.max(1, frameWidth)));
            for (int i = 0; i < COUNT; i++) {
                Bitmap frame = frames[(frameTick + frameOffset[i]) % frames.length];
                if (frame == null) {
                    continue;
                }
                int w = Math.max(1, Math.round(baseW * scale[i]));
                int h = Math.max(1, Math.round(baseH * scale[i]));
                int cx = Math.round(xFraction[i] * getWidth());
                int cy = Math.round(yFraction[i] * getHeight());
                paint.setAlpha(Math.round(alpha[i] * 255f));
                canvas.save();
                canvas.rotate(rotation[i], cx, cy);
                canvas.drawBitmap(frame, null,
                        new Rect(cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2), paint);
                canvas.restore();
            }
            paint.setAlpha(255);
        }
    }
}
