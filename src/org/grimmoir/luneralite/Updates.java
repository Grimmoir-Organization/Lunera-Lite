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
    static final int BUILD=15;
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
        try{transfer(API,bytes,1048576);}
        catch(IOException first){bytes.reset();transfer(API,bytes,1048576);}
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
        settings(a).edit().remove("installFailure"+BUILD).apply();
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
    static void fetchApk(Release r,File file,java.security.MessageDigest md)throws Exception{
        // Older trust stores can reach the API but reject the release CDN.
        // Use the identical signed bytes over verified HTTPS in that case.
        if(Build.VERSION.SDK_INT>=26){
            try(OutputStream out=new java.security.DigestOutputStream(new FileOutputStream(file),md)){
                transfer(r.url,out,16000000);return;
            }catch(IOException unavailable){md.reset();}
        }
        try{
            ByteArrayOutputStream bytes=new ByteArrayOutputStream();
            transfer(API.substring(0,API.lastIndexOf('/'))+"/contents/"+r.code+".apk?ref=lite-updates",bytes,1550000);
            JSONObject asset=new JSONObject(bytes.toString("UTF-8"));
            if(!"base64".equals(asset.getString("encoding")))throw new IOException();
            byte[] apk=android.util.Base64.decode(asset.getString("content"),android.util.Base64.DEFAULT);
            try(FileOutputStream out=new FileOutputStream(file)){out.write(apk);}
            md.update(apk);
        }catch(Exception ex){
            if(Build.VERSION.SDK_INT>=26)throw ex;
            md.reset();
            try(OutputStream out=new java.security.DigestOutputStream(new FileOutputStream(file),md)){
                transfer(r.url,out,16000000);
            }
        }
    }
    static void download(Library a,Release r,TextView msg){
        if(Build.VERSION.SDK_INT<26 && android.provider.Settings.Secure.getInt(a.getContentResolver(),"install_non_market_apps",1)==0){
            msg.setText("Android blocked installs from outside the store. Review Security settings, then retry.");
            return;
        }
        if(Build.VERSION.SDK_INT>=26&&!a.getPackageManager().canRequestPackageInstalls()){
            msg.setText("Allow installs for Lite, then check again.");
            a.launch(new Intent("android.settings.MANAGE_UNKNOWN_APP_SOURCES",Uri.parse("package:"+a.getPackageName())));return;
        }
        msg.setText("Downloading update…");
        io.execute(()->{
            String problem="Download failed. Check your connection or use GitHub releases.";
            File tmp=new File(a.getCacheDir(),"upgrade.apk");
            try{
                java.security.MessageDigest md=java.security.MessageDigest.getInstance("SHA-256");
                fetchApk(r,tmp,md);
                problem="The download doesn’t match the published checksum. Retry later.";
                StringBuilder hash=new StringBuilder("sha256:");
                for(byte b:md.digest())hash.append(String.format(java.util.Locale.US,"%02x",b&255));
                if(!hash.toString().equals(r.digest))throw new IOException();
                problem="Package, version or signature mismatch. Your app is unchanged.";
                PackageManager pm=a.getPackageManager();
                PackageInfo mine=pm.getPackageInfo(a.getPackageName(),PackageManager.GET_SIGNATURES);
                PackageInfo next=pm.getPackageArchiveInfo(tmp.getPath(),PackageManager.GET_SIGNATURES);
                if(next==null||!mine.packageName.equals(next.packageName)||next.versionCode!=r.code||next.versionCode<=mine.versionCode||
                   next.signatures==null||next.signatures.length==0||!Arrays.equals(mine.signatures,next.signatures))throw new IOException();
                problem="Unable to stage the update. Check free storage and installation permissions.";
                if(!tmp.renameTo(UpdateFile.apk(a)))throw new IOException();
                if(Build.VERSION.SDK_INT<26){
                    installLegacy(a,UpdateFile.apk(a));
                    a.runOnUiThread(()->msg.setText("Verified. Confirm installation in Android."));
                    return;
                }
                a.runOnUiThread(()->{
                    if(a.isDestroyed())return;
                    msg.setText("Verified. Confirm installation in Android.");
                    a.launch(new Intent(Intent.ACTION_VIEW).setDataAndType(UpdateFile.URI,"application/vnd.android.package-archive")
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
                });
            }catch(Exception e){String reason=problem;a.runOnUiThread(()->msg.setText(reason));}
            finally{tmp.delete();}
        });
    }

    // On Marshmallow the stock installer may reject content URIs. Stream the
    // verified APK into a user-confirmed session in the system installer.
    static void installLegacy(Context c,File apk)throws IOException{
        PackageInstaller installer=c.getPackageManager().getPackageInstaller();
        PackageInstaller.SessionParams params=new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        params.setAppPackageName(c.getPackageName());
        int id=installer.createSession(params);
        boolean sent=false;
        try(PackageInstaller.Session session=installer.openSession(id)){
            try(InputStream in=new FileInputStream(apk);OutputStream out=session.openWrite("base.apk",0,apk.length())){
                byte[] bytes=new byte[16384];int n;
                while((n=in.read(bytes))!=-1)out.write(bytes,0,n);
                session.fsync(out);
            }
            PendingIntent result=PendingIntent.getBroadcast(c,id,new Intent(c,InstallResult.class),PendingIntent.FLAG_UPDATE_CURRENT);
            session.commit(result.getIntentSender());sent=true;
        }finally{if(!sent)installer.abandonSession(id);}
    }
    public static final class InstallResult extends BroadcastReceiver {
        public void onReceive(Context c,Intent i){
            int status=i.getIntExtra(PackageInstaller.EXTRA_STATUS,PackageInstaller.STATUS_FAILURE);
            if(status==PackageInstaller.STATUS_SUCCESS)return;
            if(status==PackageInstaller.STATUS_PENDING_USER_ACTION){
                Intent prompt=i.getParcelableExtra(Intent.EXTRA_INTENT);
                if(prompt!=null)try{c.startActivity(prompt.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));return;}
                catch(RuntimeException ignored){}
            }
            String problem;
            switch(status){
                case PackageInstaller.STATUS_FAILURE_STORAGE:problem="Free up storage and try again.";break;
                case PackageInstaller.STATUS_FAILURE_BLOCKED:problem="Installation blocked. Review Android security settings.";break;
                case PackageInstaller.STATUS_FAILURE_ABORTED:problem="Installation cancelled.";break;
                case PackageInstaller.STATUS_FAILURE_CONFLICT:problem="Installed app conflicts with this update.";break;
                case PackageInstaller.STATUS_FAILURE_INCOMPATIBLE:problem="This update is incompatible with your device.";break;
                default:problem="Android installer failed (code "+status+"). Try the signed APK from GitHub.";
            }
            settings(c).edit().putString("installFailure"+BUILD,problem).apply();
            android.widget.Toast.makeText(c,problem,android.widget.Toast.LENGTH_LONG).show();
        }
    }
}
