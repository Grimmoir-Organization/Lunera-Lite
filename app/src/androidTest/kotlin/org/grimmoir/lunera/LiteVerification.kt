package org.grimmoir.lunera
import android.app.Activity
import android.app.Instrumentation
import android.content.*
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.*
import android.provider.MediaStore
import androidx.datastore.preferences.core.edit
import androidx.media3.common.Player
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.grimmoir.lunera.extensions.toMediaItem
import org.grimmoir.lunera.models.MediaMetadata
import org.grimmoir.lunera.playback.MusicService
import org.grimmoir.lunera.playback.queues.ListQueue
import org.grimmoir.lunera.utils.*
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class LiteVerification:Instrumentation() {
    private lateinit var service:MusicService
    private lateinit var activity:Activity
    private val report=StringBuilder()
    private fun mark(s:String){report.appendLine("PASS: $s");sendStatus(0,Bundle().apply{putString("stream","PASS: $s\n")})}
    private fun main(block:()->Unit)=runOnMainSync(block)
    private fun state(block:()->Boolean):Boolean{var v=false;main{v=block()};return v}
    private fun until(seconds:Int=45,test:()->Boolean){val end=SystemClock.elapsedRealtime()+seconds*1000;while(!test()){check(SystemClock.elapsedRealtime()<end){"State timeout"};Thread.sleep(150)}}
    override fun onCreate(arguments:Bundle?){super.onCreate(arguments);start()}
    private fun fixture(name:String,seconds:Int):Uri {
        val c=targetContext;val file=File(c.cacheDir,name);val bytes=seconds*16000
        val h=ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).put("RIFF".toByteArray()).putInt(36+bytes).put("WAVEfmt ".toByteArray()).putInt(16).putShort(1).putShort(1).putInt(8000).putInt(16000).putShort(2).putShort(16).put("data".toByteArray()).putInt(bytes)
        file.outputStream().buffered().use{out->out.write(h.array());repeat(seconds){out.write(ByteArray(16000))}}
        if(Build.VERSION.SDK_INT>=29){
            val v=ContentValues().apply{put(MediaStore.Audio.Media.DISPLAY_NAME,name);put(MediaStore.Audio.Media.MIME_TYPE,"audio/wav");put(MediaStore.Audio.Media.RELATIVE_PATH,"Music/LiteVerification/");put(MediaStore.Audio.Media.IS_PENDING,1)}
            val uri=c.contentResolver.insert(MediaStore.Audio.Media.getContentUri("external_primary"),v)!!
            c.contentResolver.openOutputStream(uri)!!.use{out->file.inputStream().use{it.copyTo(out)}}
            c.contentResolver.update(uri,ContentValues().apply{put(MediaStore.Audio.Media.IS_PENDING,0)},null,null);return uri
        }
        val dst=File(android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_MUSIC),"LiteVerification/$name");dst.parentFile!!.mkdirs();file.copyTo(dst,true)
        val latch=CountDownLatch(1);var uri:Uri?=null;MediaScannerConnection.scanFile(c,arrayOf(dst.path),arrayOf("audio/wav")){_,u->uri=u;latch.countDown()};check(latch.await(45,TimeUnit.SECONDS));return uri!!
    }
    override fun onStart(){
        var connection:ServiceConnection?=null
        try {
            val c=targetContext;val first=fixture("Lunera long.wav",90);val second=fixture("Lunera short.wav",3)
            runBlocking{LuneraFolders.replace(c,listOf(Uri.parse(if(Build.VERSION.SDK_INT>=29)"lunera-folder://external_primary/Music/LiteVerification"else"lunera-folder://external/storage/emulated/0/Music/LiteVerification")))}
            activity=startActivitySync(Intent(c,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            fun connect():ServiceConnection {
                val latch=CountDownLatch(1)
                val binding=object:ServiceConnection {override fun onServiceConnected(n:ComponentName,b:IBinder){service=(b as MusicService.MusicBinder).service;latch.countDown()};override fun onServiceDisconnected(n:ComponentName){}}
                c.bindService(Intent(c,MusicService::class.java),binding,Context.BIND_AUTO_CREATE);check(latch.await(45,TimeUnit.SECONDS));until{state{service.isPlayerReady.value}};return binding
            }
            connection=connect()
            runBlocking{c.dataStore.edit{it[LiteRuntime.MinimumSongSecondsKey]=0};LocalAudioScanner.scanAndInsert(c,service.database)}
            check(runBlocking{service.database.localSongsByNameAsc().first()}.any{it.id==first.toString()});mark("MediaStore local library on API ${Build.VERSION.SDK_INT}")
            runBlocking{c.dataStore.edit{it[LiteRuntime.MinimumSongSecondsKey]=10};LocalAudioScanner.scanAndInsert(c,service.database)}
            check(runBlocking{service.database.localSongsByNameAsc().first()}.none{it.id==second.toString()});mark("Short-audio filter")
            runBlocking{c.dataStore.edit{it[LiteRuntime.MinimumSongSecondsKey]=0;it[org.grimmoir.lunera.constants.LocalExcludedFoldersKey]=if(Build.VERSION.SDK_INT>=29)"Music/LiteVerification"else"/storage/emulated/0/Music/LiteVerification"};LocalAudioScanner.scanAndInsert(c,service.database)}
            check(runBlocking{service.database.localSongsByNameAsc().first()}.none{it.id==first.toString()});mark("Folder exclusion")
            runBlocking{c.dataStore.edit{it[org.grimmoir.lunera.constants.LocalExcludedFoldersKey]=""};LocalAudioScanner.scanAndInsert(c,service.database)}
            val oldUri=first.toString().replace("/external_primary/","/external/")
            val item=org.json.JSONObject().put("uri",oldUri).put("title","Lunera long").put("artist","Lunera tests").put("duration",90000).put("path","/storage/emulated/0/Music/LiteVerification/Lunera long.wav")
            File(c.filesDir,"library.json").writeText(org.json.JSONArray().put(item).toString());File(c.filesDir,"queue.json").writeText(org.json.JSONArray().put(item).toString());File(c.filesDir,"playlists.json").writeText(org.json.JSONObject().put("Migration",org.json.JSONArray().put(oldUri)).toString())
            val key=Integer.toHexString(oldUri.hashCode())+"-"+oldUri.replace(Regex("[^0-9]"),"");File(c.filesDir,"lyrics-$key.lrc").writeText("[00:00.00]Local lyrics\n[00:02.00]Second line")
            c.getSharedPreferences("lite",0).edit().putBoolean("original_ui_library_migrated",false).putStringSet("favourites",setOf(oldUri)).putInt("position",12000).commit()
            runBlocking{LiteLegacyMigration.migrateLibrary(c,service.database)}
            check(runBlocking{service.database.song(first.toString()).first()}!!.song.liked);check(runBlocking{service.database.lyrics(first.toString()).first()}!!.lyrics.contains("Local lyrics"));check(runBlocking{service.database.playlist("LP_LITE_"+Integer.toHexString("Migration".hashCode())).first()}!=null);check(LiteLegacyMigration.queueSnapshot(c)!!.queue!!.position==12000L);mark("1.0.0 favourites, playlists, local lyrics and saved-position migration")
            val art=File(c.cacheDir,"art.png");android.graphics.Bitmap.createBitmap(12,12,android.graphics.Bitmap.Config.ARGB_8888).let{b->art.outputStream().use{b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};b.recycle()};LiteArtwork.import(c,first.toString(),Uri.fromFile(art));check(LiteArtwork.decode(LiteArtwork.file(c,first.toString()))!=null);LiteArtwork.remove(c,first.toString());mark("Local artwork import and reset")
            val items=listOf(MediaMetadata(first.toString(),"Lunera long",listOf(MediaMetadata.Artist(null,"Lunera tests")),90).toMediaItem(),MediaMetadata(second.toString(),"Lunera short",listOf(MediaMetadata.Artist(null,"Lunera tests")),3).toMediaItem())
            main{service.playQueue(ListQueue(items=items))};until{state{service.player.isPlaying&&service.player.currentPosition>500}};mark("Local audio playback")
            val controller=androidx.media3.session.MediaController.Builder(c,androidx.media3.session.SessionToken(c,ComponentName(c,MusicService::class.java))).buildAsync().get(45,TimeUnit.SECONDS)
            main{controller.pause()};until{state{!service.player.playWhenReady}};main{controller.play()};until{state{service.player.isPlaying}};main{controller.release()};mark("MediaSession controls")
            main{service.player.pause();service.player.seekTo(10000)};check(state{!service.player.playWhenReady&&service.player.currentPosition>=9900});mark("Pause and seek")
            main{service.player.addMediaItem(items[0]);service.player.moveMediaItem(2,1);service.player.removeMediaItem(1);service.player.shuffleModeEnabled=true;service.player.repeatMode=Player.REPEAT_MODE_ALL};check(state{service.player.mediaItemCount==2&&service.player.shuffleModeEnabled});mark("Queue editing, shuffle and repeat")
            main{service.player.shuffleModeEnabled=false;service.player.repeatMode=Player.REPEAT_MODE_OFF;service.player.seekTo(0,0);service.player.play();service.sleepTimer.start(1);activity.moveTaskToBack(true)}
            Thread.sleep(2000);check(state{service.player.isPlaying});mark("Background playback")
            until(85){state{!service.player.playWhenReady&&!service.sleepTimer.isActive}};mark("Real one-minute background sleep timer")
            main{service.player.seekTo(0,0);service.player.play();service.sleepTimer.start(1,true)}
            until(85){state{service.sleepTimer.pauseWhenSongEnd}};check(state{service.player.playWhenReady});main{service.player.seekTo(0,87000)}
            until(25){state{!service.player.playWhenReady&&!service.sleepTimer.isActive}};mark("Real countdown then finish current song")
            main{service.sleepTimer.start(1);service.sleepTimer.clear()};check(state{!service.sleepTimer.isActive});mark("Timer cancellation")
            main{service.player.seekTo(0,15000);service.player.play()};until{state{service.player.isPlaying&&service.player.currentPosition>=15100}};main{activity.finishAndRemoveTask()}
            until(20){state{!service.player.playWhenReady}};until(20){(c.getSystemService(Context.NOTIFICATION_SERVICE)as android.app.NotificationManager).activeNotifications.none{it.notification.flags and android.app.Notification.FLAG_FOREGROUND_SERVICE!=0}};mark("Recents stops playback and removes notification")
            c.unbindService(connection);connection=null;c.startActivity(Intent(c,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));connection=connect()
            Thread.sleep(2000);check(state{!service.player.playWhenReady});main{service.resumeLuneraPlayback()};until{state{service.player.isPlaying}};check(state{service.player.currentMediaItem!!.mediaId==first.toString()&&service.player.currentPosition>=14000});main{service.player.pause()};mark("Reopen without auto-play; resume saved song and position")
            c.unbindService(connection);connection=null;finish(Activity.RESULT_OK,Bundle().apply{putString("stream",report.toString())})
        }catch(t:Throwable){finish(Activity.RESULT_CANCELED,Bundle().apply{putString("stream",report.toString()+"FAILED: "+android.util.Log.getStackTraceString(t))})}
        finally{if(connection!=null)runCatching{targetContext.unbindService(connection)}}
    }
}
