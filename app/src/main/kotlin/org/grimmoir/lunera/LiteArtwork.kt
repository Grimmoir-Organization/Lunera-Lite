package org.grimmoir.lunera
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
object LiteArtwork {
    fun file(c:Context,id:String):File { val value=id.replace("/external_primary/","/external/");return File(c.filesDir,"art-"+Integer.toHexString(value.hashCode())+"-"+value.replace(Regex("[^0-9]"),"")+".jpg") }
    fun decode(file:File):Bitmap? {val o=BitmapFactory.Options().apply{inJustDecodeBounds=true};BitmapFactory.decodeFile(file.path,o);o.inSampleSize=1;while(o.outWidth/o.inSampleSize>1024||o.outHeight/o.inSampleSize>1024)o.inSampleSize*=2;o.inJustDecodeBounds=false;o.inPreferredConfig=Bitmap.Config.ARGB_8888;return BitmapFactory.decodeFile(file.path,o)}
    fun import(c:Context,id:String,uri:Uri){val tmp=File(c.cacheDir,"lite-art-import");try {c.contentResolver.openInputStream(uri).use{input->requireNotNull(input);tmp.outputStream().use{out->val b=ByteArray(32768);var total=0;while(true){val n=input.read(b);if(n<0)break;total+=n;require(total<=20*1024*1024){"Image exceeds 20 MB"};out.write(b,0,n)}}};val bitmap=requireNotNull(decode(tmp)){"Unsupported image"};try{file(c,id).outputStream().use{bitmap.compress(Bitmap.CompressFormat.JPEG,90,it)}}finally{bitmap.recycle()};File(c.cacheDir,"track-art").listFiles()?.forEach{it.delete()}}finally{tmp.delete()}}
    fun remove(c:Context,id:String){file(c,id).delete();File(c.cacheDir,"track-art").listFiles()?.forEach{it.delete()}}
}
