package org.grimmoir.luneralite;

import android.content.*;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import android.util.JsonReader;
import java.io.*;
import java.util.*;

// Read only the old app's private data. Never open Room or edit the source files.
final class Upgrade {
    static String path(String s) {
        while(s.startsWith("/")) s=s.substring(1);
        while(s.endsWith("/")) s=s.substring(0,s.length()-1);
        return s;
    }
    static void read(Context c, SharedPreferences prefs, List<Songs.Track> tracks) {
        if(tracks.isEmpty() || prefs.getBoolean("native12",false))return;
        SharedPreferences.Editor out=prefs.edit();
        File index=new File(c.getFilesDir(),"lunera-folders.json");
        if(!prefs.contains("chosen") && index.isFile()) {
            HashSet<String> folders=new HashSet<>(),chosen=new HashSet<>();
            try(JsonReader r=new JsonReader(new InputStreamReader(new FileInputStream(index),"UTF-8"))){
                r.beginObject();
                while(r.hasNext()){
                    if(!r.nextName().equals("folders")){r.skipValue();continue;}
                    r.beginArray();
                    while(r.hasNext()){
                        r.beginObject();
                        while(r.hasNext()){
                            if(r.nextName().equals("path")){
                                String raw=r.nextString();
                                folders.add(path(raw.substring(raw.indexOf(':')+1)));
                            } else r.skipValue();
                        }
                        r.endObject();
                    }
                    r.endArray();
                }
                r.endObject();
                for(Songs.Track t:tracks)if(folders.contains(path(t.folder)))chosen.add(t.folder);
                if(!chosen.isEmpty())out.putStringSet("chosen",chosen);
            }catch(Exception ignored){}
        }
        File db=c.getDatabasePath("song.db");
        if(db.isFile()){
            try(SQLiteDatabase old=SQLiteDatabase.openDatabase(db.getPath(),null,SQLiteDatabase.OPEN_READONLY)){
                Set<String> fav=new HashSet<>(prefs.getStringSet("fav",Collections.emptySet()));
                try(Cursor r=old.rawQuery("SELECT id FROM song WHERE isLocal=1 AND liked=1",null)){
                    while(r.moveToNext()){String id=id(r.getString(0));if(id!=null)fav.add(id);}
                }
                out.putStringSet("fav",fav);
                Map<String,StringBuilder> lists=new LinkedHashMap<>();
                try(Cursor r=old.rawQuery("SELECT p.name,m.songId FROM playlist p LEFT JOIN playlist_song_map m ON m.playlistId=p.id WHERE p.isLocal=1 ORDER BY p.id,m.position",null)){
                    while(r.moveToNext()){
                        String name=r.getString(0);
                        if(name==null||name.isEmpty())continue;
                        if(!lists.containsKey(name))lists.put(name,new StringBuilder());
                        append(lists.get(name),id(r.getString(1)));
                    }
                }
                for(Map.Entry<String,StringBuilder> e:lists.entrySet())out.putString("list:"+e.getKey(),e.getValue().toString());
                StringBuilder history=new StringBuilder();
                try(Cursor r=old.rawQuery("SELECT songId FROM event GROUP BY songId ORDER BY MAX(timestamp) DESC LIMIT 200",null)){
                    while(r.moveToNext())append(history,id(r.getString(0)));
                }
                if(history.length()>0)out.putString("history",history.toString());
            }catch(RuntimeException ignored){}
        }
        out.putBoolean("native12",true).apply();
    }
    static String id(String raw){
        if(raw==null||!raw.startsWith("content://media/"))return null;
        try{return Long.toString(ContentUris.parseId(Uri.parse(raw)));}catch(RuntimeException e){return null;}
    }
    static void append(StringBuilder b,String id){if(id!=null){if(b.length()>0)b.append(',');b.append(id);}}
}
