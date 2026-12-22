package com.sumax.launcher;

import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;
import java.io.InputStream;

public class AssistantView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF destination = new RectF();
    private AvatarRig.Mesh rig = new AvatarRig.Mesh(1);
    private AvatarRig.Pose pose = new AvatarRig.Pose();
    private final AvatarRig.Pose desiredPose = new AvatarRig.Pose();
    private boolean poseReady, closeUp;
    private float framing;
    private final Paint facePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path facePath = new Path();
    private final float[] facePoint = new float[2];
    private long actionStart, rangeStart, modeStart;
    private int action = AvatarRig.NONE;
    private String spokenWord="";
    private boolean listening;
    private float gaze, targetGaze, touchOrigin;
    private boolean dragged;
    private final RectF auraBounds = new RectF();
    private final java.util.HashSet<String> missing = new java.util.HashSet<>();
    private final android.util.LruCache<String, Bitmap> cache = new android.util.LruCache<String, Bitmap>(12 * 1024 * 1024) {
        @Override protected int sizeOf(String k, Bitmap b) { return b.getByteCount(); }
    };
    private final android.os.Handler handler = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable resetEmotion = () -> setEmotion(0);
    private int mode = 1, emotion = 0;
    private Bitmap bitmap;
    private boolean speaking;
    private long speechBeatUntil, changed = SystemClock.uptimeMillis(), lastFrame;
    private float motionEnergy;
    private final int[] modeColors = {0xff55ddff, 0xffb49aff, 0xffff626d};

    public AssistantView(Context context) {
        super(context);
        setFocusable(true);
        setOnClickListener(v -> {
            if (dragged) { dragged = false; return; }
            setEmotion((emotion + 1) % AvatarMotion.EMOTIONS.length);
            startAction(emotion == 1 || emotion == 6 ? AvatarRig.CHEER : AvatarRig.NOD);
        });
        setOnLongClickListener(v -> { startAction(AvatarRig.GREET); return true; });
        setOnTouchListener((v,event) -> {
            if (event.getActionMasked() == android.view.MotionEvent.ACTION_DOWN) {
                touchOrigin=event.getX();dragged=false;
            } else if (event.getActionMasked() == android.view.MotionEvent.ACTION_MOVE) {
                if(Math.abs(event.getX()-touchOrigin)>12*getResources().getDisplayMetrics().density) dragged=true;
                targetGaze=AvatarRig.clamp((event.getX()/Math.max(1,getWidth())-.5f)*2,-1,1);
                invalidate();
            } else if(event.getActionMasked()==android.view.MotionEvent.ACTION_UP ||
                    event.getActionMasked()==android.view.MotionEvent.ACTION_CANCEL) {
                targetGaze=0;invalidate();
            }
            return false;
        });
        load();
    }
    private boolean powerSaving() {
        android.os.PowerManager pm = (android.os.PowerManager)getContext().getSystemService(Context.POWER_SERVICE);
        return pm != null && pm.isPowerSaveMode();
    }
    public void markSpeechRange(CharSequence word) {
        rangeStart = SystemClock.uptimeMillis();
        speechBeatUntil = rangeStart + Math.max(100, Math.min(480, word.length() * 65));
        spokenWord=word.toString();
        invalidate();
    }
    public void setListening(boolean value) {
        listening=value;
        if(value)startAction(AvatarRig.LISTEN);
        updateDescription();invalidate();
    }
    public void startAction(int value) {
        action=value;actionStart=SystemClock.uptimeMillis();
        updateDescription();invalidate();
    }
    public void setSpeaking(boolean value) {
        speaking = value;
        if (!value) { speechBeatUntil = 0; rangeStart=0; spokenWord=""; }
        else listening=false;
        handler.removeCallbacks(resetEmotion);
        if (!value && emotion != 0 && emotion != 2) handler.postDelayed(resetEmotion, 1800);
        updateDescription();
        invalidate();
    }
    public void setMode(int m) {
        handler.removeCallbacks(resetEmotion);
        mode = AvatarMotion.clampMode(m);
        rig = new AvatarRig.Mesh(mode);poseReady=false;
        listening=false; action=AvatarRig.NONE; gaze=targetGaze=0; modeStart=SystemClock.uptimeMillis();
        emotion = 0;
        speaking = false;
        speechBeatUntil = 0;
        motionEnergy = 0;
        load();
    }
    public void togglePortrait(){closeUp=!closeUp;updateDescription();invalidate();}
    public boolean isPortrait(){return closeUp;}
    public void setEmotion(int e) {
        emotion = AvatarMotion.clampEmotion(e);
        handler.removeCallbacks(resetEmotion);
        if (!speaking && emotion != 0 && emotion != 2) handler.postDelayed(resetEmotion, 4500);
        int reaction=AvatarActing.reaction(emotion);if(reaction!=AvatarRig.NONE)startAction(reaction);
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
        bitmap = read(AvatarMotion.calmAsset(mode));
        updateDescription();
        invalidate();
    }
    private void updateDescription() {
        setContentDescription(AvatarMotion.MODES[mode] + " " + AvatarMotion.EMOTIONS[emotion]
                + (speaking ? ", speaking" : listening ? ", listening" : "")
                + (action != AvatarRig.NONE ? ", "+AvatarActing.actionLabel(action).toLowerCase(java.util.Locale.ROOT) : "")
                + (closeUp ? ", portrait view" : ", full body view")
                + ". Tap to react; hold to greet; drag to look.");
    }
    @Override protected void onDetachedFromWindow() {
        handler.removeCallbacks(resetEmotion);
        speaking = false; listening=false; action=AvatarRig.NONE;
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
        boolean timedRange=now<speechBeatUntil;
        float phase=timedRange?(now-rangeStart)/(float)Math.max(1,speechBeatUntil-rangeStart):(now%310)/310f;
        int shape=timedRange?AvatarActing.speechShape(spokenWord,phase):AvatarRig.OPEN;
        float syllable=timedRange?AvatarActing.openness(shape,phase,spokenWord.length()):(float)Math.sin(Math.PI * phase);
        float mouthTarget=speaking?Math.max(0,syllable):0;
        motionEnergy += (mouthTarget-motionEnergy)*Math.min(1f,dt*17f);
        gaze+=(targetGaze-gaze)*Math.min(1f,dt*9f);
        if(action!=AvatarRig.NONE && now-actionStart>=AvatarRig.duration(action)){action=AvatarRig.NONE;updateDescription();}
        boolean lowPower = powerSaving();
        AvatarMotion.Frame f = AvatarMotion.frame(mode, emotion, now - changed, motionEnergy, lowPower);
        Bitmap frame = bitmap; // Rig calibrated to the original calm cutout.
        AvatarRig.pose(desiredPose,mode,emotion,now,now-changed,action,now-actionStart,
                speaking,shape,motionEnergy,gaze,lowPower);
        pose.approach(desiredPose,poseReady?dt:1f);poseReady=true;
        framing+=((closeUp?1f:0f)-framing)*Math.min(1,dt*8);
        // Fit a transparent sprite inside the avatar area without clipping its feet or weapon.
        float fit = Math.min(getWidth() * .85f / frame.getWidth(), getHeight() * .75f / frame.getHeight());
        // Optional presentation mode enlarges the head/upper body, never replaces the original artwork.
        float portraitFit=Math.min(getWidth()*.72f/frame.getWidth(),getHeight()*.70f/150f);
        fit+=(portraitFit-fit)*framing;
        float w = frame.getWidth() * fit;
        float h = frame.getHeight() * fit;
        float cx = getWidth() / 2f;
        float cy = getHeight() * .49f + f.y * getHeight();
        float transition = Math.min(1f, (now - changed) / 200f);
        float summon=AvatarRig.smooth((now-modeStart)/360f);
        float scale = f.scale * (.97f + .03f * transition) * (.89f+.11f*summon);
        float top=cy-h/2;
        top+=(getHeight()*.10f-top)*framing;
        destination.set(cx-w/2,top,cx+w/2,top+h);

        // The aura conveys the current reaction even without optional facial sprites.
        paint.setColor(emotion == 0 ? modeColors[mode] : AvatarMotion.aura(emotion));
        paint.setAlpha((int)((32 + 90 * f.energy)*(1-framing)));
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(1f, getResources().getDisplayMetrics().density));
        float radius = w * (.46f + f.energy * .12f);
        auraBounds.set(cx-radius, cy+h*.42f, cx+radius, cy+h*.54f);
        canvas.drawOval(auraBounds, paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setAlpha(255);
        canvas.save();
        canvas.clipRect(0,0,getWidth(),getHeight()*.91f);
        canvas.rotate(f.angle*(1-framing*.7f), cx, cy + h*.26f);
        canvas.scale(scale, scale, cx, cy);
        if(frame.getWidth()==rig.m.width && frame.getHeight()==455){
            float sx=w/rig.m.width,sy=h/455f;
            float[] vertices=rig.deform(pose,destination.left,destination.top,sx,sy);
            canvas.drawBitmapMesh(frame,AvatarRig.COLS,AvatarRig.ROWS,vertices,0,null,0,paint);
            drawFace(canvas,sx,sy);
        }else canvas.drawBitmap(frame,null,destination,paint);
        canvas.restore();
        paint.setColor(emotion == 0 ? modeColors[mode] : AvatarMotion.aura(emotion));
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(11 * getResources().getDisplayMetrics().scaledDensity);
        float baseline = getHeight() - 4 * getResources().getDisplayMetrics().density;
        if (getHeight() > 80 * getResources().getDisplayMetrics().density)
            canvas.drawText(AvatarMotion.EMOTIONS[emotion].toUpperCase(java.util.Locale.ROOT)
                    + (speaking ? " · SPEAKING" : listening ? " · LISTENING" : action!=AvatarRig.NONE ? " · "+AvatarActing.actionLabel(action).toUpperCase(java.util.Locale.ROOT) : closeUp?" · PORTRAIT":""), cx, baseline, paint);
        if (isShown() && hasWindowFocus()) postInvalidateDelayed(lowPower && !speaking ? 100 : 33);
    }

    private void point(float x,float y,float sx,float sy) {
        rig.landmark(x,y,pose,destination.left,destination.top,sx,sy,facePoint);
    }
    private void drawFace(Canvas c,float sx,float sy) {
        AvatarRig.Model m=rig.m;
        if(m.helmet){
            if(pose.eyeGlow>.08f){
                facePaint.setColor(0xffe3adff);facePaint.setAlpha((int)(100*pose.eyeGlow));
                point(m.e1x,m.e1y,sx,sy);c.drawOval(facePoint[0]-3*sx,facePoint[1]-1.1f*sy,facePoint[0]+3*sx,facePoint[1]+1.1f*sy,facePaint);
                point(m.e2x,m.e2y,sx,sy);c.drawOval(facePoint[0]-3*sx,facePoint[1]-1.1f*sy,facePoint[0]+3*sx,facePoint[1]+1.1f*sy,facePaint);
            }
            return;
        }
        if(pose.blink>.55f){
            facePaint.setColor(mode==0?0xff3b2733:0xff733b37);
            facePaint.setAlpha((int)(190*pose.blink));
            facePaint.setStrokeWidth(Math.max(.6f, .9f*sx));
            facePaint.setStyle(Paint.Style.STROKE);
            point(m.e1x,m.e1y,sx,sy);c.drawLine(facePoint[0]-2.7f*sx,facePoint[1],facePoint[0]+2.7f*sx,facePoint[1]-.6f*sy,facePaint);
            point(m.e2x,m.e2y,sx,sy);c.drawLine(facePoint[0]-3.2f*sx,facePoint[1],facePoint[0]+3.2f*sx,facePoint[1]-.8f*sy,facePaint);
            facePaint.setStyle(Paint.Style.FILL);
        }
        if(pose.mouth>.10f || Math.abs(pose.smile)>.2f){
            float mw=(3.0f-1.1f*pose.round+1.1f*pose.wide)*sx;
            float mh=(.25f+2.1f*pose.mouth)*sy;
            point(m.mx,m.my,sx,sy);
            float x=facePoint[0],y=facePoint[1];
            float corner=pose.smile*1.15f*sy;
            facePaint.setColor(mode==0?0xff57343a:0xff803e44);
            facePaint.setAlpha(210);facePaint.setStyle(Paint.Style.FILL);
            facePath.reset();facePath.moveTo(x-mw,y-corner);
            facePath.quadTo(x,y-mh,x+mw,y-corner);
            facePath.quadTo(x,y+mh*1.45f,x-mw,y-corner);facePath.close();
            c.drawPath(facePath,facePaint);
            if(pose.mouth>.42f && pose.round<.6f){
                facePaint.setColor(mode==0?0xffe8d0c5:0xfff9dfd0);facePaint.setAlpha(180);
                c.drawOval(x-mw*.6f,y-mh*.15f,x+mw*.6f,y+mh*.12f,facePaint);
            }
        }
    }
}
