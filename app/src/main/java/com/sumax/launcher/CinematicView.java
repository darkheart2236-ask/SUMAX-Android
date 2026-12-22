package com.sumax.launcher;

import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;
import java.io.InputStream;

/** Full-frame original cinematic preview, separate from the transparent home avatar. */
final class CinematicView extends View {
    private final Bitmap sheet;
    private final int mode;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Rect source=new Rect();
    private final RectF target=new RectF();
    private long start;
    CinematicView(Context c,int mode) {
        super(c);this.mode=AvatarMotion.clampMode(mode);
        Bitmap decoded=null;
        try(InputStream in=c.getAssets().open("cinematics/"+AvatarMotion.MODES[this.mode]+".webp")){
            decoded=BitmapFactory.decodeStream(in);
        }catch(java.io.IOException ignored){}
        sheet=decoded;
        setContentDescription(AvatarMotion.MODES[this.mode]+" original cinematic. Tap to replay.");
        setOnClickListener(v->{start=SystemClock.uptimeMillis();invalidate();});
    }
    boolean isAvailable(){return sheet!=null&&sheet.getWidth()%3==0&&sheet.getHeight()%3==0;}
    @Override protected void onAttachedToWindow(){super.onAttachedToWindow();start=SystemClock.uptimeMillis();invalidate();}
    @Override protected void onDraw(Canvas canvas){
        super.onDraw(canvas);
        if(!isAvailable())return;
        int f=AvatarActing.frame(mode,SystemClock.uptimeMillis()-start);
        int w=sheet.getWidth()/3,h=sheet.getHeight()/3;
        source.set(f%3*w,f/3*h,(f%3+1)*w,(f/3+1)*h);
        float s=Math.min(getWidth()/(float)w,getHeight()/(float)h);
        float x=(getWidth()-w*s)/2,y=(getHeight()-h*s)/2;
        target.set(x,y,x+w*s,y+h*s);
        canvas.drawBitmap(sheet,source,target,paint);
        if(isShown())postInvalidateDelayed(35);
    }
}
