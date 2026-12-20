package org.grimmoir.luneralite;

import android.graphics.*;
import android.media.audiofx.Equalizer;
import android.view.*;
import android.widget.*;
import java.util.Locale;

final class TonePanel extends View {
    final Library a;
    final Equalizer eq;
    final Library.Page page;
    final int min,max;
    final int[] levels;
    final SeekBar[] sliders;
    final TextView[] values;
    final TextView[] chips=new TextView[4];
    final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);

    TonePanel(Library owner,Equalizer effect){
        super(owner);a=owner;eq=effect;page=a.new Page("Equalizer");
        short[] range=eq.getBandLevelRange();min=range[0];max=range[1];
        int n=eq.getNumberOfBands();
        if(n<1||max<=min)throw new IllegalArgumentException();
        levels=new int[n];sliders=new SeekBar[n];values=new TextView[n];
        LinearLayout b=page.block();
        a.pageSwitch(b,"Equalizer","eq",false,()->{
            try{eq.setEnabled(a.prefs.getBoolean("eq",false));}
            catch(RuntimeException e){unavailable();}
        });
        b.addView(this,-1,a.dp(92));
        LinearLayout row=a.box(true);row.setPadding(a.dp(6),0,a.dp(6),a.dp(8));
        String[] names={"Flat","Bass","Voice","Bright"};
        for(int i=0;i<4;i++){
            int j=i;
            chips[i]=a.button(names[i],14,()->preset(j));
            a.fill(row,chips[i]);
        }
        b.addView(row);
        LinearLayout bands=page.block();bands.setPadding(a.dp(10),a.dp(6),a.dp(10),a.dp(6));
        for(short i=0;i<n;i++){
            int band=i,hz=eq.getCenterFreq(i)/1000;
            String name=hz<1000?hz+" Hz":String.format(Locale.ROOT,"%.1f kHz",hz/1000f);
            LinearLayout r=a.box(true);
            r.addView(a.label(name,12,a.FG),a.dp(73),a.dp(48));
            SeekBar slider=a.slider(0,v->{if(change(band,v+min))highlight(-1);});
            sliders[i]=slider;slider.setContentDescription(name);slider.setMax(max-min);a.fill(r,slider);
            values[i]=a.label("",12,a.MUTED);values[i].setGravity(Gravity.CENTER);
            r.addView(values[i],a.dp(61),a.dp(48));bands.addView(r);
            drawValue(i,eq.getBandLevel(i));
        }
        a.note(bands,"Gain in dB   ·   Swipe a band to fine-tune");
        highlight(a.prefs.getInt("tonePreset",-1));
        page.show();
    }
    void unavailable(){page.dialog.dismiss();a.toast("The audio session changed. Reopen Equalizer.");}
    void drawValue(int i,int level){
        levels[i]=level;sliders[i].setProgress(level-min);
        values[i].setText(String.format(Locale.ROOT,"%+.1f",level/100f));
        invalidate();
    }
    boolean change(int i,int value){
        try{
            value=Math.min(max,Math.max(min,value));
            eq.setBandLevel((short)i,(short)value);
            drawValue(i,value);
            a.prefs.edit().putInt("band"+i,value).apply();
            return true;
        }catch(RuntimeException ex){unavailable();return false;}
    }
    void highlight(int current){
        for(int i=0;i<4;i++){
            chips[i].setBackground(i==current?a.shape(a.PINK,19):null);
            chips[i].setTextColor(i==current?a.INK:a.FG);
        }
        if(a.prefs.getInt("tonePreset",-1)!=current)a.prefs.edit().putInt("tonePreset",current).apply();
    }
    void preset(int index){
        for(int i=0;i<levels.length;i++){
            float x=i/(float)Math.max(1,levels.length-1);
            int value=index==0?0:index==1?Math.round(500*(1-x)*(1-x)):index==2?Math.round(400-950*Math.abs(x-.55f)):Math.round(450*x*x);
            if(!change(i,value))return;
        }
        highlight(index);
    }
    @Override protected void onDraw(Canvas canvas){
        int pad=a.dp(16),w=getWidth()-pad*2,h=getHeight()-pad*2;
        paint.setColor(a.SOFT);paint.setStrokeWidth(a.dp(1));
        for(int j=0;j<=4;j++)canvas.drawLine(pad,pad+j*h/4f,pad+w,pad+j*h/4f,paint);
        paint.setColor(a.PINK);paint.setStrokeWidth(a.dp(2));
        float lastX=0,lastY=0;
        for(int i=0;i<levels.length;i++){
            float x=pad+w*i/(float)Math.max(1,levels.length-1),y=pad+h*(max-levels[i])/(float)(max-min);
            if(i>0)canvas.drawLine(lastX,lastY,x,y,paint);
            canvas.drawCircle(x,y,a.dp(4),paint);lastX=x;lastY=y;
        }
    }
}
