package org.grimmoir.luneralite;

import android.app.Dialog;
import android.content.*;
import android.database.ContentObserver;
import android.media.*;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.util.*;

final class Devices {
    final Library a;
    final AudioManager manager;
    final Handler main=new Handler(Looper.getMainLooper());
    final LinearLayout routes,quality;
    final TextView percent;
    final SeekBar volume;
    final Dialog sheet;
    boolean expanded;
    int last=1;
    final AudioDeviceCallback callback=new AudioDeviceCallback(){
        public void onAudioDevicesAdded(AudioDeviceInfo[] devices){refresh();}
        public void onAudioDevicesRemoved(AudioDeviceInfo[] devices){refresh();}
    };
    final ContentObserver observer=new ContentObserver(main){
        public void onChange(boolean self){sync();}
    };
    Devices(Library activity){
        a=activity;manager=(AudioManager)a.getSystemService(Context.AUDIO_SERVICE);
        LinearLayout b=a.box(false);
        sheet=a.sheet("Audio devices",b);
        sheet.setVolumeControlStream(AudioManager.STREAM_MUSIC);
        routes=a.box(false);b.addView(routes);
        LinearLayout line=a.box(true);
        line.addView(a.tool("Mute or restore",Glyph.QUIET,()->set(a.level()>0?0:last)));
        volume=a.slider(0,this::set);volume.setContentDescription("Media volume");
        volume.setMax(Math.max(1,manager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)));
        a.fill(line,volume);
        line.addView(a.tool("Volume up",Glyph.VOLUME,()->set(a.level()+1)));
        b.addView(line);
        percent=a.label("",13,a.MUTED);percent.setGravity(Gravity.CENTER);b.addView(percent);
        TextView q=a.label("Audio quality",16,a.FG);q.setMinHeight(a.dp(44));b.addView(q);
        quality=a.box(true);quality.setBackground(a.shape(a.SOFT,22));b.addView(quality);options();
        LinearLayout actions=a.box(true);actions.setPadding(0,a.dp(18),0,0);
        a.fill(actions,a.button("Bluetooth settings",14,()->a.launch(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS))));
        actions.addView(a.confirm("Done",sheet::dismiss));b.addView(actions);
    }
    void show(){
        sheet.setOnDismissListener(d->{
            manager.unregisterAudioDeviceCallback(callback);
            a.getContentResolver().unregisterContentObserver(observer);
            main.removeCallbacksAndMessages(null);
        });
        sheet.show();sync();refresh();
        manager.registerAudioDeviceCallback(callback,main);
        a.getContentResolver().registerContentObserver(Settings.System.CONTENT_URI,true,observer);
    }
    void set(int v){
        try{manager.setStreamVolume(AudioManager.STREAM_MUSIC,Math.min(v,volume.getMax()),0);}
        catch(SecurityException e){a.toast("Android controls this volume");}
        sync();
    }
    void sync(){
        int level=a.level();if(level>0)last=level;
        if(!volume.isPressed())volume.setProgress(level);
        percent.setText(Math.round(100f*level/volume.getMax())+"%");
    }
    void options(){
        quality.removeAllViews();
        for(String name:new String[]{"Auto","High","Low"}){
            TextView v=a.button(name,14,()->{a.prefs.edit().putString("quality",name).apply();options();});
            v.setTextColor(a.FG);
            if(name.equals(a.prefs.getString("quality","Auto"))){
                v.setBackground(a.shape(a.PINK,22));v.setTextColor(a.INK);v.setSelected(true);
            }
            a.fill(quality,v);
        }
    }
    String key(AudioDeviceInfo d){return "device."+d.getType()+"."+d.getProductName();}
    String name(AudioDeviceInfo d){
        String value;
        switch(d.getType()){
            case 2:value="This phone";break;
            case 3:case 4:value="Wired headphones";break;
            case 9:value="HDMI";break;
            default:value=String.valueOf(d.getProductName());if(value.isEmpty())value="External audio";
        }
        return a.prefs.getString(key(d),value);
    }
    void refresh(){
        if(!sheet.isShowing())return;
        routes.removeAllViews();sync();
        ArrayList<AudioDeviceInfo> list=new ArrayList<>();
        AudioDeviceInfo active=null;
        Playback p=a.audio;
        if(Build.VERSION.SDK_INT>=28&&p!=null){
            try{if(p.player!=null)active=p.player.getRoutedDevice();}catch(IllegalStateException ignored){}
            if(active==null)active=p.preferred;
        }
        for(AudioDeviceInfo device:manager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)){
            int type=device.getType();
            if(type==2)list.add(0,device);
            else if(type==3||type==4||type==8||type==9||type==11||type==12||type==22||type==23||type==26||type==27)list.add(device);
        }
        if(list.isEmpty()){
            routes.addView(a.button("Retry",15,this::refresh));return;
        }
        AudioDeviceInfo current=list.get(0);
        for(AudioDeviceInfo d:list){
            if(active!=null&&active.getId()==d.getId()){current=d;break;}
            if(active==null&&d.getType()!=2){
                current=d;if(d.getType()==8&&manager.isBluetoothA2dpOn())break;
            }
        }
        final AudioDeviceInfo selected=current;
        LinearLayout row=a.box(true);
        TextView title=a.label(name(selected),17,a.FG);
        title.setCompoundDrawables(new Glyph(a.prefs.getInt(key(selected)+".icon",selected.getType()==2?Glyph.VOLUME:Glyph.AIR),a.PINK,a.dp(27)),null,null,null);
        title.setCompoundDrawablePadding(a.dp(12));title.setMinHeight(a.dp(54));a.fill(row,title);
        row.addView(a.tool("Edit device",Glyph.EDIT,()->edit(selected)));
        if(list.size()>1)row.addView(a.tool("Choose device",Glyph.DOWN,()->{expanded=!expanded;refresh();}));
        routes.addView(row);
        if(expanded)for(AudioDeviceInfo d:list){
            TextView v=a.item(name(d),d==selected?Glyph.CHECK:Glyph.AIR,()->{
                if(p!=null&&p.route(d)){expanded=false;main.postDelayed(this::refresh,400);}
                else a.launch(new Intent(d.getType()==8?Settings.ACTION_BLUETOOTH_SETTINGS:Settings.ACTION_SOUND_SETTINGS));
            });
            v.setOnLongClickListener(x->{edit(d);return true;});routes.addView(v);
        }
    }
    void edit(AudioDeviceInfo d){
        LinearLayout b=a.box(false);Dialog dialog=a.sheet("Audio devices",b);
        EditText field=new EditText(a);field.setSingleLine(true);field.setTextColor(a.FG);field.setText(name(d));b.addView(field);
        EditText search=new EditText(a);search.setHint("Search");search.setHintTextColor(a.MUTED);search.setTextColor(a.FG);search.setSingleLine(true);b.addView(search);
        int[] icons={Glyph.VOLUME,Glyph.AIR,Glyph.SONG,Glyph.FAV,Glyph.MOON,Glyph.EQ};
        String[] names={"Speaker","Wireless","Music","Heart","Moon","Studio"};
        int[] picked={a.prefs.getInt(key(d)+".icon",d.getType()==2?Glyph.VOLUME:Glyph.AIR)};
        LinearLayout grid=a.box(false);b.addView(grid);
        Runnable render=()->{
            grid.removeAllViews();
            LinearLayout row=null;
            for(int i=0;i<icons.length;i++){
                if(!names[i].toLowerCase(Locale.ROOT).contains(search.getText().toString().toLowerCase(Locale.ROOT)))continue;
                int icon=icons[i];
                TextView v=a.option(names[i],icon,()->{picked[0]=icon;for(int k=0;k<grid.getChildCount();k++){LinearLayout group=(LinearLayout)grid.getChildAt(k);for(int j=0;j<group.getChildCount();j++){
                    View tile=group.getChildAt(j);tile.setBackground((int)tile.getTag()==icon?a.shape(a.SOFT,18):null);
                }}});
                v.setTag(icon);if(picked[0]==icon)v.setBackground(a.shape(a.SOFT,18));if(row==null||row.getChildCount()==3){row=a.box(true);grid.addView(row);}a.fill(row,v);
            }
        };
        search.addTextChangedListener(new android.text.TextWatcher(){
            public void afterTextChanged(android.text.Editable s){render.run();}
            public void beforeTextChanged(CharSequence s,int i,int j,int k){}
            public void onTextChanged(CharSequence s,int i,int j,int k){}
        });render.run();
        b.addView(a.confirm("Done",()->{
            String value=field.getText().toString().trim();
            a.prefs.edit().putString(key(d),value.isEmpty()?null:value).putInt(key(d)+".icon",picked[0]).apply();
            dialog.dismiss();refresh();
        }));b.setFocusableInTouchMode(true);b.requestFocus();dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN|WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);dialog.show();
    }
}
