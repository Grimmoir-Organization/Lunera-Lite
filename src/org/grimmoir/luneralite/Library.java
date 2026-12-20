package org.grimmoir.luneralite;
import android.app.*;
import java.io.File;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.graphics.drawable.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.concurrent.*;
import static org.grimmoir.luneralite.Songs.Track;

public final class Library extends Activity {
    int INK,PINK,MUTED;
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
    TextView title, mini, toggle, status, fullTitle, elapsed;
    TextView[] tabs=new TextView[5];
    ListView list;
    SeekBar bar;
    Dialog full;
    ImageView fullButton,cover;
    FrameLayout coverFrame;
    Backdrop playerBackground;
    void paintCover(Bitmap art){
        cover.setScaleType(ImageView.ScaleType.FIT_CENTER);cover.setImageBitmap(art);
        coverFrame.setBackgroundColor(CARD);
        coverFrame.setBackground(shape(CARD,22));
    }
    long artworkId=-1;
    int artGeneration;
    boolean needsRefresh;
    void loadCover(Track t) {
        if(!resumed || artworkId==t.id)return;
        artworkId=t.id;
        int generation=++artGeneration;
        coverFrame.setBackground(shape(CARD,22));
        cover.setScaleType(ImageView.ScaleType.CENTER);cover.setImageResource(R.drawable.moon);
        playerBackground.crop=frame;playerBackground.invalidate();
        worker.execute(()->{
            android.graphics.Bitmap bitmap=Artwork.load(getContentResolver(),t);
            if(bitmap!=null)runOnUiThread(()->{
                if(generation==artGeneration && full!=null && full.isShowing() && !isDestroyed())
                    paintCover(bitmap);
            });
        });
    }
    boolean light;
    int FG,GLASS,SOFT,CARD;
    TextView favourites,count,sort,miniArtist,artist,end,like,shuffle,repeat;
    ImageView miniCover;
    LinearLayout floats;
    Backdrop wallpaper;
    Backdrop.Crop frame;
    final Map<String,Integer> totals=new HashMap<>();
    final android.util.LruCache<Long,Bitmap> thumbs=new android.util.LruCache<Long,Bitmap>(3072){
        protected int sizeOf(Long k,Bitmap b){return b.getByteCount()/1024+1;}
    };
    final Set<Long> missing=new HashSet<>();
    final ExecutorService images=new ThreadPoolExecutor(1,1,0L,TimeUnit.MILLISECONDS,
        new LinkedBlockingQueue<Runnable>(18),new ThreadPoolExecutor.DiscardOldestPolicy());
    void thumb(ImageView v,Track t){
        v.setTag(t.id);
        Bitmap art=thumbs.get(t.id);
        if(art!=null){v.setImageBitmap(art);return;}
        v.setImageResource(R.drawable.moon);
        if(missing.contains(t.id)||images.isShutdown())return;
        images.execute(()->{
            if(Thread.currentThread().isInterrupted())return;
            Bitmap hit=thumbs.get(t.id);
            if(hit==null){
                Bitmap b=Artwork.load(getContentResolver(),t,144);
                if(b!=null){
                    float scale=Math.min(1,144f/Math.max(b.getWidth(),b.getHeight()));
                    hit=Bitmap.createScaledBitmap(b,Math.max(1,Math.round(b.getWidth()*scale)),Math.max(1,Math.round(b.getHeight()*scale)),true);
                    thumbs.put(t.id,hit);
                }
            }
            Bitmap result=hit;
            runOnUiThread(()->{
                if(isDestroyed())return;
                if(result==null)missing.add(t.id);
                else if(Long.valueOf(t.id).equals(v.getTag()))v.setImageBitmap(result);
            });
        });
    }
    GradientDrawable shape(int color,int radius){
        GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));return g;
    }
    void glass(View v,int radius){
        GradientDrawable g=shape(GLASS,radius);g.setStroke(1,light?0x26000000:0x55ffffff);v.setBackground(g);
    }
    void gap(LinearLayout parent,int h){parent.addView(new Space(this),1,dp(h));}
    void round(ImageView v,int radius){
        v.setScaleType(ImageView.ScaleType.CENTER_CROP);
        v.setBackground(shape(SOFT,radius));v.setClipToOutline(true);
    }
    TextView circle(String name,int kind,Runnable action){
        TextView v=tool(name,kind,action);glass(v,30);return v;
    }
    ImageView transport(String name,int type,int size,Runnable click){
        ImageView view=new ImageView(this);
        view.setContentDescription(name);
        view.setScaleType(ImageView.ScaleType.CENTER);
        view.setMinimumHeight(dp(48));
        view.setImageDrawable(new Glyph(type,FG,dp(size)));
        view.setOnClickListener(v->{Diagnostics.action=name;click.run();});
        return view;
    }
    void colors(Window w){
        w.setStatusBarColor(INK);w.setNavigationBarColor(INK);
        w.setWindowAnimations(0);
        if(light)w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
    }
    final Set<Dialog> dialogs=Collections.newSetFromMap(new WeakHashMap<Dialog,Boolean>());
    Dialog page(LinearLayout content,boolean background){
        Dialog d=new Dialog(this,android.R.style.Theme_Material_NoActionBar);dialogs.add(d);
        FrameLayout host=new FrameLayout(this);
        if(background){
            Backdrop bg=new Backdrop(this,frame,light);
            host.addView(bg);if("player".equals(content.getTag()))playerBackground=bg;
        }else host.setBackgroundColor(INK);
        host.addView(content);host.setFitsSystemWindows(true);
        d.setContentView(host);colors(d.getWindow());return d;
    }
    LinearLayout header(String name,Dialog d){
        LinearLayout h=box(true);h.addView(circle("Back",Glyph.BACK,d::dismiss));
        TextView txt=label(name,25,FG);txt.setPadding(dp(14),0,0,0);fill(h,txt);return h;
    }
    Dialog sheet(String name,LinearLayout content){
        Dialog d=new Dialog(this,android.R.style.Theme_Material_NoActionBar);dialogs.add(d);
        Window w=d.getWindow();w.setBackgroundDrawable(new ColorDrawable(0));w.setGravity(Gravity.BOTTOM);
        w.setWindowAnimations(0);w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);w.setDimAmount(.38f);
        LinearLayout card=box(false);card.setBackground(shape(CARD,22));card.setPadding(dp(16),dp(10),dp(16),dp(12));
        LinearLayout h=box(true);TextView caption=label(name,18,FG);caption.setTypeface(Typeface.DEFAULT_BOLD);fill(h,caption);h.addView(tool("Close",Glyph.CLOSE,d::dismiss));card.addView(h);
        ScrollView sc=new ScrollView(this);sc.addView(content);
        card.addView(sc,new LinearLayout.LayoutParams(-1,-2,1));
        FrameLayout outside=new FrameLayout(this);outside.setPadding(dp(12),dp(12),dp(12),dp(12));
        outside.addView(card,-1,-2);d.setContentView(outside);d.setCanceledOnTouchOutside(true);
        w.setLayout(-1,-2);w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        return d;
    }
    TextView item(String s,int type,Runnable run){
        TextView v=button(s,15,run);v.setSingleLine(false);v.setMaxLines(2);v.setGravity(Gravity.CENTER_VERTICAL);
        v.setTextColor(FG);v.setCompoundDrawablePadding(dp(14));v.setMinHeight(dp(52));
        v.setCompoundDrawables(new Glyph(type,PINK,dp(21)),null,new Glyph(Glyph.RIGHT,MUTED,dp(15)),null);
        return v;
    }
    void choose(String name,String[] values,Pick pick){
        LinearLayout items=box(false);Dialog d=sheet(name,items);
        ListView choices=new ListView(this);
        choices.setDivider(new ColorDrawable(SOFT));choices.setDividerHeight(1);
        choices.setAdapter(new BaseAdapter(){
            public int getCount(){return values.length;}
            public String getItem(int i){return values[i];}
            public long getItemId(int i){return i;}
            public View getView(int i,View old,ViewGroup parent){
                TextView v=old==null?label("",16,FG):(TextView)old;
                v.setText(values[i]);v.setMinHeight(dp(52));
                int icon=name.equals("Play queue")?Glyph.SONG:Glyph.RIGHT;
                if(values[i].toLowerCase(Locale.ROOT).contains("favourite"))icon=Glyph.FAV;
                v.setCompoundDrawables(new Glyph(icon,PINK,dp(18)),null,null,null);v.setCompoundDrawablePadding(dp(12));
                return v;
            }
        });
        choices.setOnItemClickListener((p,v,i,id)->{d.dismiss();pick.accept(i);});
        items.addView(choices,-1,Math.min(dp(53)*Math.min(10,values.length),getResources().getDisplayMetrics().heightPixels/2));
        d.show();
    }
    void input(String name,TextInput result){
        LinearLayout body=box(false);body.setGravity(Gravity.TOP);body.setPadding(dp(16),dp(16),dp(16),dp(12));
        Dialog d=page(body,true);
        body.addView(header(name,d));gap(body,16);
        EditText field=new EditText(this);field.setSingleLine(true);field.setTextColor(FG);
        field.setHint(name.startsWith("Find")?"Song or artist":"Name");field.setHintTextColor(MUTED);
        field.setPadding(dp(15),dp(12),dp(15),dp(12));field.setBackground(shape(SOFT,16));body.addView(field);
        Runnable submit=()->{String value=field.getText().toString().trim();if(!value.isEmpty()){d.dismiss();result.run(value);}};
        LinearLayout buttons=box(true);fill(buttons,button("Cancel",16,d::dismiss));fill(buttons,button("OK",16,submit));
        body.addView(buttons);field.setOnEditorActionListener((v,i,e)->{submit.run();return true;});
        d.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
        d.show();field.requestFocus();
    }
    void includeFolders(){
        Set<String> excluded=new HashSet<>(prefs.getStringSet("excluded",Collections.emptySet()));
        LinearLayout body=box(false);Dialog d=sheet("Folders in All Songs",body);
        for(String path:new TreeSet<>(totals.keySet())){
            TextView row=item(shortPath(path),Glyph.FOLDER,()->{});
            Runnable redraw=()->row.setCompoundDrawables(new Glyph(Glyph.FOLDER,MUTED,dp(22)),null,
                excluded.contains(path)?null:new Glyph(Glyph.EQUAL,PINK,dp(18)),null);
            redraw.run();
            row.setOnClickListener(v->{if(!excluded.remove(path))excluded.add(path);redraw.run();});body.addView(row);
        }
        body.addView(button("Apply",17,()->{prefs.edit().putStringSet("excluded",excluded).apply();d.dismiss();showTab(0);}));
        d.show();
    }
    void report(){
        try(java.io.BufferedReader in=new java.io.BufferedReader(new java.io.InputStreamReader(openFileInput(Diagnostics.FILE)))){
            StringBuilder data=new StringBuilder();
            for(String line;(line=in.readLine())!=null;)data.append(line).append('\n');
            LinearLayout body=box(false);Dialog d=sheet("Last crash report",body);
            TextView details=label(data.toString(),12,FG);details.setSingleLine(false);body.addView(details);
            body.addView(button("Copy",16,()->{
                ((ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Lunera Lite",data.toString()));
                toast("Report copied");d.dismiss();
            }));
            body.addView(button("Delete",16,()->{deleteFile(Diagnostics.FILE);d.dismiss();}));d.show();
        }catch(java.io.IOException e){toast("No saved crash report");}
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
        StateListDrawable feedback=new StateListDrawable();
        feedback.addState(new int[]{android.R.attr.state_pressed},shape(SOFT,16));
        feedback.addState(new int[]{android.R.attr.state_focused},shape(SOFT,16));
        v.setBackground(feedback);
        return v;
    }
    void icon(TextView view,int kind,int color){
        view.setText("");
        view.setPadding(dp(12),0,dp(12),0);
        view.setCompoundDrawables(new Glyph(kind,color,dp(24)),null,null,null);
    }
    TextView tool(String name,int kind,Runnable click){
        TextView view=button(name,15,click);
        view.setContentDescription(name);icon(view,kind,FG);return view;
    }
    void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        prefs=getSharedPreferences("library",0);
        setVolumeControlStream(android.media.AudioManager.STREAM_MUSIC);
        String theme=prefs.getString("theme",prefs.getBoolean("light",false)?"Light":"Dark");
        light="Light".equals(theme)||("System".equals(theme)&&(getResources().getConfiguration().uiMode&48)!=32);
        INK=light?0xfff3f4f8:0xff101117;
        FG=light?0xff131217:0xfffaf9ff;MUTED=light?0xff595965:0xffb5b7c5;
        GLASS=light?0xdafaf9fc:0xd52a2734;SOFT=light?0x1f121217:0x25ffffff;
        CARD=light?0xffffffff:0xff20222c;PINK=light?0xffc61e4d:0xffff6785;
        GLASS=CARD;
        PINK=prefs.getInt("accent",PINK);
        frame=new Backdrop.Crop(null,null);
        FrameLayout host=new FrameLayout(this);host.setFitsSystemWindows(true);
        wallpaper=new Backdrop(this,frame,light);host.addView(wallpaper);
        LinearLayout root=box(false);root.setPadding(dp(14),dp(10),dp(14),dp(10));
        top=box(true);
        banner=new FrameLayout(this);root.addView(banner,-1,Math.max(dp(105),Math.min(dp(146),(getResources().getDisplayMetrics().widthPixels-dp(28))/3)));
        back=tool("Back",Glyph.BACK,this::onBackPressed);back.setVisibility(View.GONE);top.addView(back);
        title=label("All songs",25,FG);title.setTypeface(Typeface.DEFAULT_BOLD);title.setMinHeight(dp(52));fill(top,title);
        title.setOnClickListener(v->find());
        top.addView(tool("Find",Glyph.FIND,this::find));
        top.addView(circle("Settings",Glyph.GEAR,this::menu));
        root.addView(top);
        LinearLayout summary=box(true);
        count=label("",13,PINK);count.setTypeface(Typeface.DEFAULT_BOLD);fill(summary,count);
        sort=button("Sort by",14,this::order);sort.setTextColor(FG);sort.setCompoundDrawablePadding(dp(8));
        sort.setCompoundDrawables(null,null,new Glyph(Glyph.SORT,FG,dp(21)),null);
        findInCollection=tool("Find in collection",Glyph.FIND,this::find);
        findInCollection.setVisibility(View.GONE);summary.addView(findInCollection);
        summary.addView(sort);root.addView(summary);
        TextView favTab=item("Favourites",Glyph.FAV,()->switchTab(2));
        favourites=favTab;root.addView(favTab);
        status=button("Reading music…",14,()->{
            if(checkSelfPermission(permission())!=PackageManager.PERMISSION_GRANTED){access();return;}
            if(tab==4)input("Playlist name",name->{
                if(!prefs.contains("list:"+name))prefs.edit().putString("list:"+name,"").apply();
                playlist=name;refresh();
            });else access();
        });root.addView(status);
        list=new ListView(this);list.setOverScrollMode(View.OVER_SCROLL_NEVER);list.setDivider(null);list.setAdapter(rows);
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
        FrameLayout stage=new FrameLayout(this);stage.addView(list);fill(root,stage);
        list.setOverScrollMode(View.OVER_SCROLL_NEVER);list.setCacheColorHint(0);list.setVerticalScrollBarEnabled(true);
        list.setClipToPadding(false);list.setPadding(0,0,0,dp(114));
        floats=box(false);floats.setClipChildren(false);
        floats.addView(circle("Focus playing song",Glyph.FOCUS,this::focusSong));
        gap(floats,8);floats.addView(circle("Shuffle",Glyph.SHUFFLE,this::playRandom));
        FrameLayout.LayoutParams anchor=new FrameLayout.LayoutParams(dp(48),-2,Gravity.BOTTOM|Gravity.END);
        anchor.setMargins(0,0,dp(4),dp(6));stage.addView(floats,anchor);
        player=box(true);glass(player,34);player.setVisibility(View.GONE);
        player.setPadding(dp(10),dp(4),dp(6),dp(4));
        miniCover=new ImageView(this);round(miniCover,9);player.addView(miniCover,dp(42),dp(42));
        LinearLayout details=box(false);
        mini=label("",16,FG);mini.setTypeface(Typeface.create("sans-serif-medium",0));
        miniArtist=label("",12,MUTED);details.addView(mini);details.addView(miniArtist);
        details.setContentDescription("Open player");details.setOnClickListener(v->openPlayer());
        miniCover.setOnClickListener(v->openPlayer());fill(player,details);
        toggle=tool("Play or pause",Glyph.PLAY,()->{if(audio!=null)audio.toggle();});
        player.addView(toggle);
        player.addView(tool("Next",Glyph.NEXT,()->{if(audio!=null)audio.step(1,false);}));
        root.addView(player);gap(root,8);
        LinearLayout nav=box(true);glass(nav,38);
        nav.setPadding(dp(4),dp(4),dp(4),dp(4));
        for(int k:new int[]{0,4,1,3}){
            tabs[k]=button(k==0?"All songs":TABS[k],11,()->switchTab(k));
            tabs[k].setContentDescription(TABS[k]);
            tabs[k].setPadding(0,dp(5),0,dp(5));tabs[k].setCompoundDrawablePadding(dp(3));fill(nav,tabs[k]);
        }
        root.addView(nav);host.addView(root,-1,-1);setContentView(host);colors(getWindow());
        worker.execute(()->{
            try(java.io.InputStream input=Backdrop.file(this).openRead()){
                Bitmap bmp=Backdrop.decode(this,android.net.Uri.fromFile(new File(getFilesDir(),"wallpaper.jpg")));
                runOnUiThread(()->{
                    if(!isDestroyed() && frame.source==null && bmp!=null){
                        frame=new Backdrop.Crop(bmp,prefs);wallpaper.crop=frame;wallpaper.invalidate();
                    }
                });
            }catch(java.io.IOException|RuntimeException|OutOfMemoryError ignored){}
        });
        bound=bindService(new Intent(this,Playback.class),connection,BIND_AUTO_CREATE);
        if(state!=null){
            bannerRequest=state.getString("bannerRequest");lyricKey=state.getString("lyricsRequest");tab=state.getInt("tab");folder=state.getString("folder");playlist=state.getString("playlist");
        }
        renderList();
        access();
        Updates.schedule(this);
        openFromCard=state==null&&"lite.PLAYER".equals(getIntent().getAction());
        if("lite.UPDATE".equals(getIntent().getAction()) && state==null)software();
    }
    String permission(){return Build.VERSION.SDK_INT>=33?"android.permission.READ_MEDIA_AUDIO":"android.permission.READ_EXTERNAL_STORAGE";}
    void access(){
        if(checkSelfPermission(permission())!=PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{permission()},4);
        else scan();
    }
    @Override public void onRequestPermissionsResult(int code,String[] names,int[] results){
        if(code==55){
            Runnable run=pendingWrite;pendingWrite=null;
            if(results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED&&run!=null)run.run();
            else toast("Storage permission required for that change");return;
        }
        if(code==4 && results.length>0 && results[0]==PackageManager.PERMISSION_GRANTED)scan();
        else {status.setVisibility(View.VISIBLE);status.setText("Allow music access • Tap to retry");}
    }
    void scan(){
        if(scanning || isFinishing() || isDestroyed())return;
        scanning=true;status.setVisibility(View.VISIBLE);status.setText("Reading music…");
        worker.execute(()->{
            try {
                List<Track> found=Songs.scan(getContentResolver());
                if (Thread.currentThread().isInterrupted()) return;
                Upgrade.read(this, prefs, found);
                for(Track t:found)readTags(t);
                runOnUiThread(()->{
                    if(isDestroyed())return;
                    scanning=false;allTracks=found;
                    applyLibrary();
                    if(!found.isEmpty() && !prefs.contains("chosen") && !isFinishing()) folders();
                });
            }catch(RuntimeException|OutOfMemoryError e){
                runOnUiThread(()->{scanning=false;status.setText("Unable to scan • Tap to retry");});
            }
        });
    }
    interface Pick {void accept(int i);}
    interface TextInput {void run(String value);}
    @Override protected void onSaveInstanceState(Bundle out){
        super.onSaveInstanceState(out);out.putString("bannerRequest",bannerRequest);out.putString("lyricsRequest",lyricKey);
        out.putInt("tab",tab);out.putString("folder",folder);out.putString("playlist",playlist);
    }
    @Override public void onBackPressed(){
        if(tab==2)switchTab(4);
        else if(folder!=null || playlist!=null)switchTab(tab);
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
        if(!groupsOpen()){populateTracks(fav);arrange();}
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
    TextView findInCollection;
    FrameLayout banner;
    LinearLayout top;
    String bannerRequest;
    String collectionKey(){
        String value=folder!=null?"folder:"+folder:playlist!=null?"playlist:"+playlist:"favourites";
        return "banner-"+UUID.nameUUIDFromBytes(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }
    void renderBanner(String heading){
        boolean show=folder!=null||playlist!=null||tab==2;
        top.setVisibility(show?View.GONE:View.VISIBLE);
        findInCollection.setVisibility(show?View.VISIBLE:View.GONE);
        count.setVisibility(show?View.INVISIBLE:View.VISIBLE);
        banner.setVisibility(show?View.VISIBLE:View.GONE);banner.removeAllViews();
        if(!show)return;
        String key=collectionKey();
        int mode=prefs.getInt(key,-1);
        ImageView art=new ImageView(this);round(art,22);
        art.setBackground(shape(palette[mode>=0&&mode<palette.length?mode:(key.hashCode()&0x7fffffff)%palette.length],22));
        banner.addView(art,-1,-1);
        if(mode==-2){
            images.execute(()->{
                try(java.io.InputStream in=new android.util.AtomicFile(new File(getFilesDir(),key)).openRead()){
                    Bitmap bmp=BitmapFactory.decodeStream(in);
                    runOnUiThread(()->{if(!isDestroyed()&&art.getParent()==banner)art.setImageBitmap(bmp);});
                }catch(java.io.IOException|OutOfMemoryError ignored){}
            });
        }else if(mode==-1&&!visible.isEmpty()){
            Track first=visible.get(0);
            images.execute(()->{
                Bitmap cover=Artwork.load(getContentResolver(),first);
                if(cover!=null)runOnUiThread(()->{if(!isDestroyed()&&art.getParent()==banner)art.setImageBitmap(cover);});
            });
        }
        GradientDrawable shade=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{0x10000000,0x10000000,0xbb000000});
        shade.setCornerRadius(dp(22));art.setForeground(shade);
        LinearLayout labels=box(false);labels.setPadding(dp(16),0,dp(16),dp(9));
        TextView name=label(heading,21,Color.WHITE);name.setPadding(0,0,0,0);labels.addView(name);
        TextView n=label(visible.size()+(visible.size()==1?" song":" songs"),13,Color.WHITE);n.setPadding(0,0,0,0);labels.addView(n);
        banner.addView(labels,new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM));
        for(int i=0;i<2;i++){
            ImageView v=transport(i==0?"Back":"Edit banner",i==0?Glyph.BACK:Glyph.EDIT,20,i==0?this::onBackPressed:()->editBanner(key));
            v.setColorFilter(Color.WHITE);v.setBackground(shape(0x76000000,20));
            FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(dp(36),dp(36),Gravity.TOP|(i==0?Gravity.START:Gravity.END));
            lp.setMargins(dp(9),dp(7),dp(9),0);banner.addView(v,lp);
        }
    }
    final int[] palette={0xff963353,0xff46518b,0xff10675d,0xff79488b,0xff9c562b};
    void editBanner(String key){
        LinearLayout body=box(false),colors=box(true);Dialog d=sheet("Edit banner",body);body.addView(colors);
        String[] names={"Berry","Indigo","Teal","Plum","Copper"};
        for(int i=0;i<palette.length;i++){
            int choice=i;
            FrameLayout slot=new FrameLayout(this);fill(colors,slot);
            ImageView swatch=new ImageView(this);swatch.setBackground(shape(palette[i],24));
            swatch.setContentDescription(names[i]);
            if(prefs.getInt(key,-1)==i)swatch.setImageDrawable(new Glyph(Glyph.CHECK,Color.WHITE,dp(21)));
            swatch.setOnClickListener(v->{d.dismiss();setBanner(key,choice);});
            slot.addView(swatch,new FrameLayout.LayoutParams(dp(40),dp(40),Gravity.CENTER));
        }
        gap(body,12);
        action(body,d,prefs.getInt(key,-1)==-2?"Change photo":"Choose photo",Glyph.IMAGE,()->{
            bannerRequest=key;document(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"),57);
        });
        action(body,d,"Restore automatic banner",Glyph.UPDATE,()->setBanner(key,-1));d.show();
    }
    void setBanner(String key,int choice){
        if(choice!=-2)new android.util.AtomicFile(new File(getFilesDir(),key)).delete();
        prefs.edit().putInt(key,choice).apply();renderList();
    }
    void saveBanner(String key,android.net.Uri uri){
        if(key==null||!"content".equals(uri.getScheme()))return;
        worker.execute(()->{
            android.util.AtomicFile file=new android.util.AtomicFile(new File(getFilesDir(),key));
            java.io.FileOutputStream out=null;
            try{
                Bitmap bitmap=Backdrop.decode(this,uri);
                out=file.startWrite();
                if(!bitmap.compress(Bitmap.CompressFormat.JPEG,89,out))throw new java.io.IOException();
                file.finishWrite(out);
                prefs.edit().putInt(key,-2).apply();
                runOnUiThread(()->{if(!isDestroyed())renderList();});
            }catch(Exception|OutOfMemoryError e){
                if(out!=null)file.failWrite(out);
                runOnUiThread(()->toast("Could not load banner photo"));
            }
        });
    }
    void renderList(){
        String heading=playlist!=null?playlist:folder!=null?shortPath(folder):tab==0?"All songs":TABS[tab];
        renderBanner(heading);title.setText(heading);favourites.setVisibility(tab==4&&playlist==null?View.VISIBLE:View.GONE);
        back.setVisibility(playlist!=null||folder!=null||tab==2?View.VISIBLE:View.GONE);
        count.setText(rows.getCount()+(groupsOpen()?(tab==1?" folders":" playlists"):(rows.getCount()==1?" song":" songs")));
        sort.setVisibility(groupsOpen()?View.GONE:View.VISIBLE);
        floats.setVisibility(groupsOpen()||visible.isEmpty()?View.GONE:View.VISIBLE);
        int[] icons={Glyph.SONG,Glyph.FOLDER,Glyph.FAV,Glyph.CLOCK,Glyph.LIST};
        for(int i=0;i<5;i++){
            if(tabs[i]==null)continue;
            boolean active=tab==i||tab==2&&i==4;
            tabs[i].setTextColor(active?PINK:FG);tabs[i].setSelected(active);
            tabs[i].setBackground(shape(active?SOFT:0,32));
            tabs[i].setCompoundDrawables(null,new Glyph(icons[i],active?PINK:FG,dp(23)),null,null);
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
    void ticker(TextView v,String value){
        if(android.text.TextUtils.equals(value,v.getText()))return;
        v.setText(value);v.setEllipsize(android.text.TextUtils.TruncateAt.END);
    }
    void screen(){
        boolean keep=prefs.getBoolean("screen",false)&&audio!=null&&audio.playing;
        getWindow().getDecorView().setKeepScreenOn(keep);
        if(full!=null&&full.isShowing())full.getWindow().getDecorView().setKeepScreenOn(keep);
    }
    boolean openFromCard;
    void updatePlayer(){
        screen();
        rows.notifyDataSetChanged();
        if(audio==null||audio.current()==null)return;
        if(openFromCard&&resumed){openFromCard=false;openPlayer();}
        Track t=audio.current();player.setVisibility(View.VISIBLE);
        ticker(mini,t.title);ticker(miniArtist,t.artist);thumb(miniCover,t);
        icon(toggle,audio.playing?Glyph.PAUSE:Glyph.PLAY,FG);
        if(full!=null&&full.isShowing()){
            loadCover(t);ticker(fullTitle,t.title);ticker(artist,t.artist);
            fullButton.setImageDrawable(new Glyph(audio.playing?Glyph.PAUSE:Glyph.PLAY,FG,dp(60)));
            fullButton.setContentDescription(audio.playing?"Pause":"Play");
            boolean fav=prefs.getStringSet("fav",Collections.emptySet()).contains(Songs.key(t));
            icon(like,Glyph.FAV,fav?PINK:FG);
            like.setContentDescription(fav?"Remove favourite":"Add favourite");
            modes();tick();
        }
    }
    void modes(){
        updateOptions();
        icon(shuffle,Glyph.SHUFFLE,audio.shuffle?PINK:FG);
    }
    void queue(){
        if(audio==null)return;
        List<Track> tracks=new ArrayList<>(audio.queue);int selected=audio.index;
        LinearLayout panel=box(false);Dialog d=page(panel,true);
        panel.setPadding(dp(16),dp(12),dp(16),dp(8));
        panel.addView(header("Play queue",d));
        panel.addView(item("Saved queues",Glyph.LIST,()->{d.dismiss();savedQueue(null);}));
        ListView q=new ListView(this);q.setDivider(null);fill(panel,q);
        q.setAdapter(new BaseAdapter(){
            public int getCount(){return tracks.size();}
            public Track getItem(int i){return tracks.get(i);}
            public long getItemId(int i){return i;}
            public View getView(int i,View old,ViewGroup parent){
                LinearLayout row=(LinearLayout)old;
                if(row==null){
                    row=box(true);row.setPadding(dp(8),dp(8),dp(8),dp(8));
                    ImageView tile=new ImageView(Library.this);round(tile,9);row.addView(tile,dp(46),dp(46));
                    LinearLayout info=box(false);info.addView(label("",16,FG));info.addView(label("",13,MUTED));fill(row,info);
                    row.addView(label("",13,MUTED));
                }
                Track t=getItem(i);thumb((ImageView)row.getChildAt(0),t);
                LinearLayout info=(LinearLayout)row.getChildAt(1);
                TextView name=(TextView)info.getChildAt(0);name.setText(t.title);name.setTextColor(i==selected?PINK:FG);
                ((TextView)info.getChildAt(1)).setText(t.artist);
                ((TextView)row.getChildAt(2)).setText(time(t.duration));
                row.setBackground(shape(i==selected?GLASS:0,16));return row;
            }
        });
        q.setOnItemClickListener((parent,v,i,id)->{d.dismiss();if(audio!=null)audio.select(tracks,i);});
        d.show();q.setSelection(Math.max(0,selected-1));
    }
    void openPlayer(){
        if(audio==null || audio.current()==null || (full!=null&&full.isShowing()))return;
        Diagnostics.action="Open player";
        LinearLayout l=box(false);l.setTag("player");full=page(l,true);
        boolean compact=getResources().getConfiguration().screenHeightDp<660;
        l.setPadding(dp(22),dp(4),dp(22),dp(8));
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);
        ViewGroup parent=(ViewGroup)l.getParent();parent.removeView(l);parent.addView(scroll,-1,-1);
        scroll.addView(l,-1,-2);
        LinearLayout head=box(true);head.addView(tool("Collapse",Glyph.DOWN,full::dismiss));
        TextView heading=label("Now playing",15,FG);heading.setTypeface(Typeface.create("sans-serif-medium",0));heading.setGravity(Gravity.CENTER);fill(head,heading);
        head.addView(tool("Focus playing song",Glyph.FOCUS,this::focusSong));l.addView(head);
        FrameLayout well=new FrameLayout(this);well.setMinimumHeight(dp(140));fill(l,well);
        FrameLayout square=coverFrame=new FrameLayout(this);
        square.setOutlineProvider(new ViewOutlineProvider(){
            @Override public void getOutline(View v,Outline o){o.setRoundRect(0,0,v.getWidth(),v.getHeight(),dp(22));}
        });
        square.setClipToOutline(true);
        cover=new ImageView(this);cover.setScaleType(ImageView.ScaleType.FIT_CENTER);
        square.addView(cover,-1,-1);
        well.addView(square,new FrameLayout.LayoutParams(1,1,Gravity.CENTER));
        well.addOnLayoutChangeListener((v,a,b,c,d,e,f,g,h)->{
            int size=Math.max(1,Math.min(c-a,d-b)-dp(12));
            if(square.getLayoutParams().width!=size)
                square.setLayoutParams(new FrameLayout.LayoutParams(size,size,Gravity.CENTER));
        });
        LinearLayout info=box(true);LinearLayout names=box(false);
        fullTitle=label("",22,FG);artist=label("",16,MUTED);fullTitle.setPadding(0,0,0,0);artist.setPadding(0,0,0,0);names.addView(fullTitle);names.addView(artist);fill(info,names);
        like=tool("Add favourite",Glyph.FAV,()->{
            Set<String> fav=new HashSet<>(prefs.getStringSet("fav",Collections.emptySet()));
            String id=Songs.key(audio.current());if(!fav.remove(id))fav.add(id);
            prefs.edit().putStringSet("fav",fav).apply();refresh();
        });info.addView(like);
        info.addView(tool("Player options",Glyph.MORE,()->playerMenu(info,audio.current())));
        l.addView(info);gap(l,2);
        bar=slider(0,x->{},true);bar.setContentDescription("Seek");
        bar.setProgressTintList(android.content.res.ColorStateList.valueOf(FG));
        bar.setThumbTintList(android.content.res.ColorStateList.valueOf(FG));
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar b,int p,boolean user){if(user)elapsed.setText(time(p));}
            public void onStartTrackingTouch(SeekBar b){}
            public void onStopTrackingTouch(SeekBar b){if(audio!=null)audio.seek(b.getProgress());}
        });
        l.addView(bar,-1,dp(30));LinearLayout times=box(true);
        elapsed=label("",12,MUTED);end=label("",12,MUTED);elapsed.setPadding(0,0,0,0);end.setPadding(0,0,0,0);fill(times,elapsed);times.addView(end);l.addView(times);
        LinearLayout controls=box(true);
        shuffle=tool("Shuffle",Glyph.SHUFFLE,()->{audio.shuffle=!audio.shuffle;audio.saveModes();modes();});

        controls.addView(shuffle,dp(40),dp(46));
        fill(controls,transport("Previous",Glyph.PREV,40,()->audio.step(-1,false)));
        fullButton=transport("Play",Glyph.PLAY,60,()->audio.toggle());
        controls.addView(fullButton,dp(76),dp(compact?68:82));
        fill(controls,transport("Next",Glyph.NEXT,40,()->audio.step(1,false)));
        controls.addView(tool("Play speed & pitch",Glyph.SORT,this::tempo),dp(42),dp(46));
        l.addView(controls);gap(l,compact?2:12);soundControls(l);
        full.setOnDismissListener(d->{
            timerText=null;bar.removeCallbacks(pulse);cover.setImageDrawable(null);artworkId=-1;artGeneration++;
        });full.show();updatePlayer();
    }
    int hit=-1;
    void find(){
        LinearLayout search=box(true);Dialog d=new Dialog(this,android.R.style.Theme_Material_NoActionBar);dialogs.add(d);
        search.setPadding(dp(12),dp(8),dp(6),dp(8));search.setBackground(shape(CARD,32));
        EditText field=new EditText(this);field.setSingleLine(true);field.setHint(groupsOpen()?"Find in this list":"Song or artist");
        field.setTextColor(FG);field.setHintTextColor(MUTED);field.setBackground(null);field.setPadding(dp(8),0,0,0);
        field.setCompoundDrawables(new Glyph(Glyph.FIND,MUTED,dp(18)),null,null,null);field.setCompoundDrawablePadding(dp(8));
        fill(search,field);
        TextView matches=label("",13,MUTED);search.addView(matches);
        Pick seek=step->{
            String query=field.getText().toString().trim().toLowerCase(Locale.ROOT);
            int target=-1,first=-1,count=0,index=0;
            if(!query.isEmpty())for(int i=0;i<rows.getCount();i++){
                String value=groupsOpen()?groups.get(i):visible.get(i).title+" "+visible.get(i).artist;
                if(!value.toLowerCase(Locale.ROOT).contains(query))continue;
                if(first<0)first=i;
                count++;
                if(target<0&&(step==0||i>hit)){target=i;index=count;}
            }
            if(target<0&&first>=0){target=first;index=1;}
            hit=target;matches.setText(query.isEmpty()?"":count==0?"0":index+" / "+count);
            rows.notifyDataSetChanged();
            if(hit>=0)list.setSelectionFromTop(hit,dp(6));
        };
        search.addView(tool("Next match",Glyph.DOWN,()->seek.accept(1)));
        search.addView(tool("Cancel",Glyph.CLOSE,d::dismiss));
        field.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int a,int b,int c){}
            public void onTextChanged(CharSequence s,int a,int b,int c){}
            public void afterTextChanged(android.text.Editable s){seek.accept(0);}
        });
        field.setOnEditorActionListener((v,i,e)->{d.dismiss();return true;});
        d.setContentView(search);Window w=d.getWindow();w.setWindowAnimations(0);w.setBackgroundDrawable(new ColorDrawable(0));
        w.setStatusBarColor(Color.TRANSPARENT);w.setGravity(Gravity.TOP);w.setDimAmount(0);w.setLayout(getResources().getDisplayMetrics().widthPixels-dp(24),-2);
        w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
        d.setCanceledOnTouchOutside(true);floats.setVisibility(View.GONE);
        d.setOnDismissListener(x->{hit=-1;floats.setVisibility(groupsOpen()||visible.isEmpty()?View.GONE:View.VISIBLE);rows.notifyDataSetChanged();});
        field.requestFocus();d.show();
    }
    void confirm(String title,String message,String positive,Runnable run){
        LinearLayout b=box(false);Dialog d=sheet(title,b);note(b,message);
        LinearLayout buttons=box(true);fill(buttons,button("Cancel",16,d::dismiss));
        fill(buttons,button(positive,16,()->{d.dismiss();run.run();}));b.addView(buttons);d.show();
    }
    void details(Track t){
        if(t==null)return;
        LinearLayout b=box(false);Dialog d=sheet("Song info",b);
        for(String[] pair:new String[][]{{"Title",t.title},{"Artist",t.artist},{"Album",t.albumName},{"Duration",time(t.duration)},{"Format",t.mime},{"File",t.fileName},{"Folder",t.folder}}){
            b.addView(label(pair[0],13,MUTED));TextView field=label(pair[1],16,FG);field.setSingleLine(false);b.addView(field);gap(b,7);
        }d.show();
    }
    void action(LinearLayout b,Dialog d,String name,int glyph,Runnable click){
        TextView v=button(name,14,()->{d.dismiss();click.run();});v.setGravity(Gravity.CENTER_VERTICAL);v.setMinHeight(dp(48));
        boolean danger=name.startsWith("Delete");int tint=danger?0xffeb4052:FG;
        v.setSingleLine(false);v.setTextColor(tint);v.setCompoundDrawables(new Glyph(glyph,tint,dp(20)),null,null,null);v.setCompoundDrawablePadding(dp(10));
        if(b.getChildCount()>0){
            View divider=new View(this);divider.setBackgroundColor(SOFT);
            LinearLayout.LayoutParams rule=new LinearLayout.LayoutParams(-1,1);rule.leftMargin=dp(38);b.addView(divider,rule);
        }
        b.addView(v);
    }
    void playerMenu(View anchor,Track track){
        if(track==null)return;
        Dialog d=new Dialog(this,android.R.style.Theme_Material_NoActionBar);dialogs.add(d);
        LinearLayout b=box(false);b.setBackground(shape(CARD,20));b.setPadding(dp(7),dp(6),dp(7),dp(6));
        ScrollView scroll=new ScrollView(this);scroll.addView(b);d.setContentView(scroll);
        Window w=d.getWindow();w.setBackgroundDrawable(new ColorDrawable(0));w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);w.setDimAmount(.24f);
        w.setWindowAnimations(0);w.setGravity(Gravity.TOP|Gravity.END);
        WindowManager.LayoutParams lp=w.getAttributes();lp.x=dp(15);int[] pos=new int[2];anchor.getLocationOnScreen(pos);
        lp.y=Math.max(dp(52),pos[1]-dp(255));w.setAttributes(lp);
        w.setLayout(Math.min(dp(232),getResources().getDisplayMetrics().widthPixels-dp(32)),-2);
        d.setCanceledOnTouchOutside(true);
        action(b,d,"Play speed & pitch",Glyph.SORT,this::tempo);
        action(b,d,"Playback controls",Glyph.SORT,this::controls);
        action(b,d,"Song transitions",Glyph.SHUFFLE,this::transitions);
        action(b,d,"Stop playback",Glyph.STOP,()->{if(audio!=null)audio.stopAudio();if(full!=null)full.dismiss();});
        action(b,d,"Set as ringtone",Glyph.BELL,()->ringtone(track));
        action(b,d,"Edit tags",Glyph.EDIT,()->editTags(track));
        action(b,d,"Move to a folder",Glyph.FOLDER,()->move(track));
        action(b,d,"Delete song",Glyph.TRASH,()->delete(track));d.show();
    }
    void options(Track t){
        if(t==null)return;
        LinearLayout b=box(false);Dialog d=sheet(t.title,b);
        LinearLayout h=box(true);ImageView art=new ImageView(this);round(art,9);thumb(art,t);h.addView(art,dp(40),dp(40));
        fill(h,label(t.artist,14,MUTED));String key=Songs.key(t);
        Set<String> fav=new HashSet<>(prefs.getStringSet("fav",Collections.emptySet()));
        boolean liked=fav.contains(key);
        TextView heart=tool(liked?"Remove favourite":"Add favourite",Glyph.FAV,()->{
            if(!fav.remove(key))fav.add(key);
            prefs.edit().putStringSet("fav",fav).apply();refresh();d.dismiss();
        });
        icon(heart,Glyph.FAV,liked?PINK:FG);h.addView(heart);b.addView(h);
        action(b,d,"Song info",Glyph.INFO,()->details(t));
        action(b,d,"Play after current song",Glyph.NEXT,()->enqueue(t,true));
        action(b,d,"Add to currently playing queue",Glyph.LIST,()->enqueue(t,false));
        action(b,d,"Add to a queue",Glyph.LIST,()->savedQueue(t));
        action(b,d,"Add to playlists",Glyph.SONG,()->playlists(key));
        action(b,d,"Edit tags",Glyph.EDIT,()->editTags(t));
        action(b,d,"Move to a folder",Glyph.FOLDER,()->move(t));
        action(b,d,"Share",Glyph.SHARE,()->{
            Intent i=new Intent(Intent.ACTION_SEND).setType(t.mime==null?"audio/*":t.mime).putExtra(Intent.EXTRA_STREAM,t.uri());
            i.setClipData(ClipData.newUri(getContentResolver(),t.title,t.uri()));i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            launch(Intent.createChooser(i,"Share song"));
        });
        if(playlist!=null)action(b,d,"Remove from playlist",Glyph.LIST,()->editList(playlist,key,false));
        action(b,d,"Delete permanently",Glyph.TRASH,()->delete(t));d.show();
    }
    void enqueue(Track t,boolean next){
        if(audio==null)return;
        if(audio.current()==null){audio.select(Collections.singletonList(t),0);return;}
        audio.queue=new ArrayList<>(audio.queue);audio.queue.add(next?audio.index+1:audio.queue.size(),t);
        if(next)audio.shuffle=false;
        audio.saveQueue();audio.saveModes();
        toast(next?"Playing next":"Added to queue");
    }
    void savedQueue(Track t){
        List<String> names=new ArrayList<>();for(String k:prefs.getAll().keySet())if(k.startsWith("queue:"))names.add(k.substring(6));
        Collections.sort(names);
        if(t!=null)names.add(0,"New queue");
        if(names.isEmpty()){toast("Use a song’s three dots to save a queue");return;}
        choose(t==null?"Saved queues":"Add to a queue",names.toArray(new String[0]),i->{
            if(t==null){
                List<Track> tracks=new ArrayList<>();
                for(String id:prefs.getString("queue:"+names.get(i),"").split(","))if(lookup.containsKey(id))tracks.add(lookup.get(id));
                if(!tracks.isEmpty()&&audio!=null)audio.select(tracks,0);else toast("No available tracks");return;
            }
            if(i==0)input("Queue name",name->appendQueue(name,t));else appendQueue(names.get(i),t);
        });
    }
    void appendQueue(String name,Track t){
        String k="queue:"+name,old=prefs.getString(k,"");prefs.edit().putString(k,old.isEmpty()?Songs.key(t):old+","+t.id).apply();toast("Added to "+name);
    }
    void editTags(Track t){
        LinearLayout b=box(false);Dialog d=sheet("Edit tags",b);
        note(b,"Changes are saved in Lunera Lite only. Original audio files stay unchanged.");
        EditText[] fields=new EditText[3];String[] keys={"Title","Artist","Album"};
        for(int i=0;i<3;i++){
            b.addView(label(keys[i],13,MUTED));EditText field=new EditText(this);fields[i]=field;
            field.setSingleLine(true);field.setTextColor(FG);field.setText(new String[]{t.title,t.artist,t.albumName}[i]);b.addView(field);
        }
        b.addView(button("Save",16,()->{
            if(fields[0].getText().toString().trim().isEmpty()){toast("Enter a title");return;}
            SharedPreferences.Editor ed=prefs.edit();for(int i=0;i<3;i++)ed.putString(keys[i]+":"+t.id,fields[i].getText().toString().trim());
            ed.apply();readTags(t);if(audio!=null)for(Track q:audio.queue)if(t.id==q.id)readTags(q);
            refresh();d.dismiss();
        }));d.show();
    }
    void readTags(Track t){
        t.title=prefs.getString("Title:"+t.id,t.title);t.artist=prefs.getString("Artist:"+t.id,t.artist);
        t.albumName=prefs.getString("Album:"+t.id,t.albumName);
    }
    Runnable pendingWrite;
    void writable(Runnable action){
        if(Build.VERSION.SDK_INT<=28&&checkSelfPermission("android.permission.WRITE_EXTERNAL_STORAGE")!=PackageManager.PERMISSION_GRANTED){
            pendingWrite=action;requestPermissions(new String[]{"android.permission.WRITE_EXTERNAL_STORAGE"},55);
        }else action.run();
    }
    void ringtone(Track t){
        confirm("Set as ringtone","Use the full track “"+t.title+"” as the phone ringtone?","Set ringtone",()->{
            if(!android.provider.Settings.System.canWrite(this)){
                toast("Allow system settings access, then choose the song again");
                launch(new Intent(android.provider.Settings.ACTION_MANAGE_WRITE_SETTINGS,android.net.Uri.parse("package:"+getPackageName())));return;
            }
            try{
                android.media.RingtoneManager.setActualDefaultRingtoneUri(this,android.media.RingtoneManager.TYPE_RINGTONE,t.uri());
                toast("Ringtone requested");
            }catch(RuntimeException e){toast("This phone cannot use that file as a ringtone");}
        });
    }
    boolean matchesFile(Track t){
        if(t.fileName==null||!new File(t.fileName).getName().equals(t.fileName))return false;
        boolean modern=Build.VERSION.SDK_INT>=29;
        String column=modern?"relative_path":"_data";
        String expected=modern?t.folder:new File(t.folder,t.fileName).getAbsolutePath();
        try(android.database.Cursor c=getContentResolver().query(t.uri(),new String[]{column,"_display_name"},null,null,null)){
            return c!=null&&c.moveToFirst()&&expected.equals(c.getString(0))&&t.fileName.equals(c.getString(1));
        }
    }
    void delete(Track t){
        confirm("Delete song?","Permanently delete “"+t.fileName+"” from device storage? This cannot be undone.","Delete",()->writable(()->{
            if(Build.VERSION.SDK_INT>=30){
                try{deletingId=t.id;startIntentSenderForResult(ModernFiles.delete(getContentResolver(),t.uri()),56,null,0,0,0);}
                catch(Exception e){toast("Unable to request deletion");}return;
            }
            worker.execute(()->{
                try{
                    if(!matchesFile(t)||getContentResolver().delete(t.uri(),null,null)!=1)throw new IllegalStateException();
                    runOnUiThread(()->removed(t.id));
                }catch(RuntimeException e){runOnUiThread(()->toast("Android denied deletion. File unchanged."));}
            });
        }));
    }
    static final class ModernFiles {
        static IntentSender delete(ContentResolver resolver,android.net.Uri uri){
            return android.provider.MediaStore.createDeleteRequest(resolver,Collections.singletonList(uri)).getIntentSender();
        }
    }
    void removed(long id){
        if(audio!=null&&audio.current()!=null&&audio.current().id==id){audio.stopAudio();audio.queue=Collections.emptyList();audio.index=0;audio.saveQueue();player.setVisibility(View.GONE);if(full!=null)full.dismiss();}
        else if(audio!=null&&audio.current()!=null){
            List<Track> kept=new ArrayList<>();
            int at=0;
            for(int i=0;i<audio.queue.size();i++){
                Track item=audio.queue.get(i);
                if(i==audio.index)at=kept.size();
                if(item.id!=id)kept.add(item);
            }
            audio.index=at;audio.queue=kept;audio.saveQueue();
        }
        if(!isDestroyed())scan();
    }
    long deletingId;
    void move(Track t){
        TreeSet<String> folders=new TreeSet<>(totals.keySet());folders.remove(t.folder);
        if(folders.isEmpty()){toast("No other music folder available");return;}
        String[] destinations=folders.toArray(new String[0]);
        choose("Move to a folder",destinations,i->{
            String dest=destinations[i];
            confirm("Move to a folder","Move “"+t.fileName+"” to "+dest+"?","Move",()->writable(()->worker.execute(()->{
                try{
                    if(!matchesFile(t))throw new java.io.IOException();
                    ContentValues values=new ContentValues();
                    if(Build.VERSION.SDK_INT>=29){
                        values.put("relative_path",dest);
                        if(getContentResolver().update(t.uri(),values,null,null)!=1)throw new java.io.IOException();
                    }else{
                        File from=new File(t.folder,t.fileName),to=new File(dest,t.fileName);
                        if(!from.isFile()||!new File(dest).isDirectory()||to.exists()||!from.renameTo(to))throw new java.io.IOException();
                        try{
                            values.put("_data",to.getAbsolutePath());
                            if(getContentResolver().update(t.uri(),values,null,null)!=1)throw new java.io.IOException();
                        }catch(Exception e){
                            if(!to.renameTo(from))android.media.MediaScannerConnection.scanFile(this,new String[]{to.getAbsolutePath()},null,null);
                            throw e;
                        }
                    }
                    runOnUiThread(()->{if(!isDestroyed())scan();toast("Moved to "+shortPath(dest));});
                }catch(Exception e){runOnUiThread(()->toast("Could not move. Check folder access and file name."));}
            })));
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
    void focusSong(){
        Track t=audio==null?null:audio.current();
        if(t==null)t=lookup.get(Long.toString(prefs.getLong("last",-1)));
        if(t==null){toast("Choose a song first");return;}
        if(full!=null&&full.isShowing())full.dismiss();
        int i=indexOf(t.id);
        if(i<0){
            if(prefs.getStringSet("excluded",Collections.emptySet()).contains(t.folder)){
                folder=t.folder;showTab(1);
            }else showTab(0);
            i=indexOf(t.id);
        }
        if(i<0){toast("Track is unavailable. Rescan your music.");return;}
        final int target=i;
        list.post(()->list.setSelectionFromTop(target,Math.max(0,(list.getHeight()-dp(60))/2)));
    }
    int indexOf(long id){for(int i=0;i<visible.size();i++)if(visible.get(i).id==id)return i;return -1;}
    void playRandom(){
        if(visible.isEmpty() || audio==null){toast("Select a list with songs");return;}
        audio.shuffle=true;
        audio.select(visible,audio.random.nextInt(visible.size()));
    }
    void order(){
        choose("Sort by",new String[]{"Title","Artist","Duration","Recently added"},i->{
            prefs.edit().putInt("sort"+tab,i).apply();refresh();list.setSelection(0);
        });
    }
    void arrange(){
        if(groupsOpen())return;
        int which=prefs.getInt("sort"+tab,tab==0||tab==1?0:-1);
        if(which<0)return;
        Collections.sort(visible,(a,b)->{
            if(which==1)return a.artist.compareToIgnoreCase(b.artist);
            if(which==2)return Integer.compare(a.duration,b.duration);
            if(which==3)return Long.compare(b.id,a.id);
            return a.title.compareToIgnoreCase(b.title);
        });
    }
    int blend(int color){return Color.rgb(64+Color.red(color)*3/4,64+Color.green(color)*3/4,64+Color.blue(color)*3/4);}
    void settingsRow(LinearLayout group,String name,int glyph,int color,Runnable action){
        if(group.getChildCount()>0){
            View line=new View(this);line.setBackgroundColor(SOFT);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,1);lp.leftMargin=dp(58);group.addView(line,lp);
        }
        LinearLayout row=box(true);row.setPadding(dp(14),dp(10),dp(14),dp(10));row.setMinimumHeight(dp(52));
        ImageView icon=new ImageView(this);icon.setBackground(shape((color&0xffffff)|0x26000000,10));icon.setPadding(dp(6),dp(6),dp(6),dp(6));
        icon.setImageDrawable(new Glyph(glyph,color==GRAY?FG:light?color:blend(color),dp(18)));row.addView(icon,dp(30),dp(30));
        TextView text=label(name,16,FG);text.setSingleLine(false);text.setPadding(dp(14),0,dp(8),0);fill(row,text);
        ImageView arrow=new ImageView(this);arrow.setImageDrawable(new Glyph(Glyph.RIGHT,MUTED,dp(16)));
        row.addView(arrow,dp(16),dp(16));row.setOnClickListener(v->{Diagnostics.action=name;action.run();});
        group.addView(row);
    }
    LinearLayout group(LinearLayout page){
        gap(page,12);LinearLayout v=box(false);v.setBackground(shape(CARD,18));page.addView(v);return v;
    }
    TextView confirm(String title,Runnable action){
        TextView t=button(title,15,action);
        t.setBackground(shape(PINK,24));t.setTextColor(INK);t.setMinWidth(dp(82));return t;
    }
    void timer(){
        Playback service=audio;
        if(service==null){toast("Player is starting");return;}
        Dialog d=new Dialog(this,android.R.style.Theme_Material_NoActionBar);
        dialogs.add(d);
        Window w=d.getWindow();w.setBackgroundDrawable(new ColorDrawable(0));
        w.setWindowAnimations(0);w.setGravity(Gravity.CENTER);
        w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);w.setDimAmount(.42f);
        LinearLayout b=box(false);b.setBackground(shape(CARD,24));b.setPadding(dp(16),dp(18),dp(16),dp(20));
        ScrollView scroll=new ScrollView(this);scroll.addView(b);d.setContentView(scroll);
        w.setLayout(Math.min(dp(400),getResources().getDisplayMetrics().widthPixels-dp(20)),-2);
        d.setCanceledOnTouchOutside(true);
        b.addView(label("Sleep timer",22,FG));
        TextView state=label("",14,MUTED);state.setMinHeight(dp(42));b.addView(state);
        int[] minutes={service.timerMinutes};boolean[] finish={service.finishSong};
        TextView duration=label(minutes[0]+" minutes",16,FG);
        duration.setMinHeight(dp(48));duration.setCompoundDrawablePadding(dp(12));
        duration.setCompoundDrawables(new Glyph(Glyph.RADIO,PINK,dp(22)),null,null,null);b.addView(duration);
        SeekBar scale=slider(0,n->{minutes[0]=(n+1)*5;duration.setText(minutes[0]+" minutes");});
        scale.setMax(23);scale.setProgress(minutes[0]/5-1);scale.setContentDescription("Timer minutes");b.addView(scale,-1,dp(48));
        TextView check=label("Finish the song after the timer",15,FG);check.setSingleLine(false);
        check.setMinHeight(dp(60));check.setCompoundDrawablePadding(dp(12));
        Runnable mark=()->{
            check.setCompoundDrawables(new Glyph(finish[0]?Glyph.CHECKED:Glyph.EMPTY,finish[0]?PINK:MUTED,dp(22)),null,null,null);
            check.setContentDescription(check.getText()+(finish[0]?", on":", off"));
        };
        check.setOnClickListener(v->{finish[0]=!finish[0];mark.run();});mark.run();b.addView(check);
        TextView off=button("Turn off",15,()->{service.timer(0,false);d.dismiss();});
        b.addView(off);
        LinearLayout actions=box(true);actions.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
        actions.addView(button("Cancel",15,d::dismiss),dp(92),dp(48));
        actions.addView(confirm("OK",()->{service.timer(minutes[0],finish[0]);d.dismiss();}));b.addView(actions);
        Runnable tick=new Runnable(){public void run(){
            long left=service.timerUntil-SystemClock.elapsedRealtime();
            state.setText(service.afterTrack?"Finishing current song":left>0?time((int)left+999)+" remaining":"Timer off");
            off.setVisibility(service.afterTrack||left>0?View.VISIBLE:View.GONE);
            if(left>0)state.postDelayed(this,1100);
        }};
        d.setOnDismissListener(x->state.removeCallbacks(tick));d.show();tick.run();
    }
    Dialog settings;
    long opened;
    final int PURPLE=0xffaf52de,BLUE=0xff3478f6,RED=0xffff375f,GRAY=0xff8e8e93,ORANGE=0xffff9500;
    final class Page {
        final LinearLayout host=box(false),body=box(false);
        final Dialog dialog=page(host,true);
        final ScrollView sc=new ScrollView(Library.this);
        Page(String title){
            host.setGravity(Gravity.TOP);host.setPadding(dp(16),dp(8),dp(16),dp(8));
            LinearLayout h=box(true);h.setBackground(shape(CARD,18));
            h.addView(tool("Back",Glyph.BACK,dialog::dismiss));
            TextView name=label(title,title.length()>19?18:21,FG);
            name.setTypeface(Typeface.DEFAULT_BOLD);name.setSingleLine(false);name.setMaxLines(2);
            name.setMinHeight(dp(54));fill(h,name);host.addView(h);
            sc.setVerticalScrollBarEnabled(false);sc.setOverScrollMode(View.OVER_SCROLL_NEVER);sc.addView(body);fill(host,sc);
            gap(body,2);
        }
        LinearLayout block(){return group(body);}
        void show(){gap(body,16);dialog.show();}
    }
    void note(LinearLayout target,String text){
        TextView t=label(text,14,MUTED);t.setSingleLine(false);t.setLineSpacing(dp(2),1);t.setPadding(dp(12),dp(9),dp(12),dp(9));target.addView(t);
    }
    void pageSwitch(LinearLayout block,String title,String key,boolean initial,Runnable callback){
        LinearLayout line=box(true);line.setMinimumHeight(dp(54));line.setPadding(dp(6),0,dp(14),0);
        TextView name=label(title,16,FG);name.setSingleLine(false);fill(line,name);
        ImageView state=new ImageView(this);line.addView(state,dp(48),dp(28));
        Runnable draw=()->{
            boolean enabled=prefs.getBoolean(key,initial);state.setContentDescription(title+(enabled?", on":", off"));
            state.setBackground(shape(enabled?PINK:SOFT,16));
            GradientDrawable knob=shape(Color.WHITE,13);knob.setSize(dp(24),dp(24));
            state.setImageDrawable(knob);state.setScaleType(ImageView.ScaleType.CENTER);
            state.setPadding(enabled?dp(22):dp(2),0,enabled?dp(2):dp(22),0);
        };draw.run();
        line.setOnClickListener(v->{prefs.edit().putBoolean(key,!prefs.getBoolean(key,initial)).apply();draw.run();callback.run();});
        block.addView(line);
    }
    @Override protected void onNewIntent(Intent i){super.onNewIntent(i);if("lite.UPDATE".equals(i.getAction()))software();else if("lite.PLAYER".equals(i.getAction())){openFromCard=true;updatePlayer();}}
    TextView heading(LinearLayout parent,String text){
        TextView v=label(text,17,FG);v.setTypeface(Typeface.DEFAULT_BOLD);
        v.setPadding(dp(13),dp(12),dp(12),dp(4));parent.addView(v);return v;
    }
    void identity(Page p){
        LinearLayout b=p.block(),row=box(true);row.setPadding(dp(14),dp(14),dp(10),dp(14));
        ImageView moon=new ImageView(this);moon.setImageResource(R.drawable.moon);row.addView(moon,dp(52),dp(52));
        LinearLayout titles=box(false);heading(titles,"Lunera Lite").setPadding(dp(12),0,0,0);
        TextView version=label("1.0.0   ·   Build "+Updates.BUILD+"   ·   Stable",13,MUTED);
        version.setPadding(dp(12),dp(4),0,0);titles.addView(version);fill(row,titles);b.addView(row);
    }
    void news(){
        Page p=new Page("What’s new");identity(p);
        LinearLayout b=p.block();heading(b,"Audio devices");
        note(b,"View the connected output and volume together. Tap the percentage for the slider, or use the pencil to change the device icon and name.");
        b=p.block();heading(b,"Playback notification");
        note(b,"Album artwork, a Lunera fallback and clearer controls. Tap the song to return to Now playing. Expand the card on Android 6 for the stop button.");p.show();
    }
    void software(){
        Page page=new Page("Software Update");identity(page);
        LinearLayout b=page.block();
        TextView result=label(prefs.getString("installFailure"+Updates.BUILD,"Check GitHub for a newer build"),14,MUTED);
        result.setSingleLine(false);result.setPadding(dp(14),0,dp(14),dp(12));
        settingsRow(b,"Check for updates",Glyph.UPDATE,BLUE,()->Updates.check(this,result));
        b.addView(result);
        settingsRow(b,"What’s new in this version",Glyph.LIST,PURPLE,this::news);
        b=page.block();
        pageSwitch(b,"Automatic checks","autoUpdates",true,()->Updates.schedule(this));
        pageSwitch(b,"Include pre-releases","preview",false,()->{});
        settingsRow(page.block(),"GitHub releases",Glyph.INFO,GRAY,()->launch(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse(Updates.RELEASES))));
        page.show();
    }
    void menu(){
        Page p=new Page("Settings");settings=p.dialog;
        Runnable showUpdates=this::software;
        settingsRow(p.block(),"Software Update",Glyph.UPDATE,BLUE,showUpdates);
        LinearLayout tools=p.block();
        settingsRow(tools,"Listening & app usage",Glyph.CLOCK,PURPLE,this::usage);
        settingsRow(tools,"Backup & restore",Glyph.SHARE,BLUE,this::backup);
        settingsRow(tools,"Notifications",Glyph.BELL,RED,this::notificationSettings);
        LinearLayout design=p.block();
        settingsRow(design,"Appearance",Glyph.IMAGE,PURPLE,this::appearance);

        settingsRow(design,"Library",Glyph.SONG,ORANGE,this::librarySettings);
        settingsRow(p.block(),"About Lunera",Glyph.INFO,GRAY,this::about);
        EditText search=new EditText(this);search.setHint("Search");search.setSingleLine(true);
        search.setCompoundDrawables(new Glyph(Glyph.FIND,MUTED,dp(19)),null,null,null);
        search.setCompoundDrawablePadding(dp(9));search.setTextColor(FG);search.setHintTextColor(MUTED);
        search.setPadding(dp(16),dp(9),dp(16),dp(9));search.setTextSize(16);glass(search,24);
        LinearLayout matches=box(false);p.body.addView(matches);p.host.addView(search,-1,dp(46));
        search.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int a,int b,int c){}
            public void onTextChanged(CharSequence s,int a,int b,int c){}
            public void afterTextChanged(android.text.Editable value){
                String query=value.toString().trim().toLowerCase(Locale.ROOT);
                for(int i=1;i<p.body.indexOfChild(matches);i++)p.body.getChildAt(i).setVisibility(query.isEmpty()?View.VISIBLE:View.GONE);
                matches.removeAllViews();p.sc.scrollTo(0,0);if(query.isEmpty())return;
                String[] names={"Software Update","Listening & app usage","Backup & restore","Notifications","Appearance","Library","About Lunera","Themes & colors","Custom image background","Accent color","Player design","Music folders","Folders in All Songs","Last crash report"};
                Runnable[] actions={showUpdates,Library.this::usage,Library.this::backup,Library.this::notificationSettings,Library.this::appearance,Library.this::librarySettings,Library.this::about,Library.this::themes,Library.this::backgroundOptions,Library.this::themes,Library.this::design,Library.this::folders,Library.this::includeFolders,Library.this::report};
                for(int i=0;i<names.length;i++)if(names[i].toLowerCase(Locale.ROOT).contains(query))matches.addView(item(names[i],Glyph.FIND,actions[i]));
                if(matches.getChildCount()==0)note(matches,"No settings found");
            }
        });
        p.host.setFocusableInTouchMode(true);p.host.requestFocus();p.dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN|WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);p.show();
    }
    void appearance(){
        Page p=new Page("Appearance");note(p.body,"Theme & colors");LinearLayout b=p.block();
        settingsRow(b,"Themes & colors",Glyph.IMAGE,PURPLE,this::themes);

        settingsRow(b,"Player design",Glyph.PLAY,RED,this::design);
        settingsRow(p.block(),"Custom image background",Glyph.IMAGE,PURPLE,()->{p.dialog.dismiss();backgroundOptions();});
        p.show();
    }
    void themes(){
        Page p=new Page("Themes & colors");LinearLayout b=p.block();
        for(String mode:new String[]{"Light","Dark","System"}){
            settingsRow(b,mode,mode.equals(prefs.getString("theme",light?"Light":"Dark"))?Glyph.CHECK:Glyph.MOON,PURPLE,()->{
                prefs.edit().putString("theme",mode).apply();p.dialog.dismiss();recreate();
            });
        }
        note(p.body,"Accent color");
        LinearLayout accents=box(true);p.body.addView(accents);
        for(int c:new int[]{0xffe63360,0xff8356cd,0xff2879cf,0xff13885d,0xffcc6715}){
            TextView swatch=button("",14,()->{prefs.edit().putInt("accent",c).apply();recreate();});
            swatch.setContentDescription("Accent "+Integer.toHexString(c));swatch.setBackground(shape(c,26));fill(accents,swatch);
        }
        settingsRow(p.block(),"Custom image background",Glyph.IMAGE,PURPLE,()->{p.dialog.dismiss();backgroundOptions();});
        p.show();
    }
    void design(){
        Page p=new Page("Player design");LinearLayout b=p.block();

        pageSwitch(b,"Show player options","showOptions",true,()->{});
        note(p.body,"Changes apply the next time you open Now Playing.");p.show();
    }
    void controls(){
        Page p=new Page("Playback controls");
        note(p.body,"Playback");LinearLayout b=p.block();
        pageSwitch(b,"Remember last queue","rememberQueue",true,()->{if(audio!=null)audio.saveQueue();});
        pageSwitch(b,"Remember shuffle and repeat","rememberModes",true,()->{if(audio!=null)audio.saveModes();});
        note(p.body,"Audio");b=p.block();
        pageSwitch(b,"Pause when muted","pauseMuted",false,()->{if(audio!=null&&prefs.getBoolean("pauseMuted",false)&&level()==0&&audio.playing)audio.pause(false);});
        pageSwitch(b,"Keep screen on","screen",false,this::screen);
        pageSwitch(b,"Pause when unplugged","unplug",true,()->{});
        pageSwitch(b,"Remember position","resume",true,()->{});
        settingsRow(p.block(),"Audio output",Glyph.AIR,BLUE,this::output);p.show();
    }
    void transitions(){
        Page p=new Page("Song transitions");
        pageSwitch(p.block(),"Stop after each song","stopEach",false,()->{});
        note(p.body,"With this off, playback follows the current queue, shuffle and repeat settings.");p.show();
    }
    void librarySettings(){
        Page p=new Page("Library");LinearLayout b=p.block();
        settingsRow(b,"Music folders",Glyph.SONG,ORANGE,this::folders);
        settingsRow(b,"Folders in All Songs",Glyph.FOLDER,ORANGE,this::includeFolders);
        settingsRow(p.block(),"Rescan music",Glyph.UPDATE,BLUE,()->{missing.clear();thumbs.evictAll();access();p.dialog.dismiss();settings.dismiss();});p.show();
    }
    void folders(){
        Page p=new Page("Music folders");note(p.body,"Choose the folders available in your library.");
        LinearLayout b=p.block();Set<String> hidden=new HashSet<>(prefs.getStringSet("hiddenFolders",Collections.emptySet()));
        Set<String> available=new TreeSet<>();for(Track t:allTracks)available.add(t.folder);
        Set<String> selected=prefs.getStringSet("chosen",Collections.emptySet());
        if(selected!=null)for(String path:available)if(!selected.contains(path))hidden.add(path);
        for(String path:available){
            TextView row=item(shortPath(path),Glyph.FOLDER,()->{});
            Runnable draw=()->row.setCompoundDrawables(new Glyph(Glyph.FOLDER,ORANGE,dp(22)),null,hidden.contains(path)?null:new Glyph(Glyph.CHECK,PINK,dp(20)),null);
            draw.run();row.setOnClickListener(v->{if(!hidden.remove(path))hidden.add(path);draw.run();});b.addView(row);
        }
        p.host.addView(button("Apply",17,()->{Set<String> keep=new HashSet<>(available);keep.removeAll(hidden);
            if(keep.isEmpty()){toast("Choose a music folder");return;}
            prefs.edit().putStringSet("chosen",keep).remove("hiddenFolders").apply();applyLibrary();p.dialog.dismiss();}));p.show();
    }
    void applyLibrary(){
        Set<String> hidden=prefs.getStringSet("hiddenFolders",Collections.emptySet());
        Set<String> chosen=prefs.getStringSet("chosen",null);
        songs=new ArrayList<>();lookup.clear();totals.clear();
        for(Track t:allTracks){
            if(hidden.contains(t.folder) || chosen==null || !chosen.contains(t.folder))continue;
            songs.add(t);lookup.put(Songs.key(t),t);
            Integer n=totals.get(t.folder);totals.put(t.folder,n==null?1:n+1);
        }
        if(audio!=null)audio.restore(songs);
        refresh();
    }
    List<Track> allTracks=Collections.emptyList();
    void about(){
        Page p=new Page("About Lunera");identity(p);
        LinearLayout card=p.block();heading(card,"Grimmoir Organization");
        note(card,"An offline music player for Android 6 and later. Music and listening history stay on your phone. Lite uses GitHub to check for updates.");
        settingsRow(card,"Software Update",Glyph.UPDATE,BLUE,this::software);
        LinearLayout links=p.block();
        settingsRow(links,"Source code",Glyph.INFO,BLUE,()->launch(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse("https://github.com/Grimmoir-Organization/Lunera-Lite"))));
        settingsRow(links,"GNU GPL v3",Glyph.LIST,PURPLE,()->launch(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse("https://github.com/Grimmoir-Organization/Lunera-Lite/blob/main/LICENSE"))));
        settingsRow(links,"Last crash report",Glyph.BELL,RED,this::report);p.show();
    }
    void notificationSettings(){
        Page p=new Page("Notifications");
        settingsRow(p.block(),"Playback notifications",Glyph.BELL,RED,()->{
            Intent i=Build.VERSION.SDK_INT>=26?new Intent("android.settings.APP_NOTIFICATION_SETTINGS").putExtra("android.provider.extra.APP_PACKAGE",getPackageName()):new Intent("android.settings.APPLICATION_DETAILS_SETTINGS",android.net.Uri.parse("package:"+getPackageName()));
            launch(i);
        });note(p.body,"Android manages playback and lock screen notifications.");p.show();
    }
    void launch(Intent i){try{startActivity(i);}catch(RuntimeException e){toast("No compatible app available");}}
    String span(long ms){return (ms/3600000)+" h  "+(ms/60000%60)+" min  "+(ms/1000%60)+" s";}
    void usage(){
        Page p=new Page("Listening & app usage");
        long[] week=new long[7];String[] days=new String[7];
        Calendar date=Calendar.getInstance();
        for(int i=6;i>=0;i--){
            week[i]=Listening.read(prefs,date);
            days[i]=date.getDisplayName(Calendar.DAY_OF_WEEK,Calendar.SHORT,Locale.getDefault());
            date.add(Calendar.DATE,-1);
        }
        if(audio!=null&&audio.startedAt!=0)Listening.split(prefs,null,SystemClock.elapsedRealtime()-audio.startedAt,week);
        LinearLayout b=p.block();heading(b,"Last 7 days");
        long total=0,max=1;for(long ms:week){total+=ms;max=Math.max(max,ms);}
        TextView stat=label(span(total),23,PINK);stat.setTypeface(Typeface.DEFAULT_BOLD);b.addView(stat);
        LinearLayout bars=box(true);bars.setPadding(dp(8),dp(10),dp(8),dp(8));b.addView(bars);
        TextView detail=label("Today   ·   "+span(week[6]),14,MUTED);detail.setMinHeight(dp(42));
        for(int i=0;i<7;i++){
            int index=i;
            LinearLayout col=box(false);col.setGravity(Gravity.CENTER);
            int h=dp(4)+(int)(dp(84)*week[i]/max);
            col.addView(new Space(this),1,dp(88)-h);
            View bar=new View(this);bar.setBackground(shape(week[i]==0?SOFT:i==6?PINK:BLUE,7));
            col.addView(bar,dp(17),h);
            TextView day=label(days[i],11,i==6?PINK:MUTED);day.setGravity(Gravity.CENTER);day.setPadding(0,dp(6),0,0);col.addView(day);
            col.setContentDescription(days[i]+" "+span(week[i]));
            col.setOnClickListener(v->detail.setText((index==6?"Today":days[index])+"   ·   "+span(week[index])));
            fill(bars,col);
        }
        b.addView(detail);b=p.block();heading(b,"All time");
        metric(b,"Listening",span(audio==null?prefs.getLong("listenMs",0):audio.listened()));
        metric(b,"App open",span(prefs.getLong("openMs",0)+(opened==0?0:SystemClock.elapsedRealtime()-opened)));
        b=p.block();heading(b,"Your library");
        metric(b,"Songs",String.valueOf(songs.size()));
        metric(b,"Favourites",String.valueOf(prefs.getStringSet("fav",Collections.emptySet()).size()));
        String history=prefs.getString("history","");
        metric(b,"Recently played",String.valueOf(history.isEmpty()?0:history.split(",").length));
        note(b,"Tap a bar for daily listening time. Daily records start with build 15 and stay on this device.");p.show();
    }
    void metric(LinearLayout b,String title,String value){
        LinearLayout row=box(true);row.setPadding(dp(6),0,dp(6),0);row.setMinimumHeight(dp(43));
        fill(row,label(title,14,MUTED));row.addView(label(value,15,FG));b.addView(row);
    }
    void backup(){
        Page p=new Page("Backup & restore");
        note(p.body,"Export playlists, saved queues, favourites and history for this music library. Restoring replaces these collections. Songs and images stay on the phone.");
        LinearLayout b=p.block();
        settingsRow(b,"Export backup",Glyph.SHARE,BLUE,()->document(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/json").putExtra(Intent.EXTRA_TITLE,"Lunera-Lite.json"),52));
        settingsRow(b,"Restore backup",Glyph.UPDATE,ORANGE,()->document(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*"),53));p.show();
    }
    void document(Intent i,int code){
        try{startActivityForResult(i.addCategory(Intent.CATEGORY_OPENABLE),code);}
        catch(RuntimeException e){toast("No document picker available");}
    }
    boolean collection(String k){return k.startsWith("list:")||k.startsWith("queue:")||k.equals("history")||k.equals("fav");}
    void transfer(android.net.Uri uri,int code){
        String key=lyricKey;
        worker.execute(()->{
            try{
                if(code==52){
                    org.json.JSONObject out=new org.json.JSONObject();out.put("format","LuneraLite-1");
                    for(String k:prefs.getAll().keySet())if(collection(k))out.put(k,k.equals("fav")?android.text.TextUtils.join(",",prefs.getStringSet(k,Collections.emptySet())):prefs.getString(k,""));
                    try(java.io.OutputStream os=getContentResolver().openOutputStream(uri,"wt")){os.write(out.toString().getBytes("UTF-8"));}
                    runOnUiThread(()->toast("Backup saved"));return;
                }
                java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();
                try(java.io.InputStream in=getContentResolver().openInputStream(uri)){
                    byte[] buf=new byte[4096];int n;
                    while((n=in.read(buf))!=-1){if(out.size()+n>(code==54?65536:1048576))throw new java.io.IOException();out.write(buf,0,n);}
                }
                String value=out.toString("UTF-8");
                if(code==54){
                    if(key==null||value.indexOf(0)>=0||value.trim().isEmpty())throw new java.io.IOException();
                    prefs.edit().putString(key,value).apply();
                    runOnUiThread(()->{if(!isDestroyed()&&audio!=null&&audio.current()!=null&&key.equals("lyrics:"+audio.current().id))lyrics();});return;
                }
                org.json.JSONObject json=new org.json.JSONObject(value);
                if(!"LuneraLite-1".equals(json.optString("format")))throw new java.io.IOException();
                Map<String,String> data=new HashMap<>();
                for(Iterator<String> it=json.keys();it.hasNext();){
                    String k=it.next();if(!collection(k))continue;
                    String ids=json.getString(k);
                    if(k.length()>256||!ids.matches("[0-9,]*"))throw new java.io.IOException();
                    data.put(k,ids);
                }
                runOnUiThread(()->{
                    if(isDestroyed())return;
                    confirm("Restore backup","Replace playlists, saved queues, history and favourites on this device?", "Restore",()->{
                        SharedPreferences.Editor ed=prefs.edit();for(String k:prefs.getAll().keySet())if(collection(k))ed.remove(k);
                        for(String k:data.keySet()){
                            if(k.equals("fav")){Set<String> ids=new HashSet<>(Arrays.asList(data.get(k).split(",")));ids.remove("");ed.putStringSet(k,ids);}
                            else ed.putString(k,data.get(k));
                        }ed.apply();refresh();toast("Backup restored");
                    });
                });
            }catch(Exception e){runOnUiThread(()->toast("Could not read or save this file"));}
        });
    }
    TextView timerText;
    int level(){return ((android.media.AudioManager)getSystemService(AUDIO_SERVICE)).getStreamVolume(android.media.AudioManager.STREAM_MUSIC);}
    TextView option(String name,int type,Runnable action){
        TextView v=button(name,11,action);v.setTextColor(FG);v.setPadding(0,dp(9),0,dp(6));
        v.setCompoundDrawablePadding(dp(8));v.setCompoundDrawables(null,new Glyph(type,FG,dp(22)),null,null);
        v.setContentDescription(name);return v;
    }
    void updateOptions(){
        if(timerText==null || audio==null)return;
        long remaining=audio.timerUntil-SystemClock.elapsedRealtime();
        timerText.setText(audio.afterTrack?"End of song":remaining>0?time((int)remaining):"Sleep timer");
        String r=new String[]{"Repeat off","Repeat all","Repeat one"}[audio.repeat];repeat.setText(r);
        repeat.setContentDescription(r);
        repeat.setCompoundDrawables(null,new Glyph(audio.repeat==2?Glyph.ONE:Glyph.REPEAT,audio.repeat==0?FG:PINK,dp(22)),null,null);
    }
    void soundControls(LinearLayout l){
        LinearLayout actions=box(true);
        timerText=option("Sleep timer",Glyph.MOON,this::timer);fill(actions,timerText);
        fill(actions,option("Details",Glyph.INFO,()->details(audio.current())));
        repeat=option("Repeat off",Glyph.REPEAT,()->{audio.repeat=(audio.repeat+1)%3;audio.saveModes();updateOptions();});
        fill(actions,repeat);fill(actions,option("Equalizer",Glyph.EQ,this::equalizer));
        if(prefs.getBoolean("showOptions",true))l.addView(actions);
        LinearLayout footer=box(true);
        fill(footer,transport("Lyrics",Glyph.QUOTE,22,this::lyrics));
        fill(footer,transport("Audio output",Glyph.AIR,23,this::output));
        fill(footer,transport("Queue",Glyph.LIST,22,this::queue));l.addView(footer);
        updateOptions();
    }
    void output(){new Devices(this).show();}
    void tempo(){
        if(audio==null)return;
        LinearLayout b=box(false);Dialog d=sheet("Play speed & pitch",b);
        int[] values={Math.round(100*prefs.getFloat("speed",1)),Math.round(100*prefs.getFloat("pitch",1))};
        SeekBar[] sliders=new SeekBar[2];
        for(int i=0;i<2;i++){
            int n=i;String name=i==0?"Speed":"Pitch";
            TextView title=label("",16,FG);b.addView(title);
            Runnable render=()->title.setText(String.format(Locale.ROOT,"%s     %.2f×",name,values[n]/100f));
            SeekBar s=slider(0,x->{values[n]=x+50;render.run();});
            sliders[i]=s;s.setContentDescription(name);s.setMax(150);s.setProgress(values[i]-50);
            b.addView(s,-1,dp(42));render.run();
        }
        LinearLayout buttons=box(true);fill(buttons,button("Reset",16,()->{
            for(int i=0;i<2;i++){values[i]=100;sliders[i].setProgress(50);((TextView)b.getChildAt(i*2)).setText((i==0?"Speed":"Pitch")+"     1.00×");}
        }));
        fill(buttons,button("Apply",16,()->{if(audio!=null)audio.tempo(values[0]/100f,values[1]/100f);d.dismiss();}));
        b.addView(buttons);d.show();
    }
    void equalizer(){
        if(audio==null||!audio.ready){toast("Play a song first");return;}
        if(!audio.attachEq()){
            LinearLayout body=box(false);Dialog d=sheet("Equalizer",body);
            note(body,"This audio driver has no adjustable bands. You can check the Android sound panel.");
            body.addView(item("Sound settings",Glyph.VOLUME,()->{d.dismiss();launch(new Intent(android.provider.Settings.ACTION_SOUND_SETTINGS));}));d.show();return;
        }
        try{new TonePanel(this,audio.eq);}
        catch(RuntimeException e){toast("Equalizer unavailable for this track");}
    }
    String lyricKey;
    TextView lyricView; Runnable lyricFollow;
    void lyrics(){
        if(audio==null||audio.current()==null)return;
        Track track=audio.current();lyricKey="lyrics:"+track.id;
        Page page=new Page("Lyrics");LinearLayout b=page.body;Dialog d=page.dialog;
        String value=prefs.getString(lyricKey,"");
        TextView song=label(track.title,18,FG);b.addView(song);
        note(b,track.artist);
        b.addView(item("Import LRC or TXT",Glyph.QUOTE,()->{
            d.dismiss();document(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*"),54);
        }));
        if(!value.isEmpty())b.addView(button("Remove lyrics",16,()->{prefs.edit().remove(lyricKey).apply();d.dismiss();}));
        LyricLines parsed=new LyricLines(value);
        TextView lines=label(value.isEmpty()?"Choose local lyrics for this song":parsed.text,22,parsed.offsets.isEmpty()?FG:MUTED);
        lines.setSingleLine(false);lines.setLineSpacing(dp(9),1);b.addView(lines);
        d.show();
        if(parsed.offsets.isEmpty())return;
        lines.setText(parsed.text,TextView.BufferType.SPANNABLE);
        android.text.Spannable text=(android.text.Spannable)lines.getText();
        android.text.style.ForegroundColorSpan accent=new android.text.style.ForegroundColorSpan(FG);
        long[] manual={0};
        page.sc.setOnTouchListener((v,event)->{manual[0]=SystemClock.uptimeMillis()+6000;return false;});
        Runnable follow=new Runnable(){
            int previous=-2;
            public void run(){
                if(!d.isShowing()||isDestroyed())return;
                if(audio==null||audio.current()==null||audio.current().id!=track.id){d.dismiss();return;}
                if(resumed&&lines.getLayout()!=null){
                    int offset=parsed.lineAt(audio.position());
                    if(offset!=previous){
                        text.removeSpan(accent);previous=offset;
                        if(offset>=0){
                            text.setSpan(accent,offset,parsed.text.indexOf('\n',offset),android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                            if(SystemClock.uptimeMillis()>manual[0]){
                                int y=lines.getLayout().getLineTop(lines.getLayout().getLineForOffset(offset));
                                page.sc.scrollTo(0,Math.max(0,lines.getTop()+y-page.sc.getHeight()/3));
                            }
                        }
                    }
                }
                if(resumed)lines.postDelayed(this,audio.playing?350:1000);
            }
        };
        lyricView=lines;lyricFollow=follow;
        d.setOnDismissListener(x->{lines.removeCallbacks(follow);if(lyricView==lines){lyricView=null;lyricFollow=null;}});
        lines.post(follow);
    }
    void backgroundOptions(){
        LinearLayout body=box(false);Dialog d=sheet("Appearance",body);
        body.addView(item("Custom image background",Glyph.IMAGE,()->{
            d.dismiss();
            Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE);
            try{startActivityForResult(intent,47);}catch(ActivityNotFoundException e){
                try{startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).setType("image/*"),47);}
                catch(ActivityNotFoundException unavailable){toast("No local image picker available");}
            }
        }));
        if(frame.source!=null){
            body.addView(item("Edit background",Glyph.SORT,()->{d.dismiss();editImage(new Backdrop.Crop(frame.source,prefs),false);}));
            body.addView(item("Reset background",Glyph.CLOSE,()->{
                d.dismiss();settings.dismiss();Backdrop.file(this).delete();
                frame=new Backdrop.Crop(null,null);wallpaper.crop=frame;wallpaper.invalidate();
            }));
        }
        d.show();
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request==57){if(result==RESULT_OK&&data!=null&&data.getData()!=null)saveBanner(bannerRequest,data.getData());return;}
        if(request==56&&result==RESULT_OK){removed(deletingId);return;}
        if(request>=52&&request<=54&&result==RESULT_OK&&data!=null&&data.getData()!=null){
            transfer(data.getData(),request);return;
        }
        if(request!=47||result!=RESULT_OK||data==null||data.getData()==null)return;
        android.net.Uri uri=data.getData();
        if(!"content".equals(uri.getScheme())&&!"file".equals(uri.getScheme())){toast("Choose a local image");return;}
        worker.execute(()->{
            try{
                Bitmap bmp=Backdrop.decode(this,uri);
                runOnUiThread(()->{if(!isDestroyed()&&!isFinishing())editImage(new Backdrop.Crop(bmp,null),true);});
            }catch(Exception|OutOfMemoryError e){runOnUiThread(()->toast("Cannot load that image. Try a smaller photo."));}
        });
    }
    SeekBar slider(int value,Pick changed){
        return slider(value,changed,false);
    }
    SeekBar slider(int value,Pick changed,boolean media){
        SeekBar v=new LuneraSlider(this,media?FG:PINK,media);v.setMax(100);v.setProgress(value);
        v.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar s,int p,boolean user){if(user)changed.accept(p);}
            public void onStartTrackingTouch(SeekBar s){}
            public void onStopTrackingTouch(SeekBar s){}
        });return v;
    }
    void adjustment(LinearLayout panel,String name,int value,Pick action){
        LinearLayout row=box(true);row.addView(label(name,14,FG),dp(82),dp(44));fill(row,slider(value,action));panel.addView(row);
    }
    void editImage(Backdrop.Crop crop,boolean fresh){
        Dialog d=new Dialog(this,android.R.style.Theme_Material_NoActionBar);dialogs.add(d);colors(d.getWindow());
        FrameLayout preview=new FrameLayout(this);preview.setFitsSystemWindows(true);
        Backdrop pic=new Backdrop(this,crop,light);pic.editable=true;preview.addView(pic);
        LinearLayout toolbar=box(true);toolbar.setBackground(shape(CARD,20));
        toolbar.setPadding(dp(4),dp(4),dp(4),dp(4));
        toolbar.addView(button("Cancel",15,d::dismiss));
        TextView caption=label("Wallpaper",17,FG);caption.setGravity(Gravity.CENTER);caption.setTypeface(Typeface.DEFAULT_BOLD);fill(toolbar,caption);
        TextView save=confirm("Apply",()->{});toolbar.addView(save);
        FrameLayout.LayoutParams head=new FrameLayout.LayoutParams(-1,-2,Gravity.TOP);
        head.setMargins(dp(10),dp(10),dp(10),0);preview.addView(toolbar,head);
        LinearLayout controls=box(false);controls.setBackground(shape(CARD,22));controls.setPadding(dp(12),dp(8),dp(12),dp(10));
        TextView hint=label("Pinch to zoom   ·   Drag to position",13,MUTED);hint.setGravity(Gravity.CENTER);controls.addView(hint);
        LinearLayout buttons=box(true);
        SeekBar zoom=slider(0,x->{crop.zoom=1+x/50f;pic.invalidate();});
        SeekBar dim=slider(crop.dim,x->{crop.dim=x;pic.invalidate();});dim.setMax(90);
        zoom.setContentDescription("Zoom");dim.setContentDescription("Dim");
        pic.onZoom=()->zoom.setProgress(Math.round((crop.zoom-1)*50));pic.onZoom.run();
        for(SeekBar slider:new SeekBar[]{zoom,dim}){
            LinearLayout row=box(true);row.addView(label(slider.getContentDescription().toString(),14,FG),dp(64),dp(40));fill(row,slider);controls.addView(row);
        }
        fill(buttons,option("Rotate",Glyph.ROTATE,()->{crop.turns=(crop.turns+1)%4;float x=crop.x;crop.x=1-crop.y;crop.y=x;pic.invalidate();}));
        fill(buttons,option("Flip",Glyph.FLIP,()->{crop.flip=!crop.flip;crop.x=1-crop.x;pic.invalidate();}));
        fill(buttons,option("Reset",Glyph.UPDATE,()->{crop.zoom=1;crop.x=crop.y=.5f;crop.dim=40;crop.turns=0;crop.flip=false;dim.setProgress(40);pic.onZoom.run();pic.invalidate();}));
        fill(buttons,option("Preview",Glyph.IMAGE,()->{toolbar.setVisibility(View.GONE);controls.setVisibility(View.GONE);pic.editable=false;toast("Tap to return to editing");}));
        pic.setOnClickListener(v->{toolbar.setVisibility(View.VISIBLE);controls.setVisibility(View.VISIBLE);pic.editable=true;});
        controls.addView(buttons);
        save.setOnClickListener(v->{
            save.setEnabled(false);d.setCancelable(false);
            Runnable apply=()->{
                crop.save(prefs);if(isDestroyed())return;
                d.dismiss();if(settings!=null)settings.dismiss();frame=crop;wallpaper.crop=crop;wallpaper.invalidate();
            };
            if(!fresh){apply.run();return;}
            worker.execute(()->{
                try{Backdrop.store(this,crop.source);runOnUiThread(apply);}
                catch(Exception e){runOnUiThread(()->{save.setEnabled(true);d.setCancelable(true);toast("Unable to save background");});}
            });
        });
        FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM);
        lp.setMargins(dp(12),0,dp(12),dp(12));preview.addView(controls,lp);d.setContentView(preview);d.show();
    }
    String time(int ms){return String.format(Locale.ROOT,"%d:%02d",ms/60000,ms/1000%60);}
    final Runnable pulse=this::tick;
    void tick(){
        if(bar==null)return;
        bar.removeCallbacks(pulse);
        if(!resumed || full==null || !full.isShowing() || audio==null)return;
        updateOptions();int length=audio.duration(),pos=audio.position();
        if(!bar.isPressed()){bar.setMax(length);bar.setProgress(pos);}
        if(!bar.isPressed())elapsed.setText(time(pos));end.setText(time(length));
        if(audio.playing)bar.postDelayed(pulse,1000);
    }
    @Override protected void onResume(){super.onResume();opened=SystemClock.elapsedRealtime();resumed=true;if(lyricView!=null){lyricView.removeCallbacks(lyricFollow);lyricView.post(lyricFollow);}if(needsRefresh){needsRefresh=false;refresh();}else updatePlayer();}
    @Override protected void onPause(){
        if(opened!=0){prefs.edit().putLong("openMs",prefs.getLong("openMs",0)+SystemClock.elapsedRealtime()-opened).apply();opened=0;}
        resumed=false;if(lyricView!=null)lyricView.removeCallbacks(lyricFollow);if(bar!=null)bar.removeCallbacks(pulse);if(audio!=null)audio.save();super.onPause();}
    @Override public void onTrimMemory(int level){
        super.onTrimMemory(level);
        if(level>=10)thumbs.evictAll();
    }
    @Override protected void onDestroy(){
        for(Dialog d:new ArrayList<>(dialogs))d.dismiss();
        if(full!=null)full.dismiss();
        if(audio!=null && audio.changed==listener)audio.changed=null;
        if(bound)unbindService(connection);
        images.shutdownNow();if(settings!=null)settings.dismiss();
        worker.shutdownNow();super.onDestroy();
    }
    final class Rows extends BaseAdapter {
        public int getCount(){return groupsOpen()?groups.size():visible.size();}
        public Object getItem(int i){return groupsOpen()?groups.get(i):visible.get(i);}
        public long getItemId(int i){return i;}
        public View getView(int i,View old,ViewGroup parent){
            LinearLayout row=(LinearLayout)old;
            if(row==null){
                row=box(true);row.setMinimumHeight(dp(60));row.setPadding(dp(6),dp(6),0,dp(6));
                ImageView tile=new ImageView(Library.this);round(tile,10);row.addView(tile,dp(44),dp(44));
                LinearLayout lines=box(false);
                TextView name=label("",16,FG);name.setTypeface(Typeface.create("sans-serif-medium",0));
                lines.addView(name);lines.addView(label("",13,MUTED));fill(row,lines);
                TextView more=tool("Song options",Glyph.MORE,()->{});more.setFocusable(false);row.addView(more);
                TextView number=label("",14,MUTED);row.addView(number);
            }
            ImageView tile=(ImageView)row.getChildAt(0);TextView more=(TextView)row.getChildAt(2);
            TextView number=(TextView)row.getChildAt(3);
            LinearLayout lines=(LinearLayout)row.getChildAt(1);
            lines.setPadding(dp(4),0,0,0);TextView name=(TextView)lines.getChildAt(0),sub=(TextView)lines.getChildAt(1);
            boolean group=groupsOpen();
            Track t=group?null:visible.get(i);
            boolean selected=t!=null&&audio!=null&&audio.current()!=null&&audio.current().id==t.id;
            row.setBackground(shape(i==hit?(PINK&0xffffff)|0x55000000:selected?(light?0x26000000:0x32ffffff):group?GLASS:0,16));
            name.setText(group?shortPath(groups.get(i)):t.title);
            sub.setText(group?(tab==1?groups.get(i):"Playlist"):t.artist+(t.duration>0?"  ·  "+time(t.duration):""));
            more.setVisibility(group?View.GONE:View.VISIBLE);number.setVisibility(group&&tab==1?View.VISIBLE:View.GONE);
            more.setOnClickListener(v->{if(t!=null)options(t);});
            tile.setForeground(null);tile.setPadding(0,0,0,0);
            if(group){
                tile.setTag(null);tile.setPadding(dp(8),dp(8),dp(8),dp(8));
                tile.setImageDrawable(new Glyph(tab==1?Glyph.FOLDER:Glyph.LIST,FG,dp(24)));
                if(tab==1)number.setText(String.valueOf(totals.get(groups.get(i))));
            }else{
                thumb(tile,t);
                if(selected){
                    android.graphics.drawable.InsetDrawable mark=new android.graphics.drawable.InsetDrawable(
                        new Glyph(audio.playing?Glyph.EQUAL:Glyph.PLAY,0xffffffff,dp(22)),dp(10));
                    tile.setForeground(new android.graphics.drawable.LayerDrawable(new Drawable[]{new ColorDrawable(0x77000000),mark}));
                }
            }
            return row;
        }
    }
}
