package org.grimmoir.luneralite;
import android.app.*;
import android.app.job.*;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.os.Build;
import android.widget.TextView;
import java.io.*;
import java.net.*;
import java.util.Arrays;
import java.util.concurrent.*;
import org.json.*;

public final class Updates extends JobService {
    static final String RELEASES="https://github.com/Grimmoir-Organization/Lunera-Lite/releases";
    static final String API="https://api.github.com/repos/Grimmoir-Organization/Lunera-Lite/releases";
    static final int BUILD=12;
    static final ExecutorService io=Executors.newSingleThreadExecutor();
    static SharedPreferences settings(Context c){return c.getSharedPreferences("library",0);}
    static void schedule(Context c){
        Context app=c.getApplicationContext();
        io.execute(()->{
            try{
                JobScheduler js=(JobScheduler)app.getSystemService(JOB_SCHEDULER_SERVICE);
                if(!settings(app).getBoolean("autoUpdates",true)){js.cancel(812);return;}
                for(JobInfo j:js.getAllPendingJobs())if(j.getId()==812 && j.getService().getClassName().equals(Updates.class.getName()))return;
                js.schedule(new JobInfo.Builder(812,new ComponentName(app,Updates.class))
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPeriodic(21600000L).build());
            }catch(RuntimeException ignored){}
        });
    }
    volatile JobParameters running;
    public boolean onStartJob(JobParameters job){
        running=job;
        io.execute(()->{
            try{
                if(!settings(this).getBoolean("autoUpdates",true))return;
                Release r=find(this);
                if(r!=null && running==job && !r.tag.equals(settings(this).getString("notified",""))){
                    NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
                    if(Build.VERSION.SDK_INT>=33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0)return;
                    Notification.Builder b=Build.VERSION.SDK_INT>=26?channel(nm):new Notification.Builder(this);
                    Intent open=new Intent(this,Library.class).setAction("lite.UPDATE");
                    nm.notify(812,b.setSmallIcon(R.drawable.moon).setContentTitle("Lunera Lite update")
                        .setContentText(r.label()).setAutoCancel(true).setContentIntent(PendingIntent.getActivity(this,812,open,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT)).build());
                    settings(this).edit().putString("notified",r.tag).apply();
                }
            }catch(Exception ignored){}finally{if(running==job)jobFinished(job,false);}
        });
        return true;
    }
    Notification.Builder channel(NotificationManager nm){
        nm.createNotificationChannel(new NotificationChannel("releases","App updates",NotificationManager.IMPORTANCE_LOW));
        return new Notification.Builder(this,"releases");
    }
    public boolean onStopJob(JobParameters p){running=null;return false;}
    static class Release{
        int code;String url,tag,digest;boolean preview;
        String label(){return (preview?"Pre-release  ":"Stable  ")+tag;}
    }
    static void transfer(String url,OutputStream out,int limit)throws IOException{
        HttpURLConnection h=(HttpURLConnection)new URL(url).openConnection();
        h.setRequestProperty("User-Agent","Lunera-Lite/1.0.0");
        h.setConnectTimeout(12000);h.setReadTimeout(18000);
        try{
            if(h.getResponseCode()!=200 || !"https".equals(h.getURL().getProtocol()))throw new IOException();
            try(InputStream in=h.getInputStream()){
                byte[] buf=new byte[16384];int n;
                while((n=in.read(buf))!=-1){limit-=n;if(limit<0)throw new IOException();out.write(buf,0,n);}
            }
        }finally{h.disconnect();}
    }
    static Release find(Context c)throws Exception{
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        transfer(API,bytes,1048576);
        JSONArray list=new JSONArray(bytes.toString("UTF-8"));
        Release best=null;
        for(int i=0;i<list.length();i++){
            JSONObject row=list.getJSONObject(i);
            boolean preview=row.optBoolean("prerelease");
            if(row.optBoolean("draft")||preview&&!settings(c).getBoolean("preview",false))continue;
            String tag=row.getString("tag_name");
            if(!tag.matches("v[0-9.]+-build[.][0-9]{1,9}"))continue;
            int code=Integer.parseInt(tag.substring(tag.lastIndexOf('.')+1));
            if(code<=BUILD||best!=null&&code<=best.code)continue;
            JSONArray assets=row.getJSONArray("assets");
            for(int k=0;k<assets.length();k++){
                JSONObject a=assets.getJSONObject(k);
                String url=a.optString("browser_download_url");
                if(!url.startsWith(RELEASES+"/download/"+tag+"/Lunera-Lite-")||!url.endsWith(".apk"))continue;
                best=new Release();best.tag=tag;best.url=url;best.code=code;best.preview=preview;best.digest=a.optString("digest");
            }
        }
        return best;
    }
    static void check(Library a,TextView msg){
        msg.setText("Checking GitHub…");
        io.execute(()->{
            try{
                Release r=find(a);
                a.runOnUiThread(()->{
                    if(a.isDestroyed()||!msg.isShown())return;
                    msg.setText(r==null?"You’re on the latest version":r.label());
                    if(r==null)return;
                    android.widget.LinearLayout body=a.box(false);
                    Dialog d=a.sheet("Update available",body);
                    a.note(body,r.label());
                    body.addView(a.button("Update & install",16,()->{d.dismiss();download(a,r,msg);}));
                    body.addView(a.button("Later",16,d::dismiss));d.show();
                });
            }catch(Exception e){a.runOnUiThread(()->msg.setText("Couldn’t reach GitHub. Try again."));}
        });
    }
    static void download(Library a,Release r,TextView msg){
        if(Build.VERSION.SDK_INT>=26&&!a.getPackageManager().canRequestPackageInstalls()){
            msg.setText("Allow installs for Lite, then check again.");
            a.launch(new Intent("android.settings.MANAGE_UNKNOWN_APP_SOURCES",Uri.parse("package:"+a.getPackageName())));return;
        }
        msg.setText("Downloading update…");
        io.execute(()->{
            File tmp=new File(a.getCacheDir(),"upgrade.tmp");
            try{
                java.security.MessageDigest md=java.security.MessageDigest.getInstance("SHA-256");
                try(OutputStream out=new java.security.DigestOutputStream(new FileOutputStream(tmp),md)){transfer(r.url,out,16000000);}
                StringBuilder hash=new StringBuilder("sha256:");
                for(byte b:md.digest())hash.append(String.format(java.util.Locale.US,"%02x",b&255));
                if(!hash.toString().equals(r.digest))throw new IOException();
                PackageManager pm=a.getPackageManager();
                PackageInfo mine=pm.getPackageInfo(a.getPackageName(),PackageManager.GET_SIGNATURES);
                PackageInfo next=pm.getPackageArchiveInfo(tmp.getPath(),PackageManager.GET_SIGNATURES);
                if(next==null||!mine.packageName.equals(next.packageName)||next.versionCode!=r.code||next.versionCode<=mine.versionCode||
                   next.signatures==null||next.signatures.length==0||!Arrays.equals(mine.signatures,next.signatures)||
                   !tmp.renameTo(UpdateFile.apk(a)))throw new IOException();
                a.runOnUiThread(()->{
                    if(a.isDestroyed())return;
                    msg.setText("Verified. Confirm installation in Android.");
                    a.launch(new Intent(Intent.ACTION_VIEW).setDataAndType(UpdateFile.URI,"application/vnd.android.package-archive")
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
                });
            }catch(Exception e){a.runOnUiThread(()->msg.setText("Download or verification failed. Try again."));}
            finally{tmp.delete();}
        });
    }
}
