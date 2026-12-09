package com.sumax.launcher;
import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;
import java.io.InputStream;
public class AssistantView extends View {
 private final Paint paint=new Paint(3);
 private final String[] modes={"hunter","shadow","guardian"};
 private final String[] emotions={"calm","happy","thinking","surprised","sad","angry","excited"};
 private int mode=1, emotion=0;
 private Bitmap bitmap;
 private Bitmap previousBitmap;
 private int previousMode=-1;
 private final java.util.HashSet<String> missing=new java.util.HashSet<>();
 private final android.util.LruCache<String,Bitmap> cache=new android.util.LruCache<String,Bitmap>(12*1024*1024){@Override protected int sizeOf(String k,Bitmap b){return b.getByteCount();}};
 private final RectF destination=new RectF();
 private final RectF previousDestination=new RectF();
 private boolean powerSaving(){android.os.PowerManager pm=(android.os.PowerManager)getContext().getSystemService(Context.POWER_SERVICE);return pm!=null&&pm.isPowerSaveMode();}
 private boolean speaking;
 private long speechBeatUntil;
 public void markSpeechRange(int length){speechBeatUntil=SystemClock.uptimeMillis()+Math.max(90,Math.min(420,length*65));invalidate();}
 private float motionEnergy=0f;
 private long lastFrame=0L;
 private final android.os.Handler handler=new android.os.Handler(android.os.Looper.getMainLooper());
 private final Runnable resetEmotion=()->setEmotion(0);
 public void setSpeaking(boolean value){speaking=value;if(!value)speechBeatUntil=0;handler.removeCallbacks(resetEmotion);if(!value&&emotion!=0&&emotion!=2)handler.postDelayed(resetEmotion,1800);invalidate();}
 private long changed=SystemClock.uptimeMillis();
 public AssistantView(Context c){super(c);setLayerType(View.LAYER_TYPE_SOFTWARE,null);setOnClickListener(v->setEmotion((emotion+1)%emotions.length));load();}
 public void setMode(int m){handler.removeCallbacks(resetEmotion);mode=Math.max(0,Math.min(m,2));emotion=0;load();}
 public void setEmotion(int e){emotion=Math.max(0,Math.min(e,emotions.length-1));handler.removeCallbacks(resetEmotion);if(!speaking&&emotion!=0&&emotion!=2)handler.postDelayed(resetEmotion,4500);load();}
 private Bitmap read(String path){if(missing.contains(path))return null;Bitmap cached=cache.get(path);if(cached!=null)return cached;try(InputStream in=getContext().getAssets().open(path)){Bitmap b=BitmapFactory.decodeStream(in);if(b!=null)cache.put(path,b);else missing.add(path);return b;}catch(java.io.IOException e){missing.add(path);return null;}}
 private Bitmap talkingFrame;
 private void load(){previousBitmap=previousMode==mode?bitmap:null;previousMode=mode;changed=SystemClock.uptimeMillis();bitmap=read("characters/"+modes[mode]+"/"+emotions[emotion]+".png");if(bitmap==null)bitmap=read("characters/"+modes[mode]+"/calm.png");talkingFrame=read("characters/"+modes[mode]+"/"+emotions[emotion]+"_speaking.png");if(talkingFrame==null)talkingFrame=read("characters/"+modes[mode]+"/speaking.png");setContentDescription(modes[mode]+" "+emotions[emotion]);invalidate();}
 @Override protected void onDetachedFromWindow(){handler.removeCallbacks(resetEmotion);speaking=false;motionEnergy=0f;lastFrame=0L;super.onDetachedFromWindow();}
 @Override public void onWindowFocusChanged(boolean focused){super.onWindowFocusChanged(focused);if(focused)invalidate();}
 @Override protected void onDraw(Canvas c){super.onDraw(c);if(bitmap!=null){float s=Math.min(getWidth()/(float)bitmap.getWidth(),(getHeight()*.94f)/bitmap.getHeight());float w=bitmap.getWidth()*s,h=bitmap.getHeight()*s,x=(getWidth()-w)/2,y=(getHeight()-h)/2+(float)Math.sin(SystemClock.uptimeMillis()/650.0)*getHeight()*.015f;long now=SystemClock.uptimeMillis(); float dt=lastFrame==0?0.033f:Math.min(0.1f,(now-lastFrame)/1000f);lastFrame=now;float target=speaking?1f:0f;motionEnergy+=(target-motionEnergy)*Math.min(1f,dt*8f);float progress=Math.min(1f,(SystemClock.uptimeMillis()-changed)/220f);float breath=(float)Math.sin(now/1100.0)*0.009f;float pulse=1f+(1f-progress)*0.04f+breath+motionEnergy*(float)Math.sin(now/100.0)*0.018f;float tilt=(float)Math.sin(now/(emotion==6?420.0:900.0))*(emotion==6?2.8f:emotion==2?1.2f:emotion==5?1.6f:0.35f)+(emotion==4?-1.5f:0f);y+=(float)Math.sin(now/380.0)*getHeight()*(emotion==6?0.018f:emotion==5?0.006f:0f); c.save();c.rotate(tilt,getWidth()/2f,getHeight()/2f);c.scale(pulse,pulse,getWidth()/2f,getHeight()/2f);paint.setAlpha((int)(180+75*progress));destination.set(x,y,x+w,y+h);Bitmap frame=(speaking&&talkingFrame!=null&&(now<speechBeatUntil||((now/(emotion==4?190:emotion==6?100:130))%2==0)))?talkingFrame:bitmap;if(previousBitmap!=null&&progress<1f){float oldScale=Math.min(getWidth()/(float)previousBitmap.getWidth(),getHeight()*.94f/previousBitmap.getHeight());float ow=previousBitmap.getWidth()*oldScale,oh=previousBitmap.getHeight()*oldScale;paint.setAlpha((int)(255*(1f-progress)));previousDestination.set((getWidth()-ow)/2,(getHeight()-oh)/2,(getWidth()+ow)/2,(getHeight()+oh)/2);c.drawBitmap(previousBitmap,null,previousDestination,paint);paint.setAlpha((int)(255*progress));}else previousBitmap=null;c.drawBitmap(frame,null,destination,paint);paint.setAlpha(255);c.restore();if(isShown()&&hasWindowFocus())postInvalidateDelayed(powerSaving()&&!speaking?150:speaking||motionEnergy>0.02f||progress<1f?33:emotion==0?80:50);}else{paint.setColor(0xffa9b9d4);paint.setTextAlign(Paint.Align.CENTER);paint.setTextSize(14*getResources().getDisplayMetrics().scaledDensity);c.drawText(modes[mode]+" • Artwork pending",getWidth()/2f,getHeight()/2f,paint);}}
}
