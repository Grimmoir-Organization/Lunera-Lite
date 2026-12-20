import java.net.*;
import java.io.*;
import java.security.*;
import android.content.pm.*;
public class Probe{
 public static void main(String[] args) throws Exception{
   try{
     HttpURLConnection h=(HttpURLConnection)new URL(args[0]).openConnection();
     h.setRequestProperty("User-Agent","Lunera-Lite/1.0.0");
     h.setConnectTimeout(12000);h.setReadTimeout(18000);
     System.out.println("HTTP "+h.getResponseCode()+" "+h.getURL().getHost());
     MessageDigest md=MessageDigest.getInstance("SHA-256");
     try(InputStream in=h.getInputStream()){
       byte[] b=new byte[16384];int n;while((n=in.read(b))!=-1)md.update(b,0,n);
     }
     StringBuilder hash=new StringBuilder();for(byte b:md.digest())hash.append(String.format("%02x",b&255));
     System.out.println("Downloaded "+hash);
   }catch(Exception e){e.printStackTrace();}
   android.os.Looper.prepareMainLooper();
   Class<?> at=Class.forName("android.app.ActivityThread");
   Object thread=at.getMethod("systemMain").invoke(null);
   android.content.Context c=(android.content.Context)at.getMethod("getSystemContext").invoke(thread);
   for(String path:new String[]{"/data/local/tmp/candidate.tmp","/data/local/tmp/candidate.apk"}){
     PackageInfo info=c.getPackageManager().getPackageArchiveInfo(path,64);
     System.out.println("APK parse "+path+" "+(info==null?"null":info.versionCode));
   }
 }
}
