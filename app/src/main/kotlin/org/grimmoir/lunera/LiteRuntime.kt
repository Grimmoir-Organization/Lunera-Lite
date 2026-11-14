package org.grimmoir.lunera

import android.content.Context
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.platform.WindowRecomposerFactory
import androidx.compose.ui.platform.WindowRecomposerPolicy
import androidx.compose.ui.platform.createLifecycleAwareWindowRecomposer
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.grimmoir.lunera.constants.*
import org.grimmoir.lunera.utils.*
import java.io.File

/** Preserve the original interface while disabling unselected work and decorative motion. */
object LiteRuntime {
    val MinimumSongSecondsKey = androidx.datastore.preferences.core.intPreferencesKey("lite_minimum_song_seconds")
    @OptIn(InternalComposeUiApi::class)
    fun configure(context: Context) {
        WindowRecomposerPolicy.setFactory(WindowRecomposerFactory { root -> root.createLifecycleAwareWindowRecomposer(coroutineContext = object : MotionDurationScale { override val scaleFactor: Float get() = 0f }) })
        runBlocking(Dispatchers.IO) {
            context.dataStore.edit { p ->
                p[LocalOnlyModeKey]=true;p[IsFirstRunKey]=false;p[StopMusicOnTaskClearKey]=true
                p[PersistentQueueKey]=true;p[RememberShuffleAndRepeatKey]=true
                p[HomeBackgroundAnimateKey]=false;p[HomeBackgroundIsVideoKey]=false
                p[CrossfadeEnabledKey]=false;p[CrossfadeGaplessKey]=false
                p[CreativeTransitionsEnabledKey]=false;p[AutoDjMixingEnabledKey]=false
                p[SpatialAudioKey]=false;p[VocalSuppressionKey]=0f;p[SkipSilenceKey]=false;p[AudioNormalizationKey]=false
                p[NavBarMeltTransitionKey]=false;p[LyricsGlowEffectKey]=false;p[AppleMusicLyricsBlurKey]=false;p[LyricsStandardBlurKey]=false
                val old=context.getSharedPreferences("lite",0)
                if(!p.contains(MinimumSongSecondsKey))p[MinimumSongSecondsKey]=old.getInt("minimumSeconds",0)
                if(!p.contains(DarkModeKey)&&old.contains("theme"))p[DarkModeKey]=when(old.getString("theme","system")){"dark"->"ON";"light"->"OFF";else->"AUTO"}
                if(!p.contains(SelectedThemeColorKey)&&old.contains("accent")){p[SelectedThemeColorKey]=old.getInt("accent",0xFFB7234D.toInt());p[DynamicThemeKey]=false}
                if(!p.contains(LocalExcludedFoldersKey)&&old.contains("excluded"))p[LocalExcludedFoldersKey]=old.getString("excluded","").orEmpty().lines().map {if(android.os.Build.VERSION.SDK_INT>=29)it.removePrefix("/storage/emulated/0/")else it}.joinToString("\n")
                if(!p.contains(LuneraFoldersKey)) {
                    val library=File(context.filesDir,"library.json")
                    if(library.isFile)runCatching {
                        val songs=org.json.JSONArray(library.readText())
                        val roots=(0 until songs.length()).mapNotNull { i ->
                            val path=songs.getJSONObject(i).optString("path").substringBeforeLast('/',"")
                            if(path.isBlank())null else {
                                val modern=android.os.Build.VERSION.SDK_INT>=29;val primary=path.startsWith("/storage/emulated/0/")
                                val volume=if(!modern)"external" else if(primary)"external_primary" else path.removePrefix("/storage/").substringBefore('/').lowercase()
                                val relative=if(!modern)path else if(primary)path.removePrefix("/storage/emulated/0/")else path.removePrefix("/storage/").substringAfter('/',"")
                                android.net.Uri.Builder().scheme("lunera-folder").authority(volume).path(relative).build().toString()
                            }
                        }.distinct()
                        if(roots.isNotEmpty())p[LuneraFoldersKey]=org.json.JSONArray(roots).toString()
                    }
                }
                val bg=File(context.filesDir,"background.jpg")
                if(p[HomeBackgroundPathKey].isNullOrBlank()&&bg.isFile){p[HomeBackgroundEnabledKey]=true;p[HomeBackgroundPathKey]=bg.absolutePath}
            }
        }
    }
}
