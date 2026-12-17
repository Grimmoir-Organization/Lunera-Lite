package org.grimmoir.luneralite;

import android.graphics.*;
import android.graphics.drawable.Drawable;

// All paths share a 24-unit grid and inherit the active tab colour.
final class Glyph extends Drawable {
    static final int SONG=0,FOLDER=1,LIST=2,FAV=3,CLOCK=4,FIND=5,MORE=6,PLAY=7,PAUSE=8,NEXT=9,BACK=10,PREV=11;
    final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    final int kind;
    Glyph(int type,int color,int size){
        kind=type;
        setBounds(0,0,size,size);
        p.setColor(color);p.setStrokeWidth(1.9f);
        p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
    }
    void line(Canvas c,float a,float b,float x,float y){c.drawLine(a,b,x,y,p);}
    public void draw(Canvas c){
        int save=c.save();c.translate(getBounds().left,getBounds().top);
        c.scale(getBounds().width()/24f,getBounds().height()/24f);
        Path path=new Path();
        p.setStyle(Paint.Style.STROKE);
        switch(kind){
            case SONG:
                line(c,8,17,8,6);line(c,8,6,20,3);line(c,20,3,20,14);
                p.setStyle(Paint.Style.FILL);c.drawCircle(5.5f,17.5f,3.4f,p);c.drawCircle(17.5f,14.5f,3.4f,p);break;
            case FOLDER:
                path.moveTo(2,6);path.lineTo(2,18);path.quadTo(2,20,4,20);path.lineTo(20,20);
                path.quadTo(22,20,22,18);path.lineTo(22,9);path.quadTo(22,7,20,7);
                path.lineTo(12,7);path.lineTo(9,4);path.lineTo(4,4);path.quadTo(2,4,2,6);c.drawPath(path,p);break;
            case LIST:
                for(int i=5;i<20;i+=7){line(c,3,i,4,i);line(c,9,i,21,i);}break;
            case FAV:
                path.moveTo(12,21);path.cubicTo(-10,6,9,-1,12,8);path.cubicTo(15,-1,34,6,12,21);c.drawPath(path,p);break;
            case CLOCK:c.drawCircle(12,12,9,p);line(c,12,7,12,12);line(c,12,12,16,14);break;
            case FIND:c.drawCircle(10,10,7,p);line(c,15,15,21,21);break;
            case MORE:p.setStyle(Paint.Style.FILL);for(int i=5;i<20;i+=7)c.drawCircle(12,i,1.8f,p);break;
            case BACK:line(c,4,12,20,12);line(c,4,12,11,5);line(c,4,12,11,19);break;
            case PAUSE:p.setStrokeWidth(4);line(c,8,5,8,19);line(c,16,5,16,19);break;
            case PREV:c.scale(-1,1,12,12);
            default:
                if(kind!=PLAY)line(c,20,5,20,19);
                path.moveTo(6,4);path.lineTo(18,12);path.lineTo(6,20);path.close();
                p.setStyle(Paint.Style.FILL);c.drawPath(path,p);
        }
        c.restoreToCount(save);
    }
    public void setAlpha(int alpha){p.setAlpha(alpha);}
    public void setColorFilter(ColorFilter f){p.setColorFilter(f);}
    public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
