package org.grimmoir.luneralite;

import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.util.AtomicFile;
import android.view.*;
import java.io.*;

final class Backdrop extends View {
    static final class Crop {
        Bitmap source, soft;
        float zoom=1, x=.5f,y=.5f;
        int turns,dim=40,blur;
        Crop(Bitmap bitmap,SharedPreferences p){
            source=bitmap;
            if(p!=null){
                zoom=p.getFloat("zoom",1);x=p.getFloat("x",.5f);y=p.getFloat("y",.5f);
                turns=p.getInt("turns",0);dim=p.getInt("dim",40);blur=p.getInt("blur",0);
            }
            soften(blur);
        }
        void soften(int value){
            blur=value;
            if(source==null||blur==0){soft=null;return;}
            int size=Math.max(8,2200/(value+6));
            float scale=Math.min(1,size/(float)Math.max(source.getWidth(),source.getHeight()));
            soft=Bitmap.createScaledBitmap(source,Math.max(1,Math.round(source.getWidth()*scale)),
                    Math.max(1,Math.round(source.getHeight()*scale)),true);
        }
        void save(SharedPreferences p){
            p.edit().putFloat("zoom",zoom).putFloat("x",x).putFloat("y",y).putInt("turns",turns)
                .putInt("dim",dim).putInt("blur",blur).apply();
        }
    }
    Crop crop;
    boolean editable;
    final Paint paint=new Paint(Paint.FILTER_BITMAP_FLAG);
    float startX,startY,extraX,extraY;
    final boolean light;
    Backdrop(Context c,Crop frame,boolean day){super(c);crop=frame;light=day;}
    static AtomicFile file(Context c){return new AtomicFile(new File(c.getFilesDir(),"wallpaper.jpg"));}
    static Bitmap decode(Context c,Uri uri)throws IOException{
        BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;
        try(InputStream in=c.getContentResolver().openInputStream(uri)){BitmapFactory.decodeStream(in,null,o);}
        if(o.outWidth<1||o.outHeight<1)throw new IOException();
        o.inSampleSize=1;
        while(Math.max(o.outWidth,o.outHeight)/o.inSampleSize>1920 ||
                ((long)o.outWidth*o.outHeight/o.inSampleSize/o.inSampleSize)>1800000)o.inSampleSize*=2;
        o.inJustDecodeBounds=false;o.inPreferredConfig=Bitmap.Config.RGB_565;
        try(InputStream in=c.getContentResolver().openInputStream(uri)){
            Bitmap bmp=BitmapFactory.decodeStream(in,null,o);
            if(bmp==null)throw new IOException();
            return bmp;
        }
    }
    static void store(Context c,Bitmap bmp)throws IOException{
        AtomicFile f=file(c);FileOutputStream out=f.startWrite();
        try{
            if(!bmp.compress(Bitmap.CompressFormat.JPEG,93,out))throw new IOException();
            f.finishWrite(out);
        }catch(IOException|RuntimeException e){f.failWrite(out);throw e;}
    }
    @Override protected void onDraw(Canvas c){
        int w=getWidth(),h=getHeight();
        Bitmap b=crop.soft==null?crop.source:crop.soft;
        if(b==null){
            paint.setShader(new LinearGradient(0,0,w*.6f,h,light?
                new int[]{0xfffcfbff,0xfff0edf7,0xfffff2ee}:new int[]{0xff201b2b,0xff100f16,0xff17111d},null,Shader.TileMode.CLAMP));
            c.drawRect(0,0,w,h,paint);paint.setShader(null);return;
        }
        int bw=b.getWidth(),bh=b.getHeight();boolean swap=crop.turns%2!=0;
        int dw=swap?bh:bw,dh=swap?bw:bh;
        float scale=Math.max((float)w/dw,(float)h/dh)*crop.zoom;
        extraX=Math.max(0,dw*scale-w);extraY=Math.max(0,dh*scale-h);
        int save=c.save();c.translate(dw*scale/2-extraX*crop.x,dh*scale/2-extraY*crop.y);
        c.rotate(crop.turns*90);c.scale(scale,scale);c.drawBitmap(b,-bw/2f,-bh/2f,paint);c.restoreToCount(save);
        c.drawColor((Math.round(crop.dim*2.55f)<<24)|(light?0xffffff:0));
    }
    public boolean onTouchEvent(MotionEvent e){
        if(!editable)return false;
        if(e.getAction()==MotionEvent.ACTION_MOVE){
            if(extraX>1)crop.x=bound(crop.x-(e.getX()-startX)/extraX);
            if(extraY>1)crop.y=bound(crop.y-(e.getY()-startY)/extraY);
            invalidate();
        }
        startX=e.getX();startY=e.getY();return true;
    }
    float bound(float v){return Math.max(0,Math.min(1,v));}
}
