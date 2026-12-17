package org.grimmoir.luneralite;
import android.app.*;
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
        // Preserve the complete image on wide album covers without empty bands.
        Bitmap tint=Bitmap.createScaledBitmap(art,10,10,true);
        android.graphics.drawable.BitmapDrawable backdrop=new android.graphics.drawable.BitmapDrawable(getResources(),tint);
        backdrop.setFilterBitmap(true);
        coverFrame.setBackground(backdrop);
        if(frame.source==null){
            Backdrop.Crop gradient=new Backdrop.Crop(tint,null);
            gradient.dim=light?74:68;playerBackground.crop=gradient;playerBackground.invalidate();
        }
    }
    long artworkId=-1;
    int artGeneration;
    boolean needsRefresh;
    void loadCover(Track t) {
        if(!resumed || artworkId==t.id)return;
        artworkId=t.id;
        int generation=++artGeneration;
        coverFrame.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xff57435c,0xff21192e,0xff552138}));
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
    final ExecutorService images=Executors.newSingleThreadExecutor();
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
                Bitmap b=Artwork.load(getContentResolver(),t);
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
        GradientDrawable g=shape(GLASS,radius);g.setStroke(1,light?0x26000000:0x55ffffff);v.setBackground(g);v.setElevation(dp(4));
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
    Dialog page(LinearLayout content,boolean background){
        Dialog d=new Dialog(this,android.R.style.Theme_Material_NoActionBar);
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
        Dialog d=new Dialog(this,android.R.style.Theme_Material_NoActionBar);
        Window w=d.getWindow();w.setBackgroundDrawable(new ColorDrawable(0));w.setGravity(Gravity.BOTTOM);
        w.setWindowAnimations(0);w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);w.setDimAmount(.38f);
        LinearLayout card=box(false);card.setBackground(shape(CARD,26));card.setPadding(dp(16),dp(10),dp(16),dp(12));
        LinearLayout h=box(true);fill(h,label(name,19,FG));h.addView(tool("Close",Glyph.CLOSE,d::dismiss));card.addView(h);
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
        view.setContentDescription(name);icon(view,kind,FG);return view;
    }
    void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        prefs=getSharedPreferences("library",0);
        light=prefs.getBoolean("light",false);
        INK=light?0xfffaf9fb:0xff14121b;
        FG=light?0xff131217:0xfffaf9ff;MUTED=light?0xff595965:0xffc4bdcd;
        GLASS=light?0xdafaf9fc:0xd52a2734;SOFT=light?0x1f121217:0x25ffffff;
        CARD=light?0xfffaf9fc:0xff24212d;PINK=light?0xffc61e4d:0xffff7393;
        frame=new Backdrop.Crop(null,null);
        FrameLayout host=new FrameLayout(this);host.setFitsSystemWindows(true);
        wallpaper=new Backdrop(this,frame,light);host.addView(wallpaper);
        LinearLayout root=box(false);root.setPadding(dp(14),dp(10),dp(14),dp(10));
        LinearLayout top=box(true);
        back=tool("Back",Glyph.BACK,this::onBackPressed);back.setVisibility(View.GONE);top.addView(back);
        title=label("All songs",31,FG);title.setMinHeight(dp(60));fill(top,title);
        title.setOnClickListener(v->find());
        top.addView(tool("Find",Glyph.FIND,this::find));
        top.addView(circle("Settings",Glyph.GEAR,this::menu));
        root.addView(top);
        LinearLayout summary=box(true);
        count=label("",14,MUTED);fill(summary,count);
        sort=button("Sort by",14,this::order);sort.setTextColor(FG);sort.setCompoundDrawablePadding(dp(8));
        sort.setCompoundDrawables(null,null,new Glyph(Glyph.SORT,FG,dp(21)),null);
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
        FrameLayout stage=new FrameLayout(this);stage.addView(list);fill(root,stage);
        list.setCacheColorHint(0);list.setVerticalScrollBarEnabled(true);
        list.setClipToPadding(false);list.setPadding(0,0,0,dp(114));
        floats=box(false);floats.setClipChildren(false);
        floats.addView(circle("Focus playing song",Glyph.FOCUS,this::focusSong));
        gap(floats,8);floats.addView(circle("Shuffle",Glyph.SHUFFLE,this::playRandom));
        FrameLayout.LayoutParams anchor=new FrameLayout.LayoutParams(dp(48),-2,Gravity.BOTTOM|Gravity.END);
        anchor.setMargins(0,0,dp(4),dp(6));stage.addView(floats,anchor);
        player=box(true);glass(player,34);player.setVisibility(View.GONE);
        player.setPadding(dp(10),dp(4),dp(6),dp(4));
        miniCover=new ImageView(this);round(miniCover,9);player.addView(miniCover,dp(39),dp(39));
        LinearLayout details=box(false);
        mini=label("",15,FG);mini.setTypeface(Typeface.DEFAULT_BOLD);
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
                Bitmap bmp=BitmapFactory.decodeStream(input);
                runOnUiThread(()->{
                    if(!isDestroyed() && frame.source==null && bmp!=null){
                        frame=new Backdrop.Crop(bmp,prefs);wallpaper.crop=frame;wallpaper.invalidate();
                    }
                });
            }catch(java.io.IOException ignored){}
        });
        bound=bindService(new Intent(this,Playback.class),connection,BIND_AUTO_CREATE);
        if(state!=null){
            tab=state.getInt("tab");folder=state.getString("folder");playlist=state.getString("playlist");
        }
        renderList();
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
                    scanning=false;songs=found;lookup.clear();totals.clear();
                    for(Track t:songs){Integer n=totals.get(t.folder);totals.put(t.folder,n==null?1:n+1);}
                    for(Track t:songs)lookup.put(Songs.key(t),t);
                    if(audio!=null)audio.restore(songs);
                    refresh();
                });
            }catch(RuntimeException e){
                runOnUiThread(()->{scanning=false;status.setText("Unable to scan • Tap to retry");});
            }
        });
    }
    interface Pick {void accept(int i);}
    interface TextInput {void run(String value);}
    @Override protected void onSaveInstanceState(Bundle out){
        super.onSaveInstanceState(out);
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
    void renderList(){
        String heading=playlist!=null?playlist:folder!=null?shortPath(folder):tab==0?"All songs":TABS[tab];
        title.setText(heading);favourites.setVisibility(tab==4&&playlist==null?View.VISIBLE:View.GONE);
        back.setVisibility(playlist!=null||folder!=null||tab==2?View.VISIBLE:View.GONE);
        count.setText(rows.getCount()+(groupsOpen()?(tab==1?" folders":" playlists"):(rows.getCount()==1?" song":" songs")));
        sort.setVisibility(groupsOpen()?View.GONE:View.VISIBLE);
        floats.setVisibility(groupsOpen()||visible.isEmpty()?View.GONE:View.VISIBLE);
        int[] icons={Glyph.SONG,Glyph.FOLDER,Glyph.FAV,Glyph.CLOCK,Glyph.LIST};
        for(int i=0;i<5;i++){
            if(tabs[i]==null)continue;
            boolean active=tab==i||tab==2&&i==4;
            tabs[i].setTextColor(FG);tabs[i].setSelected(active);
            tabs[i].setBackground(shape(active?SOFT:0,32));
            tabs[i].setCompoundDrawables(null,new Glyph(icons[i],FG,dp(22)),null,null);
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
        if(audio==null||audio.current()==null)return;
        Track t=audio.current();player.setVisibility(View.VISIBLE);
        mini.setText(t.title);miniArtist.setText(t.artist);thumb(miniCover,t);
        icon(toggle,audio.playing?Glyph.PAUSE:Glyph.PLAY,FG);
        if(full!=null&&full.isShowing()){
            loadCover(t);fullTitle.setText(t.title);artist.setText(t.artist);
            fullButton.setImageDrawable(new Glyph(audio.playing?Glyph.PAUSE:Glyph.PLAY,INK,dp(34)));
            fullButton.setContentDescription(audio.playing?"Pause":"Play");
            boolean fav=prefs.getStringSet("fav",Collections.emptySet()).contains(Songs.key(t));
            icon(like,Glyph.FAV,fav?PINK:FG);
            like.setContentDescription(fav?"Remove favourite":"Add favourite");
            modes();tick();
        }
    }
    void modes(){
        icon(shuffle,Glyph.SHUFFLE,audio.shuffle?PINK:FG);
        icon(repeat,audio.repeat==2?Glyph.ONE:Glyph.REPEAT,audio.repeat==0?FG:PINK);
        repeat.setContentDescription(new String[]{"Repeat off","Repeat all","Repeat one"}[audio.repeat]);
    }
    void queue(){
        if(audio==null)return;
        List<Track> snapshot=new ArrayList<>(audio.queue);String[] names=new String[snapshot.size()];
        for(int i=0;i<names.length;i++)names[i]=snapshot.get(i).title;
        choose("Play queue",names,i->{if(audio!=null)audio.select(snapshot,i);});
    }
    void openPlayer(){
        if(audio==null || audio.current()==null || (full!=null&&full.isShowing()))return;
        Diagnostics.action="Open player";
        LinearLayout l=box(false);l.setTag("player");full=page(l,true);
        l.setPadding(dp(22),dp(10),dp(22),dp(16));
        LinearLayout head=box(true);head.addView(tool("Collapse",Glyph.DOWN,full::dismiss));
        TextView heading=label("Now playing",16,FG);heading.setGravity(Gravity.CENTER);fill(head,heading);
        head.addView(tool("Song options",Glyph.MORE,()->options(audio.current())));l.addView(head);
        FrameLayout well=new FrameLayout(this);fill(l,well);
        FrameLayout square=coverFrame=new FrameLayout(this);
        square.setOutlineProvider(new ViewOutlineProvider(){
            @Override public void getOutline(View v,Outline o){o.setRoundRect(0,0,v.getWidth(),v.getHeight(),dp(22));}
        });
        square.setClipToOutline(true);square.setElevation(dp(7));
        cover=new ImageView(this);cover.setScaleType(ImageView.ScaleType.FIT_CENTER);
        square.addView(cover,-1,-1);
        well.addView(square,new FrameLayout.LayoutParams(1,1,Gravity.CENTER));
        well.addOnLayoutChangeListener((v,a,b,c,d,e,f,g,h)->{
            int size=Math.max(1,Math.min(c-a,d-b)-dp(14));
            if(square.getLayoutParams().width!=size)
                square.setLayoutParams(new FrameLayout.LayoutParams(size,size,Gravity.CENTER));
        });
        LinearLayout info=box(true);LinearLayout names=box(false);
        fullTitle=label("",23,FG);artist=label("",16,MUTED);names.addView(fullTitle);names.addView(artist);fill(info,names);
        like=tool("Add favourite",Glyph.FAV,()->{
            Set<String> fav=new HashSet<>(prefs.getStringSet("fav",Collections.emptySet()));
            String id=Songs.key(audio.current());if(!fav.remove(id))fav.add(id);
            prefs.edit().putStringSet("fav",fav).apply();refresh();
        });info.addView(like);l.addView(info);gap(l,6);
        bar=slider(0,x->{});bar.setContentDescription("Seek");
        bar.setProgressTintList(android.content.res.ColorStateList.valueOf(FG));
        bar.setThumbTintList(android.content.res.ColorStateList.valueOf(FG));
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar b,int p,boolean user){if(user)elapsed.setText(time(p));}
            public void onStartTrackingTouch(SeekBar b){}
            public void onStopTrackingTouch(SeekBar b){if(audio!=null)audio.seek(b.getProgress());}
        });
        l.addView(bar,-1,dp(32));LinearLayout times=box(true);
        elapsed=label("",12,MUTED);end=label("",12,MUTED);fill(times,elapsed);times.addView(end);l.addView(times);
        LinearLayout controls=box(true);
        shuffle=tool("Shuffle",Glyph.SHUFFLE,()->{audio.shuffle=!audio.shuffle;modes();});
        repeat=tool("Repeat",Glyph.REPEAT,()->{audio.repeat=(audio.repeat+1)%3;modes();});
        controls.addView(shuffle);
        fill(controls,transport("Previous",Glyph.PREV,31,()->audio.step(-1,false)));
        fullButton=transport("Play",Glyph.PLAY,34,()->audio.toggle());fullButton.setBackground(shape(FG,40));
        controls.addView(fullButton,dp(66),dp(66));
        fill(controls,transport("Next",Glyph.NEXT,31,()->audio.step(1,false)));
        controls.addView(repeat);l.addView(controls);gap(l,12);
        LinearLayout footer=box(true);
        footer.addView(tool("Sleep timer",Glyph.CLOCK,this::timer));
        fill(footer,transport("Focus playing song",Glyph.FOCUS,23,this::focusSong));
        footer.addView(tool("Queue",Glyph.LIST,this::queue));l.addView(footer);
        full.setOnDismissListener(d->{
            bar.removeCallbacks(pulse);cover.setImageDrawable(null);artworkId=-1;artGeneration++;
        });full.show();updatePlayer();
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
    void settingsRow(LinearLayout group,String name,int glyph,int color,Runnable action){
        if(group.getChildCount()>0){
            View line=new View(this);line.setBackgroundColor(SOFT);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,1);lp.leftMargin=dp(56);group.addView(line,lp);
        }
        LinearLayout row=box(true);row.setPadding(dp(13),0,dp(13),0);row.setMinimumHeight(dp(54));
        ImageView icon=new ImageView(this);icon.setBackground(shape(color,8));icon.setPadding(dp(5),dp(5),dp(5),dp(5));
        icon.setImageDrawable(new Glyph(glyph,0xffffffff,dp(19)));row.addView(icon,dp(29),dp(29));
        TextView text=label(name,16,FG);text.setPadding(dp(12),0,0,0);fill(row,text);
        ImageView arrow=new ImageView(this);arrow.setImageDrawable(new Glyph(Glyph.RIGHT,MUTED,dp(16)));
        row.addView(arrow,dp(16),dp(16));row.setOnClickListener(v->{Diagnostics.action=name;action.run();});
        group.addView(row);
    }
    LinearLayout group(LinearLayout page){
        gap(page,20);LinearLayout v=box(false);v.setBackground(shape(GLASS,22));page.addView(v);return v;
    }
    void timer(){
        choose("Sleep timer",new String[]{"Off","15 min","30 min","60 min"},i->{
            if(audio!=null)audio.timer(new int[]{0,15,30,60}[i]);toast(i==0?"Timer off":"Sleep timer set");
        });
    }
    Dialog settings;
    void menu(){
        LinearLayout content=box(false);settings=page(content,true);
        content.setPadding(dp(16),dp(16),dp(16),dp(12));
        content.addView(header("Settings",settings));
        ScrollView sc=new ScrollView(this);LinearLayout body=box(false);sc.addView(body);fill(content,sc);
        LinearLayout group=group(body);
        settingsRow(group,"Appearance",Glyph.IMAGE,0xffab53cc,this::appearance);
        settingsRow(group,"Sleep timer",Glyph.CLOCK,0xfffb415f,this::timer);
        settingsRow(group,"Stop playback",Glyph.STOP,0xffe34a60,()->{if(audio!=null)audio.stopAudio();settings.dismiss();});
        group=group(body);
        settingsRow(group,"Folders in All Songs",Glyph.FOLDER,0xffe49022,this::includeFolders);
        settingsRow(group,"Rescan music",Glyph.SONG,0xff328ddd,()->{settings.dismiss();missing.clear();thumbs.evictAll();access();});
        group=group(body);
        settingsRow(group,"Last crash report",Glyph.LIST,0xff878792,this::report);
        gap(body,22);TextView version=label("Lunera Lite  1.0.0",13,MUTED);version.setGravity(Gravity.CENTER);body.addView(version);
        settings.show();
    }
    void appearance(){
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
        body.addView(item(light?"Use dark theme":"Use light theme",Glyph.GEAR,()->{
            prefs.edit().putBoolean("light",!light).apply();d.dismiss();settings.dismiss();recreate();
        }));
        d.show();
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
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
        SeekBar v=new SeekBar(this);v.setMax(100);v.setProgress(value);
        v.setProgressTintList(android.content.res.ColorStateList.valueOf(PINK));
        v.setThumbTintList(android.content.res.ColorStateList.valueOf(PINK));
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
        Dialog d=new Dialog(this,android.R.style.Theme_Material_NoActionBar);colors(d.getWindow());
        FrameLayout preview=new FrameLayout(this);preview.setFitsSystemWindows(true);
        Backdrop pic=new Backdrop(this,crop,light);pic.editable=true;preview.addView(pic);
        LinearLayout controls=box(false);controls.setBackground(shape(CARD,24));controls.setPadding(dp(12),dp(10),dp(12),dp(10));
        controls.addView(label("Drag to position",15,FG));
        adjustment(controls,"Zoom",Math.round((crop.zoom-1)*50),x->{crop.zoom=1+x/50f;pic.invalidate();});
        adjustment(controls,"Dim",crop.dim,x->{crop.dim=x;pic.invalidate();});
        adjustment(controls,"Blur",crop.blur,x->{crop.soften(x);pic.invalidate();});
        LinearLayout buttons=box(true);
        fill(buttons,button("Cancel",15,d::dismiss));
        fill(buttons,button("Rotate",15,()->{crop.turns=(crop.turns+1)%4;pic.invalidate();}));
        TextView save=button("Apply",16,()->{});fill(buttons,save);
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
        controls.addView(buttons);FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM);
        lp.setMargins(dp(12),0,dp(12),dp(12));preview.addView(controls,lp);d.setContentView(preview);d.show();
    }
    String time(int ms){return String.format(Locale.ROOT,"%d:%02d",ms/60000,ms/1000%60);}
    final Runnable pulse=this::tick;
    void tick(){
        if(bar==null)return;
        bar.removeCallbacks(pulse);
        if(!resumed || full==null || !full.isShowing() || audio==null)return;
        int length=audio.duration(),pos=audio.position();
        if(!bar.isPressed()){bar.setMax(length);bar.setProgress(pos);}
        if(!bar.isPressed())elapsed.setText(time(pos));end.setText(time(length));
        if(audio.playing)bar.postDelayed(pulse,1500);
    }
    @Override protected void onResume(){super.onResume();resumed=true;if(needsRefresh){needsRefresh=false;refresh();}else updatePlayer();}
    @Override protected void onPause(){resumed=false;if(bar!=null)bar.removeCallbacks(pulse);if(audio!=null)audio.save();super.onPause();}
    @Override protected void onDestroy(){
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
                row=box(true);row.setMinimumHeight(dp(59));row.setPadding(dp(9),dp(5),0,dp(5));
                ImageView tile=new ImageView(Library.this);round(tile,8);row.addView(tile,dp(44),dp(44));
                LinearLayout lines=box(false);
                TextView name=label("",15,FG);name.setTypeface(Typeface.create("sans-serif-medium",0));
                lines.addView(name);lines.addView(label("",13,MUTED));fill(row,lines);
                TextView more=tool("Song options",Glyph.MORE,()->{});more.setFocusable(false);row.addView(more);
                TextView number=label("",14,MUTED);row.addView(number);
            }
            ImageView tile=(ImageView)row.getChildAt(0);TextView more=(TextView)row.getChildAt(2);
            TextView number=(TextView)row.getChildAt(3);
            LinearLayout lines=(LinearLayout)row.getChildAt(1);
            TextView name=(TextView)lines.getChildAt(0),sub=(TextView)lines.getChildAt(1);
            boolean group=groupsOpen();
            Track t=group?null:visible.get(i);
            boolean selected=t!=null&&audio!=null&&audio.current()!=null&&audio.current().id==t.id;
            row.setBackground(shape(selected?(light?0x26000000:0x32ffffff):group?GLASS:0,16));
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
