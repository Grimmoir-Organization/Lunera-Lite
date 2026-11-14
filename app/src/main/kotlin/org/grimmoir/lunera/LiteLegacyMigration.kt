package org.grimmoir.lunera
import android.content.Context
import android.net.Uri
import kotlinx.coroutines.flow.first
import org.grimmoir.lunera.db.MusicDatabase
import org.grimmoir.lunera.db.entities.*
import org.grimmoir.lunera.models.*
import org.json.JSONObject
import org.json.JSONArray
import java.io.File
import java.time.LocalDateTime

object LiteLegacyMigration {
    fun queueSnapshot(context: Context): PersistedPlaybackSnapshot? = runCatching {
        val f=File(context.filesDir,"queue.json");if(!f.isFile)return null
        val old=JSONArray(f.readText());if(old.length()==0)return null
        val prefs=context.getSharedPreferences("lite",0)
        val items=(0 until old.length()).map { i ->
            val item=old.getJSONObject(i);val previous=item.getString("uri");val path=item.optString("path")
            val id=if(android.os.Build.VERSION.SDK_INT>=29&&previous.startsWith("content://media/external/")) {
                val volume=if(path.startsWith("/storage/")&&!path.startsWith("/storage/emulated/"))path.removePrefix("/storage/").substringBefore('/').lowercase()else"external_primary"
                previous.replace("/external/","/$volume/")
            }else previous
            MediaMetadata(id,item.optString("title","Unknown"),listOf(MediaMetadata.Artist(null,item.optString("artist","Unknown artist"))),(item.optLong("duration")/1000).toInt(),"content://${BuildConfig.APPLICATION_ID}.artwork/track/"+Uri.encode(id)+"?revision=lite-upgrade")
        }
        val index=prefs.getInt("queueIndex",0).coerceIn(items.indices);val position=prefs.getInt("position",0).coerceAtLeast(0).toLong()
        context.getSharedPreferences("lunera",0).edit().putString("last_track",items[index].id).apply()
        PersistedPlaybackSnapshot(PersistQueue("Your queue",items,index,position),null,PersistPlayerState(false,prefs.getInt("repeat",0),prefs.getBoolean("shuffle",false),1f,position,index,androidx.media3.common.Player.STATE_READY))
    }.getOrNull()
    suspend fun migrateLibrary(context:Context,database:MusicDatabase) {
        val prefs=context.getSharedPreferences("lite",0)
        if(prefs.getBoolean("original_ui_library_migrated",false)||!File(context.filesDir,"library.json").isFile)return
        val rows=database.localSongsByNameAsc().first();if(rows.isEmpty())return
        val legacy = runCatching { JSONArray(File(context.filesDir,"library.json").readText()) }.getOrDefault(JSONArray())
        val paths = (0 until legacy.length()).associate { index -> val row=legacy.getJSONObject(index);row.optString("uri") to row.optString("path") }
        fun canonical(id:String):String {
            if (android.os.Build.VERSION.SDK_INT < 29 || !id.startsWith("content://media/external/")) return id
            val path=paths[id].orEmpty()
            val volume=if(path.startsWith("/storage/")&&!path.startsWith("/storage/emulated/")) path.removePrefix("/storage/").substringBefore('/').lowercase() else "external_primary"
            return id.replace("/external/","/$volume/")
        }
        fun resolve(id:String):String? = rows.firstOrNull { it.id == canonical(id) || it.id == id }?.id
        val originalIds = paths.keys.mapNotNull { id -> resolve(id)?.let { it to id } }.toMap()
        val liked=prefs.getStringSet("favourites",emptySet()).orEmpty().mapNotNull(::resolve).toSet()
        val f=File(context.filesDir,"playlists.json");val lists=if(f.isFile)runCatching{JSONObject(f.readText())}.getOrDefault(JSONObject())else JSONObject()
        database.withTransaction {
            for(row in rows) {
                if(row.id in liked&&!row.song.liked)update(row.song.copy(liked=true,likedDate=LocalDateTime.now()))
                val id=originalIds[row.id] ?: row.id.replace("/external_primary/","/external/");val key=Integer.toHexString(id.hashCode())+"-"+id.replace(Regex("[^0-9]"),"")
                val lyric=File(context.filesDir,"lyrics-$key.lrc");if(lyric.isFile)upsert(LyricsEntity(row.id,lyric.readText(),"Manual import"))
                val oldArt=File(context.filesDir,"art-$key.jpg");val newArt=LiteArtwork.file(context,row.id)
                if(oldArt.isFile && oldArt.absolutePath!=newArt.absolutePath && !newArt.exists())oldArt.copyTo(newArt)

            }
            for(name in lists.keys()) {
                val ids=lists.optJSONArray(name)?:continue
                val playlist=PlaylistEntity(id="LP_LITE_"+Integer.toHexString(name.hashCode()),name=name,isLocal=true,bookmarkedAt=LocalDateTime.now());insert(playlist)
                (0 until ids.length()).mapNotNull{resolve(ids.optString(it))}.distinct().forEachIndexed { index,id -> insert(PlaylistSongMap(playlistId=playlist.id,songId=id,position=index)) }
            }
        }
        prefs.edit().putBoolean("original_ui_library_migrated",true).apply()
    }
}
