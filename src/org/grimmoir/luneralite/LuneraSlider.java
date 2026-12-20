package org.grimmoir.luneralite;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.widget.SeekBar;

// Keep platform seeking, keyboard and accessibility semantics. Paint the track in-app.
final class LuneraSlider extends SeekBar {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float density;
    private final int tint;
    private final boolean media;
    LuneraSlider(Context context,int tint,boolean media){
        super(context);
        this.tint=tint;this.media=media;
        density=getResources().getDisplayMetrics().density;
        setThumb(null);setBackground(null);setPadding(0,0,0,0);
        setMinimumHeight((int)(36*density));
    }
    @Override protected synchronized void onDraw(Canvas canvas){
        float w=getWidth(),y=getHeight()*.5f;
        float h=density*(isPressed()?14:media?6:5);
        float x=w*(getProgress()/(float)Math.max(1,getMax()));
        paint.setColor(tint);paint.setAlpha(52);
        canvas.drawRoundRect(0,y-h/2,w,y+h/2,h/2,h/2,paint);
        paint.setColor(tint);
        if(x>0)canvas.drawRoundRect(0,y-h/2,x,y+h/2,h/2,h/2,paint);
        if(!media)canvas.drawCircle(Math.max(h,Math.min(w-h,x)),y,h,paint);
    }
    @Override protected void drawableStateChanged(){super.drawableStateChanged();invalidate();}
}
