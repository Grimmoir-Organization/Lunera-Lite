package org.grimmoir.luneralite;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.concurrent.*;
import static org.grimmoir.luneralite.Songs.Track;

public final class Library extends Activity {
    static final int INK=0xff101017, PANEL=0xff282433, PINK=0xffff7192, MUTED=0xffb4b4c5;
    static final String[] TABS={"Songs","Folders","Favourites","History","Playlists"};
    final ExecutorService worker=Executors.newSingleThreadExecutor();
    final List<Track> visible=new ArrayList<>();
    List<Track> songs=Collections.emptyList();
    final Map<String,Track> lookup=new HashMap<>();
    final Rows rows=new Rows();
    SharedPreferences prefs;
    Playback audio;
    final List<String> groups=new ArrayList<>();
    LinearLayout player;
    TextView back;
    boolean groupsOpen(){return (tab==1&&folder==null)||(tab==4&&playlist==null);}
    TextView title, mini, toggle, status, fullTitle, fullButton, elapsed;
    TextView[] tabs=new TextView[5];
    ListView list;
    SeekBar bar;
    Dialog full;
    ImageView cover;
    long artworkId=-1;
    int artGeneration;
    boolean needsRefresh;
    void loadCover(Track t) {
        if(!resumed || artworkId==t.id)return;
        artworkId=t.id;
        int generation=++artGeneration;
        cover.setImageResource(R.drawable.moon);
        worker.execute(()->{
            android.graphics.Bitmap bitmap=Artwork.load(getContentResolver(),t);
            if(bitmap!=null)runOnUiThread(()->{
                if(generation==artGeneration && full!=null && full.isShowing() && !isDestroyed())
                    cover.setImageBitmap(bitmap);
            });
        });
    }
    void includeFolders(){
        TreeSet<String> all=new TreeSet<>();
        for(Track t:songs)all.add(t.folder);
        String[] paths=all.toArray(new String[0]);
        Set<String> excluded=new HashSet<>(prefs.getStringSet("excluded",Collections.emptySet()));
        boolean[] selected=new boolean[paths.length];
        for(int i=0;i<paths.length;i++)selected[i]=!excluded.contains(paths[i]);
        new AlertDialog.Builder(this).setTitle("Folders in All Songs")
            .setMultiChoiceItems(paths,selected,(d,i,on)->{
                if(on)excluded.remove(paths[i]);else excluded.add(paths[i]);
            }).setPositiveButton("Apply",(d,i)->{
                prefs.edit().putStringSet("excluded",excluded).apply();showTab(0);
            }).setNegativeButton("Cancel",null).show();
    }
    boolean bound, scanning, resumed;
    String folder, playlist;
    int tab;
    Runnable listener;
    final ServiceConnection connection=new ServiceConnection(){
        public void onServiceConnected(ComponentName n,IBinder b){
            audio=((Playback.Link)b).get();
            audio.changed=listener=()->{
                if(!resumed)needsRefresh=true;
                else if(tab==3)refresh();
                else updatePlayer();
            };
            audio.restore(songs);
            refresh();
        }
        public void onServiceDisconnected(ComponentName n){
            if(full!=null)full.dismiss();
            audio=null;player.setVisibility(View.GONE);
        }
    };
    int dp(int n){return Math.round(getResources().getDisplayMetrics().density*n);}
    LinearLayout box(boolean row){
        LinearLayout l=new LinearLayout(this);
        l.setOrientation(row?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }
    void fill(LinearLayout parent,View v){
        boolean row=parent.getOrientation()==LinearLayout.HORIZONTAL;
        parent.addView(v,new LinearLayout.LayoutParams(row?0:-1,row?-2:0,1));
    }
    void panel(View v){
        GradientDrawable bg=new GradientDrawable();
        bg.setCornerRadius(dp(18));bg.setColor(PANEL);v.setBackground(bg);
    }
    TextView label(String s,int size,int color){
        TextView v=new TextView(this);
        v.setText(s);v.setTextSize(size);v.setTextColor(color);
        v.setGravity(Gravity.CENTER_VERTICAL);v.setSingleLine(true);
        v.setEllipsize(android.text.TextUtils.TruncateAt.END);
        v.setPadding(dp(8),dp(3),dp(8),dp(3));
        if(size>=18)v.setTypeface(Typeface.DEFAULT_BOLD);
        return v;
    }
    TextView button(String s,int size,Runnable click){
        TextView v=label(s,size,PINK);v.setGravity(Gravity.CENTER);
        v.setMinHeight(dp(48));v.setMinWidth(dp(44));v.setOnClickListener(x->{
            Diagnostics.action=s;
            click.run();
        });
        android.util.TypedValue value=new android.util.TypedValue();
        getTheme().resolveAttribute(android.R.attr.selectableItemBackground,value,true);
        v.setBackgroundResource(value.resourceId);
        return v;
    }
    void icon(TextView view,int kind,int color){
        view.setText("");
        view.setPadding(dp(12),0,dp(12),0);
        view.setCompoundDrawables(new Glyph(kind,color,dp(24)),null,null,null);
    }
    TextView tool(String name,int kind,Runnable click){
        TextView view=button(name,15,click);
        view.setContentDescription(name);icon(view,kind,0xffffffff);return view;
    }
    void report(){
        try(java.io.BufferedReader in=new java.io.BufferedReader(new java.io.InputStreamReader(openFileInput(Diagnostics.FILE)))){
            StringBuilder data=new StringBuilder();
            for(String line;(line=in.readLine())!=null;)data.append(line).append('\n');
            new AlertDialog.Builder(this).setTitle("Last crash on this phone").setMessage(data.toString())
                .setPositiveButton("Copy",(d,i)->{
                    android.content.ClipboardManager clipboard=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
                    clipboard.setPrimaryClip(ClipData.newPlainText("Lunera Lite",data.toString()));toast("Report copied");
                }).setNegativeButton("Close",null).setNeutralButton("Delete",(d,i)->deleteFile(Diagnostics.FILE)).show();
        }catch(java.io.IOException e){toast("No saved crash report");}
    }
    void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        prefs=getSharedPreferences("library",0);
        LinearLayout root=box(false);root.setBackgroundColor(INK);
        root.setPadding(dp(10),dp(12),dp(10),dp(6));
        root.setFitsSystemWindows(true);
        LinearLayout top=box(true);
        ImageView logo=new ImageView(this);logo.setImageResource(R.drawable.moon);
        top.addView(logo,dp(34),dp(34));
        fill(top,label("Lunera Lite",21,0xffffffff));
        top.addView(tool("Find",Glyph.FIND,this::find));
        top.addView(tool("More",Glyph.MORE,this::menu));
        root.addView(top);
        LinearLayout heading=box(true);
        back=tool("Back",Glyph.BACK,this::onBackPressed);heading.addView(back);
        title=label("All songs",25,0xffffffff);title.setMinHeight(dp(58));fill(heading,title);
        root.addView(heading);
        status=button("Reading music…",14,()->{
            if(tab==4)input("Playlist name",name->{
                if(!prefs.contains("list:"+name))prefs.edit().putString("list:"+name,"").apply();
                playlist=name;refresh();
            });else access();
        });root.addView(status);
        list=new ListView(this);list.setDivider(null);list.setAdapter(rows);
        list.setOnItemClickListener((p,v,i,id)->{
            if(i<0||i>=rows.getCount())return;
            Diagnostics.action="Open "+TABS[tab]+" item";
            if(groupsOpen()){
                if(tab==1)folder=groups.get(i);else playlist=groups.get(i);
                refresh();list.setSelection(0);
            }else if(audio!=null)audio.select(visible,i);
            else toast("Player is starting");
        });
        list.setOnItemLongClickListener((p,v,i,id)->{
            if(!groupsOpen() && i>=0 && i<visible.size())options(visible.get(i));return true;
        });
        fill(root,list);
        player=box(true);panel(player);player.setVisibility(View.GONE);
        player.setPadding(dp(8),dp(4),dp(4),dp(4));
        ImageView mark=new ImageView(this);mark.setImageResource(R.drawable.moon);player.addView(mark,dp(34),dp(34));
        mini=label("Choose a song",15,0xffffffff);mini.setMinHeight(dp(60));
        mini.setContentDescription("Open player");mini.setOnClickListener(v->openPlayer());fill(player,mini);
        toggle=tool("Play or pause",Glyph.PLAY,()->{if(audio!=null)audio.toggle();});
        toggle.setContentDescription("Play or pause");player.addView(toggle);
        player.addView(tool("Next",Glyph.NEXT,()->{if(audio!=null)audio.step(1,false);}));
        root.addView(player);
        LinearLayout nav=box(true);
        nav.setPadding(0,dp(6),0,dp(2));
        for(int i=0;i<5;i++){
            final int k=i;
            tabs[i]=button(TABS[i],11,()->switchTab(k));
            tabs[i].setSingleLine();tabs[i].setPadding(0,dp(6),0,dp(5));tabs[i].setCompoundDrawablePadding(dp(4));fill(nav,tabs[i]);
        }
        root.addView(nav);setContentView(root);
        getWindow().setStatusBarColor(INK);
        getWindow().setNavigationBarColor(INK);
        bound=bindService(new Intent(this,Playback.class),connection,BIND_AUTO_CREATE);
        if(state!=null){
            tab=state.getInt("tab");folder=state.getString("folder");playlist=state.getString("playlist");
        }
        if(getFileStreamPath(Diagnostics.FILE).exists())top.addView(tool("Crash report",Glyph.LIST,this::report));
        access();
    }
    String permission(){return Build.VERSION.SDK_INT>=33?"android.permission.READ_MEDIA_AUDIO":"android.permission.READ_EXTERNAL_STORAGE";}
    void access(){
        if(checkSelfPermission(permission())!=PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{permission()},4);
        else scan();
    }
    @Override public void onRequestPermissionsResult(int code,String[] names,int[] results){
        if(code==4 && results.length>0 && results[0]==PackageManager.PERMISSION_GRANTED)scan();
        else {status.setVisibility(View.VISIBLE);status.setText("Allow music access • Tap to retry");}
    }
    void scan(){
        if(scanning || isFinishing() || isDestroyed())return;
        scanning=true;status.setVisibility(View.VISIBLE);status.setText("Reading music…");
        worker.execute(()->{
            try {
                List<Track> found=Songs.scan(getContentResolver());
                runOnUiThread(()->{
                    if(isDestroyed())return;
                    scanning=false;songs=found;lookup.clear();
                    for(Track t:songs)lookup.put(Songs.key(t),t);
                    if(audio!=null)audio.restore(songs);
                    refresh();
                });
            }catch(RuntimeException e){
                runOnUiThread(()->{scanning=false;status.setText("Unable to scan • Tap to retry");});
            }
        });
    }
    interface Pick { void accept(int i); }
    void choose(String name,String[] values,Pick pick){
        new AlertDialog.Builder(this).setTitle(name).setItems(values,(d,i)->pick.accept(i)).show();
    }
    void input(String name,TextInput result){
        EditText field=new EditText(this);field.setSingleLine(true);
        new AlertDialog.Builder(this).setTitle(name).setView(field).setPositiveButton("OK",(d,i)->{
            String value=field.getText().toString().trim();if(!value.isEmpty())result.run(value);
        }).setNegativeButton("Cancel",null).show();
    }
    interface TextInput {void run(String value);}
    @Override protected void onSaveInstanceState(Bundle out){
        super.onSaveInstanceState(out);
        out.putInt("tab",tab);out.putString("folder",folder);out.putString("playlist",playlist);
    }
    @Override public void onBackPressed(){
        if(folder!=null || playlist!=null)switchTab(tab);
        else if(tab!=0)switchTab(0);
        else super.onBackPressed();
    }
    void switchTab(int k){folder=null;showTab(k);}
    void showTab(int k){tab=k;if(k!=1)folder=null;playlist=null;refresh();list.setSelection(0);}
    String shortPath(String value){
        String name=new java.io.File(value).getName();return name.isEmpty()?value:name;
    }
    void refresh(){
        visible.clear();groups.clear();
        if(groupsOpen()){
            TreeSet<String> keys=new TreeSet<>();
            if(tab==1){for(Track t:songs)keys.add(t.folder);}
            else for(String key:prefs.getAll().keySet())if(key.startsWith("list:"))keys.add(key.substring(5));
            groups.addAll(keys);
        }
        Set<String> fav=prefs.getStringSet("fav",Collections.emptySet());
        if(!groupsOpen())populateTracks(fav);
        renderList();
    }
    void populateTracks(Set<String> fav){
        if(tab==3 || playlist!=null){
            for(String key:prefs.getString(playlist==null?"history":"list:"+playlist,"").split(",")){
                Track t=lookup.get(key);if(t!=null)visible.add(t);
            }
        }else if(tab==0){
            Set<String> excluded=prefs.getStringSet("excluded",Collections.emptySet());
            for(Track t:songs)if(!excluded.contains(t.folder))visible.add(t);
        }
        else for(Track t:songs)if(tab==1?t.folder.equals(folder):fav.contains(Songs.key(t)))visible.add(t);
    }
    void renderList(){
        String heading=playlist!=null?playlist:folder!=null?shortPath(folder):tab==0?"All songs":TABS[tab];
        title.setText(heading+"  ·  "+rows.getCount());
        back.setVisibility(playlist!=null||folder!=null?View.VISIBLE:View.GONE);
        int[] icons={Glyph.SONG,Glyph.FOLDER,Glyph.FAV,Glyph.CLOCK,Glyph.LIST};
        for(int i=0;i<5;i++){
            int color=tab==i?PINK:MUTED;
            tabs[i].setTextColor(color);
            tabs[i].setSelected(tab==i);
            tabs[i].setCompoundDrawables(null,new Glyph(icons[i],color,dp(21)),null,null);
        }
        if(!scanning && checkSelfPermission(permission())==PackageManager.PERMISSION_GRANTED){
            boolean create=tab==4 && playlist==null;
            status.setVisibility(rows.getCount()==0||create?View.VISIBLE:View.GONE);
            status.setText(create?"+  New playlist":songs.isEmpty()?"Allow access or rescan music":
                tab==2?"Long-press a song to add favourites":tab==3?"Play a song to start your history":
                tab==4?"Long-press a song to add it here":"No songs here • Rescan");
            status.setEnabled(create||songs.isEmpty()||tab<2);
        }
        updatePlayer();
    }
    void updatePlayer(){
        rows.notifyDataSetChanged();
        if(audio==null || audio.current()==null)return;
        Track t=audio.current();
        player.setVisibility(View.VISIBLE);
        mini.setText(t.title+"  ·  "+t.artist);
        icon(toggle,audio.playing?Glyph.PAUSE:Glyph.PLAY,PINK);
        if(full!=null && full.isShowing()){
            loadCover(t);
            fullTitle.setText(t.title+"\n"+t.artist);
            fullButton.setText(audio.playing?"Pause":"Play");tick();
        }
    }
    void find(){
        input("Find in this list",q->{
            if(groupsOpen()){
                for(int j=0;j<groups.size();j++)if(groups.get(j).toLowerCase(Locale.ROOT).contains(q.toLowerCase(Locale.ROOT))){
                    list.setSelection(j);return;
                }
            }
            for(int i=0;i<visible.size();i++){
                Track t=visible.get(i);
                if((t.title+" "+t.artist).toLowerCase(Locale.ROOT).contains(q.toLowerCase(Locale.ROOT))){
                    list.setSelection(i);return;
                }
            }toast("No match");
        });
    }
    void options(Track t){
        String key=Songs.key(t);
        Set<String> fav=new HashSet<>(prefs.getStringSet("fav",Collections.emptySet()));
        choose(t.title,new String[]{fav.contains(key)?"Remove favourite":"Add favourite","Add to playlist","Add to queue",playlist!=null?"Remove from playlist":"Show folder"},i->{
            if(i==0){
                if(!fav.remove(key))fav.add(key);
                prefs.edit().putStringSet("fav",fav).apply();refresh();
            }else if(i==1)playlists(key);
            else if(i==2 && audio!=null){
                if(audio.current()==null)audio.select(Collections.singletonList(t),0);
                else {audio.queue=new ArrayList<>(audio.queue);audio.queue.add(t);toast("Added to queue");}
            }else if(i==3){
                if(playlist==null){folder=t.folder;showTab(1);}
                else editList(playlist,key,false);
            }
        });
    }
    void editList(String name,String key,boolean add){
        String id="list:"+name;
        LinkedHashSet<String> keys=new LinkedHashSet<>(Arrays.asList(prefs.getString(id,"").split(",")));
        keys.remove("");
        if(add)keys.add(key);else keys.remove(key);
        prefs.edit().putString(id,android.text.TextUtils.join(",",keys)).apply();refresh();
    }
    void playlists(String key){
        List<String> names=new ArrayList<>();
        for(String id:prefs.getAll().keySet())if(id.startsWith("list:"))names.add(id.substring(5));
        Collections.sort(names);names.add(0,"Create playlist");
        choose("Playlists",names.toArray(new String[0]),i->{
            if(i==0)input("Playlist name",name->{
                if(key!=null)editList(name,key,true);
                else {if(!prefs.contains("list:"+name))prefs.edit().putString("list:"+name,"").apply();tab=4;folder=null;playlist=name;refresh();}
            });
            else if(key!=null)editList(names.get(i),key,true);
            else {tab=4;folder=null;playlist=names.get(i);refresh();}
        });
    }
    void menu(){
        choose("Lunera Lite  1.0.1",new String[]{"Playlists","Focus playing song","Rescan music","Sleep timer","Stop playback","Folders in All Songs","Last crash report"},i->{
            if(i==0)switchTab(4);
            if(i==1 && audio!=null && audio.current()!=null){
                long id=audio.current().id;showTab(0);
                for(int j=0;j<visible.size();j++)if(visible.get(j).id==id){list.setSelection(j);break;}
            }
            if(i==2)access();
            if(i==3)choose("Stop playback after",new String[]{"Off","15 min","30 min","60 min"},j->{if(audio!=null)audio.timer(new int[]{0,15,30,60}[j]);});
            if(i==6)report();
            if(i==5)includeFolders();
            if(i==4 && audio!=null)audio.stopAudio();
        });
    }
    String time(int ms){return String.format(Locale.ROOT,"%d:%02d",ms/60000,ms/1000%60);}
    final Runnable pulse=this::tick;
    void tick(){
        if(bar==null)return;
        bar.removeCallbacks(pulse);
        if(!resumed || full==null || !full.isShowing() || audio==null)return;
        int length=audio.duration(),pos=audio.position();
        if(!bar.isPressed()){bar.setMax(length);bar.setProgress(pos);}
        elapsed.setText(time(pos)+"     /     "+time(length));
        if(audio.playing)bar.postDelayed(pulse,1500);
    }
    void openPlayer(){
        if(audio==null || audio.current()==null || (full!=null&&full.isShowing()))return;
        Diagnostics.action="Open player";
        full=new Dialog(this,android.R.style.Theme_Material_NoActionBar);
        LinearLayout l=box(false);l.setBackgroundColor(INK);l.setFitsSystemWindows(true);
        l.setPadding(dp(20),dp(24),dp(20),dp(24));
        l.addView(button("⌄    Now playing",16,()->full.dismiss()));
        ImageView mark=cover=new ImageView(this);mark.setImageResource(R.drawable.moon);
        mark.setScaleType(ImageView.ScaleType.FIT_CENTER);mark.setPadding(0,dp(24),0,dp(24));fill(l,mark);
        fullTitle=label("",20,0xffffffff);fullTitle.setSingleLine(false);fullTitle.setMaxLines(3);l.addView(fullTitle);
        bar=new SeekBar(this);bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar b,int p,boolean user){}
            public void onStartTrackingTouch(SeekBar b){}
            public void onStopTrackingTouch(SeekBar b){if(audio!=null)audio.seek(b.getProgress());}
        });
        l.addView(bar);elapsed=label("",14,MUTED);l.addView(elapsed);
        LinearLayout controls=box(true);panel(controls);
        fill(controls,button("Prev",16,()->audio.step(-1,false)));
        fullButton=button("Play",18,()->audio.toggle());fill(controls,fullButton);
        fill(controls,button("Next",16,()->audio.step(1,false)));l.addView(controls);
        LinearLayout modes=box(true);
        TextView shuffle=button(audio.shuffle?"Random":"In order",13,()->{});
        shuffle.setOnClickListener(v->{audio.shuffle=!audio.shuffle;shuffle.setText(audio.shuffle?"Random":"In order");});
        String[] labels={"Repeat off","Repeat all","Repeat one"};
        TextView repeat=button(labels[audio.repeat],13,()->{});
        repeat.setOnClickListener(v->{audio.repeat=(audio.repeat+1)%3;repeat.setText(labels[audio.repeat]);});
        fill(modes,shuffle);fill(modes,repeat);
        fill(modes,button("Queue",13,()->{
            String[] names=new String[audio.queue.size()];
            for(int i=0;i<names.length;i++)names[i]=audio.queue.get(i).title;
            choose("Play queue",names,i->{if(audio!=null)audio.select(audio.queue,i);});
        }));l.addView(modes);
        full.setContentView(l);full.setOnDismissListener(d->{
            bar.removeCallbacks(pulse);cover.setImageDrawable(null);artworkId=-1;artGeneration++;
        });full.show();refresh();
    }
    @Override protected void onResume(){super.onResume();resumed=true;if(needsRefresh){needsRefresh=false;refresh();}else updatePlayer();}
    @Override protected void onPause(){resumed=false;if(bar!=null)bar.removeCallbacks(pulse);if(audio!=null)audio.save();super.onPause();}
    @Override protected void onDestroy(){
        if(full!=null)full.dismiss();
        if(audio!=null && audio.changed==listener)audio.changed=null;
        if(bound)unbindService(connection);
        worker.shutdownNow();super.onDestroy();
    }
    final class Rows extends BaseAdapter {
        public int getCount(){return groupsOpen()?groups.size():visible.size();}
        public Object getItem(int i){return groupsOpen()?groups.get(i):visible.get(i);}
        public long getItemId(int i){return i;}
        public View getView(int i,View old,ViewGroup parent){
            LinearLayout row=(LinearLayout)old;
            if(row==null){
                row=box(true);row.setMinimumHeight(dp(68));
                TextView tile=label("",16,PINK);tile.setGravity(Gravity.CENTER);tile.setPadding(0,0,0,0);
                row.addView(tile,dp(44),dp(44));
                LinearLayout lines=box(false);
                lines.addView(label("",16,0xffffffff));lines.addView(label("",13,MUTED));fill(row,lines);
                TextView more=tool("Song options",Glyph.MORE,()->{});more.setFocusable(false);row.addView(more);
            }
            TextView tile=(TextView)row.getChildAt(0),more=(TextView)row.getChildAt(2);
            LinearLayout lines=(LinearLayout)row.getChildAt(1);
            TextView name=(TextView)lines.getChildAt(0),sub=(TextView)lines.getChildAt(1);
            boolean group=groupsOpen();
            Track t=group?null:visible.get(i);
            boolean selected=t!=null && audio!=null && audio.current()!=null && audio.current().id==t.id;
            String text=group?shortPath(groups.get(i)):t.title;
            name.setText(text);name.setTextColor(selected?PINK:0xffffffff);
            sub.setText(group?(tab==1?groups.get(i):"Playlist"):t.artist);
            more.setVisibility(group?View.GONE:View.VISIBLE);
            more.setOnClickListener(v->{if(t!=null)options(t);});
            GradientDrawable bg=new GradientDrawable();
            int[] colors={0xff402738,0xff233948,0xff352d50,0xff20413d};
            bg.setColor(colors[text.hashCode()&3]);bg.setCornerRadius(dp(12));tile.setBackground(bg);
            tile.setText(selected && audio.playing?"♫":text.isEmpty()?"♪":text.substring(0,text.offsetByCodePoints(0,1)).toUpperCase(Locale.ROOT));
            tile.setTextColor(selected?PINK:0xfff3dfed);
            return row;
        }
    }
}
