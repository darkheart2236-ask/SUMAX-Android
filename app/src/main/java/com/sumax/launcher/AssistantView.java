package com.sumax.launcher;

import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;
import java.io.InputStream;

public class AssistantView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF destination = new RectF();
    private final RectF auraBounds = new RectF();
    private final java.util.HashSet<String> missing = new java.util.HashSet<>();
    private final android.util.LruCache<String, Bitmap> cache = new android.util.LruCache<String, Bitmap>(12 * 1024 * 1024) {
        @Override protected int sizeOf(String k, Bitmap b) { return b.getByteCount(); }
    };
    private final android.os.Handler handler = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable resetEmotion = () -> setEmotion(0);
    private int mode = 1, emotion = 0;
    private Bitmap bitmap, talkingFrame;
    private boolean speaking;
    private long speechBeatUntil, changed = SystemClock.uptimeMillis(), lastFrame;
    private float motionEnergy;
    private final int[] modeColors = {0xff55ddff, 0xffb49aff, 0xffff626d};

    public AssistantView(Context context) {
        super(context);
        setFocusable(true);
        setOnClickListener(v -> setEmotion((emotion + 1) % AvatarMotion.EMOTIONS.length));
        load();
    }
    private boolean powerSaving() {
        android.os.PowerManager pm = (android.os.PowerManager)getContext().getSystemService(Context.POWER_SERVICE);
        return pm != null && pm.isPowerSaveMode();
    }
    public void markSpeechRange(int length) {
        speechBeatUntil = SystemClock.uptimeMillis() + Math.max(90, Math.min(420, length * 65));
        invalidate();
    }
    public void setSpeaking(boolean value) {
        speaking = value;
        if (!value) speechBeatUntil = 0;
        handler.removeCallbacks(resetEmotion);
        if (!value && emotion != 0 && emotion != 2) handler.postDelayed(resetEmotion, 1800);
        updateDescription();
        invalidate();
    }
    public void setMode(int m) {
        handler.removeCallbacks(resetEmotion);
        mode = AvatarMotion.clampMode(m);
        emotion = 0;
        speaking = false;
        speechBeatUntil = 0;
        motionEnergy = 0;
        load();
    }
    public void setEmotion(int e) {
        emotion = AvatarMotion.clampEmotion(e);
        handler.removeCallbacks(resetEmotion);
        if (!speaking && emotion != 0 && emotion != 2) handler.postDelayed(resetEmotion, 4500);
        load();
    }
    private Bitmap read(String path) {
        if (missing.contains(path)) return null;
        Bitmap cached = cache.get(path);
        if (cached != null) return cached;
        try (InputStream in = getContext().getAssets().open(path)) {
            Bitmap result = BitmapFactory.decodeStream(in);
            if (result != null) cache.put(path, result);
            else missing.add(path);
            return result;
        } catch (java.io.IOException e) {
            missing.add(path);
            return null;
        }
    }
    private void load() {
        changed = SystemClock.uptimeMillis();
        bitmap = read(AvatarMotion.asset(mode, emotion, false));
        if (bitmap == null) bitmap = read(AvatarMotion.calmAsset(mode));
        talkingFrame = read(AvatarMotion.asset(mode, emotion, true));
        if (talkingFrame == null) talkingFrame = read("characters/" + AvatarMotion.MODES[mode] + "/speaking.png");
        updateDescription();
        invalidate();
    }
    private void updateDescription() {
        setContentDescription(AvatarMotion.MODES[mode] + " " + AvatarMotion.EMOTIONS[emotion]
                + (speaking ? ", speaking" : "") + ". Tap to preview next emotion.");
    }
    @Override protected void onDetachedFromWindow() {
        handler.removeCallbacks(resetEmotion);
        speaking = false;
        speechBeatUntil = 0;
        motionEnergy = 0;
        lastFrame = 0;
        super.onDetachedFromWindow();
    }
    @Override public void onWindowFocusChanged(boolean focused) {
        super.onWindowFocusChanged(focused);
        if (focused) { lastFrame = 0; invalidate(); }
    }
    @Override protected void onVisibilityChanged(View changedView, int visibility) {
        super.onVisibilityChanged(changedView, visibility);
        if (visibility == VISIBLE) { lastFrame = 0; invalidate(); }
    }
    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (getWidth() <= 0 || getHeight() <= 0) return;
        if (bitmap == null) {
            paint.setColor(0xffa9b9d4);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize(14 * getResources().getDisplayMetrics().scaledDensity);
            canvas.drawText(AvatarMotion.MODES[mode] + " artwork unavailable", getWidth()/2f, getHeight()/2f, paint);
            return;
        }
        long now = SystemClock.uptimeMillis();
        float dt = lastFrame == 0 ? .033f : Math.min(.1f, (now-lastFrame)/1000f);
        lastFrame = now;
        boolean beat = speaking && (now < speechBeatUntil || (now / 130) % 2 == 0);
        motionEnergy += ((beat ? 1f : 0f) - motionEnergy) * Math.min(1f, dt * 9f);
        boolean lowPower = powerSaving();
        AvatarMotion.Frame f = AvatarMotion.frame(mode, emotion, now - changed, motionEnergy, lowPower);
        Bitmap frame = beat && talkingFrame != null ? talkingFrame : bitmap;
        // Fit a transparent sprite inside the avatar area without clipping its feet or weapon.
        float fit = Math.min(getWidth() * .85f / frame.getWidth(), getHeight() * .75f / frame.getHeight());
        float w = frame.getWidth() * fit;
        float h = frame.getHeight() * fit;
        float cx = getWidth() / 2f;
        float cy = getHeight() * .49f + f.y * getHeight();
        float transition = Math.min(1f, (now - changed) / 200f);
        float scale = f.scale * (.97f + .03f * transition);
        destination.set(cx - w/2, cy - h/2, cx + w/2, cy + h/2);

        // The aura conveys the current reaction even without optional facial sprites.
        paint.setColor(emotion == 0 ? modeColors[mode] : AvatarMotion.aura(emotion));
        paint.setAlpha((int)(32 + 90 * f.energy));
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(1f, getResources().getDisplayMetrics().density));
        float radius = w * (.46f + f.energy * .12f);
        auraBounds.set(cx-radius, cy+h*.42f, cx+radius, cy+h*.54f);
        canvas.drawOval(auraBounds, paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setAlpha(255);
        canvas.save();
        canvas.rotate(f.angle, cx, cy + h*.26f);
        canvas.scale(scale, scale, cx, cy);
        canvas.drawBitmap(frame, null, destination, paint);
        canvas.restore();
        paint.setColor(emotion == 0 ? modeColors[mode] : AvatarMotion.aura(emotion));
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(11 * getResources().getDisplayMetrics().scaledDensity);
        float baseline = getHeight() - 4 * getResources().getDisplayMetrics().density;
        if (getHeight() > 80 * getResources().getDisplayMetrics().density)
            canvas.drawText(AvatarMotion.EMOTIONS[emotion].toUpperCase(java.util.Locale.ROOT)
                    + (speaking ? " · SPEAKING" : ""), cx, baseline, paint);
        if (isShown() && hasWindowFocus()) postInvalidateDelayed(lowPower && !speaking ? 150 : speaking ? 33 : 50);
    }
}
