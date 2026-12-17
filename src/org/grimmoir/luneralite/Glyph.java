package org.grimmoir.luneralite;

import android.graphics.*;
import android.graphics.drawable.Drawable;

// All paths share a 24-unit grid and inherit the active tab colour.
class Glyph extends Drawable {
    static final int SONG=0,FOLDER=1,LIST=2,FAV=3,CLOCK=4,FIND=5,MORE=6,PLAY=7,PAUSE=8,NEXT=9,BACK=10,PREV=11,FOCUS=12,SHUFFLE=13,REPEAT=14,ONE=15,DOWN=16,RIGHT=17,GEAR=18,SORT=19,IMAGE=20,STOP=21,EQUAL=22,CLOSE=23;
    final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    final int kind,intrinsic;
    @Override public int getIntrinsicWidth(){return intrinsic;}
    @Override public int getIntrinsicHeight(){return intrinsic;}
    Glyph(int type,int color,int size){
        kind=type;intrinsic=size;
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
            case FOCUS:
                c.drawCircle(12,12,8,p);c.drawCircle(12,12,2,p);
                for(int i=0;i<4;i++){line(c,12,1,12,6);c.rotate(90,12,12);}break;
            case SHUFFLE:
                path.moveTo(2,6);path.cubicTo(10,6,11,18,18,18);path.lineTo(22,18);
                path.moveTo(2,18);path.cubicTo(10,18,11,6,18,6);path.lineTo(22,6);c.drawPath(path,p);
                for(int y:new int[]{6,18}){line(c,19,y-3,22,y);line(c,19,y+3,22,y);}break;
            case REPEAT:case ONE:
                path.moveTo(3,11);path.quadTo(3,6,8,6);path.lineTo(20,6);
                path.lineTo(17,3);path.moveTo(20,6);path.lineTo(17,9);
                c.drawPath(path,p);c.rotate(180,12,12);c.drawPath(path,p);c.rotate(180,12,12);
                if(kind==ONE)line(c,12,10,12,14);break;
            case DOWN:line(c,5,9,12,16);line(c,12,16,19,9);break;
            case RIGHT:line(c,9,5,16,12);line(c,16,12,9,19);break;
            case GEAR:
                c.drawCircle(12,12,7.6f,p);c.drawCircle(12,12,3,p);p.setStrokeWidth(3);
                for(int i=0;i<8;i++){line(c,12,3,12,2);c.rotate(45,12,12);}break;
            case SORT:
                for(int i=0;i<3;i++){
                    int x=i==1?8:16,y=5+7*i;
                    line(c,2,y,x-3,y);line(c,x+3,y,22,y);c.drawCircle(x,y,2.5f,p);
                }break;
            case IMAGE:
                c.drawRoundRect(2,3,22,21,4,4,p);c.drawCircle(8,9,2,p);
                line(c,4,19,14,10);line(c,14,10,21,17);break;
            case STOP:p.setStyle(Paint.Style.FILL);c.drawRoundRect(5,5,19,19,3,3,p);break;
            case EQUAL:
                p.setStrokeWidth(3);line(c,5,9,5,18);line(c,12,4,12,18);line(c,19,7,19,18);break;
            case CLOSE:line(c,6,6,18,18);line(c,18,6,6,18);break;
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
            case MORE:p.setStyle(Paint.Style.FILL);for(int i=5;i<20;i+=7)c.drawCircle(i,12,1.8f,p);break;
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
