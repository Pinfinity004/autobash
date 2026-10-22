package com.pratik.imagetap;

import android.app.*;
import android.os.Bundle;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;

public class MainActivity extends Activity {
    private RegionEditor regionEditor;private DuplicateTool duplicateTool;
    private Bitmap cropBitmap; private LinearLayout body; private android.content.SharedPreferences prefs;
    private int dp(int n) { return Math.round(n*getResources().getDisplayMetrics().density); }
    private TextView text(String s,int size) { TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setPadding(0,dp(8),0,dp(8));body.addView(t);return t; }
    private void button(String label,Runnable click) { Button b=new Button(this);b.setText(label);body.addView(b,new LinearLayout.LayoutParams(-1,-2));b.setOnClickListener(v->click.run()); }
    private void toast(String s) { Toast.makeText(this,s,Toast.LENGTH_LONG).show(); }
    @Override public void onCreate(Bundle b) { super.onCreate(b);prefs=getSharedPreferences("config",0); }
    @Override protected void onDestroy(){if(duplicateTool!=null)duplicateTool.close();super.onDestroy();}
    @Override protected void onResume() { super.onResume(); if(regionEditor!=null)return; if(cropBitmap!=null)showCrop(cropBitmap);else render(); }
    private void render() {
        ScrollView scroll=new ScrollView(this);body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);body.setPadding(dp(22),dp(28),dp(22),dp(24));scroll.addView(body);setContentView(scroll);
        text("ImageTap 7",32);text("Recognize controls. Learn what to avoid.",18);
        smartControls();
        text("1  Add a screenshot, then drag around an icon or button.\n2  Optionally choose an app to open at start.\n3  Enable the service and start a session.",15);
        button("Add image / screenshot",()-> { startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE),1); });
        button("Find / merge duplicate entries",()->{if(duplicateTool==null)duplicateTool=new DuplicateTool(this,this::render);duplicateTool.open();});
        if(!TargetStore.backups(this).isEmpty())button("Undo last merge",()->{try{TargetStore.undoMerge(this);if(TapService.instance!=null)TapService.instance.refreshTargets();render();toast("Merged images restored.");}catch(Exception e){toast(e.getMessage());}});
        text("Saved targets: "+TargetStore.files(this).size()+" / 100",16);
        int targetNumber=0;
        for(File f:TargetStore.files(this)) {
            targetNumber++;
            LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);body.addView(row);
            ImageView img=new ImageView(this);Bitmap b=TargetStore.thumbnail(f);img.setImageBitmap(b);img.setScaleType(ImageView.ScaleType.FIT_CENTER);row.addView(img,new LinearLayout.LayoutParams(dp(80),dp(72)));
            TextView label=new TextView(this);label.setText(b==null?"Unreadable image":"Target "+targetNumber);row.addView(label,new LinearLayout.LayoutParams(0,-2,1));
            Button remove=new Button(this);remove.setText("Delete");row.addView(remove);remove.setOnClickListener(v->{if(!f.delete())toast("Could not remove target");else if(TapService.instance!=null)TapService.instance.refreshTargets();render();});
        }
        text("Scanning scope: all apps",16);
        text("Open at start: "+prefs.getString("appName","None"),16);
        button("Choose launch app (optional)",this::chooseApp);
        TextView accuracyLabel=text("Accuracy: "+TapTiming.similarity(prefs.getInt("similarity",96))+"%",16);
        SeekBar threshold=new SeekBar(this);threshold.setMax(25);threshold.setProgress(TapTiming.similarity(prefs.getInt("similarity",96))-75);body.addView(threshold);
        text("Shape + color matching: start around 90–94%. Higher scores require a closer structural match; 100% verifies original-resolution pixels exactly.",13);
        threshold.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}public void onProgressChanged(SeekBar s,int p,boolean u){prefs.edit().putInt("similarity",75+p).apply();accuracyLabel.setText("Accuracy: "+(75+p)+"%");}});
        text("Screen accuracy / exclusion regions: "+RegionStore.load(this).size(),16);
        button("Screen regions / do not scan areas",this::showRegions);
        Switch regional=new Switch(this);regional.setText("Use screen regions (accuracy + exclusions)");regional.setChecked(prefs.getBoolean("useRegions",true));body.addView(regional);regional.setOnCheckedChangeListener((b,on)->prefs.edit().putBoolean("useRegions",on).apply());
        text("Draw directly on a black screen map. Set each area to its own accuracy or Do not scan. Regions apply globally. In Smart mode, accuracy raises the decision-score requirement; a 100% region also requires an exact saved example.",13);
        TextView delayLabel=text(delayLabel(prefs.getInt("delayMs",0)),16);
        SeekBar delay=new SeekBar(this);delay.setMax(500);delay.setProgress(TapTiming.delay(prefs.getInt("delayMs",0))/10);body.addView(delay);
        delay.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}public void onProgressChanged(SeekBar s,int p,boolean u){prefs.edit().putInt("delayMs",p*10).apply();delayLabel.setText(delayLabel(p*10));}});
        text("Minimum time between taps: 0–5000 ms. Fastest adds no delay; screen capture and matching still take time.",13);
        Switch repeat=new Switch(this);repeat.setText("Repeat taps while target stays visible");repeat.setChecked(prefs.getBoolean("repeat",true));body.addView(repeat);repeat.setOnCheckedChangeListener((b,on)->prefs.edit().putBoolean("repeat",on).apply());
        Switch confirm=new Switch(this);confirm.setText("Require two matching frames");confirm.setChecked(prefs.getBoolean("confirm",false));body.addView(confirm);confirm.setOnCheckedChangeListener((b,on)->prefs.edit().putBoolean("confirm",on).apply());
        Switch actual=new Switch(this);actual.setText("Enable actual taps");actual.setChecked(prefs.getBoolean("tap",false));body.addView(actual);actual.setOnCheckedChangeListener((b,on)->prefs.edit().putBoolean("tap",on).apply());
        text("With taps off, detections are shown for testing. Settings apply during the next scan. Turn two-frame confirmation off for a faster response.",13);
        button("Enable Accessibility service",()->new AlertDialog.Builder(this).setTitle("Allow screen matching and taps")
            .setMessage("ImageTap uses Accessibility to read on-screen button labels, capture the screen and send taps. OCR and teaching run locally. Teaching examples and the latest attempted-tap screenshot stay on this phone until deleted. Nothing is uploaded. Enable “ImageTap 7 smart recognition” on the next screen. You can turn it off there at any time.")
            .setPositiveButton("Open settings",(d,w)->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))).setNegativeButton("Cancel",null).show());
        button("Start session",()->{
            if(!prefs.getBoolean("smart",true)&&TargetStore.files(this).isEmpty()){toast("Add at least one target image.");return;}
            String pkg=prefs.getString("app","");
            if(TapService.instance==null){toast("Enable ImageTap 7 in Accessibility settings first.");return;}
            Intent launch=pkg.isEmpty()?null:getPackageManager().getLaunchIntentForPackage(pkg);
            if(TapService.instance.startSession()){
                if(launch!=null)startActivity(launch);
                else startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            }
        });
        button("Stop session",()->{if(TapService.instance!=null)TapService.instance.stopSession("Stopped");else prefs.edit().putBoolean("sessionActive",false).commit();});
        button("App / battery settings",()->startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+getPackageName()))));
        text("Android 11+ • Smart mode combines UI labels, OCR and your teaching examples. Image mode uses saved crops. Use a screenshot from this device at the same display size. Protected screens cannot be captured. Runs across all apps until you press Stop. Switching apps and unreadable app identity do not pause scanning. Screen lock and temporary capture errors wait and retry. Android can still suspend or stop the service; check battery settings if that happens.",13);
    }
    private void smartControls(){
        Switch smart=new Switch(this);smart.setText("Smart dismissal mode");smart.setChecked(prefs.getBoolean("smart",true));body.addView(smart);smart.setOnCheckedChangeListener((b,on)->{prefs.edit().putBoolean("smart",on).apply();if(TapService.instance!=null)TapService.instance.refreshTargets();});
        text("Smart mode: UI labels + local OCR + examples + screen position. Image mode: original saved-image matcher. Actual taps are OFF by default.",14);
        TextView label=text("Smart decision threshold: "+prefs.getInt("decisionThreshold",85)+" / 100",16);
        SeekBar score=new SeekBar(this);score.setMax(25);score.setProgress(prefs.getInt("decisionThreshold",85)-75);body.addView(score);score.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}public void onProgressChanged(SeekBar s,int p,boolean u){prefs.edit().putInt("decisionThreshold",75+p).apply();label.setText("Smart decision threshold: "+(75+p)+" / 100");}});
        text("Decision score is evidence strength, NOT probability. Smart mode requires two stable scans and waits at least one second between taps, even with a 0 ms delay. It will not repeatedly tap a stuck button.",13);
        button("Teach from a screenshot",()->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE),7));
        button("Manage teaching examples ("+SmartStore.load(this).size()+" / 100)",this::manageExamples);
        button("Teach from an existing saved target",()->{List<File> files=TargetStore.files(this);if(files.isEmpty()){toast("Add a target first.");return;}String[] labels=new String[files.size()];for(int i=0;i<labels.length;i++)labels[i]="Target "+(i+1);new AlertDialog.Builder(this).setTitle("Choose a target to label").setItems(labels,(d,i)->{try{Bitmap b=TargetStore.load(files.get(i));if(b==null)throw new IOException("Cannot read image");SmartStore.writeBitmap(SmartStore.frame(this),b);b.recycle();startActivity(new Intent(this,TeachActivity.class).putExtra("cropped",true));}catch(Exception e){toast(e.getMessage());}}).show();});
        button("Review last attempted tap",()->{if(!SmartStore.attempted(this).isFile()){toast("No Smart-mode tap has been attempted yet.");return;}new AlertDialog.Builder(this).setTitle("What happened after the last tap?").setItems(new String[]{"Correct dismissal","Wrong click / navigation","Unclear / no effect","Label a button in that screenshot"},(d,i)->{if(i<3){String[] outcomes={"Correct dismissal","Wrong click / navigation","Unclear / no effect"};SmartStore.log(this,"User feedback",outcomes[i]);try{long at=prefs.getLong("attemptAt",0);if(at==0||prefs.getLong("feedbackAt",-1)==at){toast("Feedback recorded; this attempt is already labeled or has no saved bounds.");return;}Bitmap b=BitmapFactory.decodeFile(SmartStore.attempted(this).getPath());if(b==null)throw new IOException("Screenshot unavailable");try{int x=prefs.getInt("attemptX",0),y=prefs.getInt("attemptY",0);SmartStore.save(this,b,new Rect(x,y,x+prefs.getInt("attemptW",0),y+prefs.getInt("attemptH",0)),new String[]{"Skip / close","Do not click","Unsure"}[i],i==0);}finally{b.recycle();}prefs.edit().putLong("feedbackAt",at).apply();toast("Feedback saved as a teaching example.");render();}catch(Exception e){toast("Feedback recorded, but example could not be saved: "+e.getMessage());}}else startActivity(new Intent(this,TeachActivity.class).putExtra("attempt",true));}).show();});
        button("Decision history",()->{org.json.JSONArray a=SmartStore.history(this);StringBuilder report=new StringBuilder("Local diagnostic history (latest 100 events). Automated observations are not verified success.\n\n");for(int i=a.length()-1;i>=0;i--){org.json.JSONObject j=a.optJSONObject(i);if(j!=null)report.append(android.text.format.DateFormat.format("MM-dd HH:mm:ss",j.optLong("time"))).append(" • ").append(j.optString("action")).append("\n").append(j.optString("detail")).append("\n\n");}TextView t=new TextView(this);t.setPadding(24,20,24,20);t.setText(report);t.setTextIsSelectable(true);ScrollView scroll=new ScrollView(this);scroll.addView(t);new AlertDialog.Builder(this).setTitle("Why ImageTap acted").setView(scroll).setPositiveButton("Close",null).show();});
        button("Delete teaching data and history",()->new AlertDialog.Builder(this).setTitle("Delete teaching data?").setMessage("Removes all teaching examples, review screenshots and diagnostic history. Saved image targets and regions remain.").setNegativeButton("Cancel",null).setPositiveButton("Delete",(d,w)->{try{if(TapService.instance!=null)TapService.instance.stopSession("Deleting teaching data");for(File f:SmartStore.folder(this).listFiles())java.nio.file.Files.deleteIfExists(f.toPath());java.nio.file.Files.deleteIfExists(SmartStore.frame(this).toPath());render();}catch(Exception e){toast(e.getMessage());}}).show());
        text("While a session is running, use TEACH on the floating panel to capture a screen and label a button. Keep actual taps off while evaluating unfamiliar layouts. A fake close icon can still be misleading.",13);
    }
    private void manageExamples(){
        List<SmartStore.Example> examples=SmartStore.load(this);if(examples.isEmpty()){toast("No examples yet. Use Teach from a screenshot or the floating TEACH button.");return;}
        LinearLayout list=new LinearLayout(this);list.setOrientation(LinearLayout.VERTICAL);ScrollView scroll=new ScrollView(this);scroll.addView(list);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Teaching examples").setView(scroll).setPositiveButton("Done",null).create();
        for(SmartStore.Example e:examples){LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);list.addView(row);ImageView img=new ImageView(this);img.setImageBitmap(TargetStore.thumbnail(e.image));img.setScaleType(ImageView.ScaleType.FIT_CENTER);row.addView(img,new LinearLayout.LayoutParams(dp(64),dp(60)));TextView name=new TextView(this);name.setText(e.label+(e.location?" • location learned":""));row.addView(name,new LinearLayout.LayoutParams(0,-2,1));Button delete=new Button(this);delete.setText("Delete");row.addView(delete);delete.setOnClickListener(v->{try{SmartStore.remove(this,e);dialog.dismiss();render();manageExamples();}catch(Exception ex){toast(ex.getMessage());}});}dialog.show();
    }
    private String delayLabel(int value){int ms=TapTiming.delay(value);return ms==0?"Tap delay: Fastest (0 ms added)":"Tap delay: "+ms+" ms";}
    private void chooseApp() {
        Intent q=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> apps=getPackageManager().queryIntentActivities(q,0);TreeMap<String,String> sorted=new TreeMap<>();
        for(ResolveInfo r:apps) { String p=r.activityInfo.packageName;if(!p.equals(getPackageName()))sorted.put(r.loadLabel(getPackageManager())+"\n"+p,p); }
        String[] labels=sorted.keySet().toArray(new String[0]);
        new AlertDialog.Builder(this).setTitle("Open at start (does not limit scanning)").setPositiveButton("None",(d,w)->{prefs.edit().remove("app").remove("appName").apply();render();}).setItems(labels,(d,i)->{
            prefs.edit().putString("app",sorted.get(labels[i])).putString("appName",labels[i].split("\n")[0]).apply();render();
        }).show();
    }
    @Override protected void onActivityResult(int request,int result,Intent data) {
        super.onActivityResult(request,result,data);if(result!=RESULT_OK||data==null)return;
        if(request==7){startActivity(new Intent(this,TeachActivity.class).setData(data.getData()).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));return;}
        if(request!=1)return;
        try {
            ImageDecoder.Source source=ImageDecoder.createSource(getContentResolver(),data.getData());
            Bitmap b=ImageDecoder.decodeBitmap(source,(decoder,info,s)->{
                decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                int w=info.getSize().getWidth(),h=info.getSize().getHeight();
                if((long)w*h>20000000)throw new IllegalArgumentException("Image too large. Use a normal phone screenshot.");
            });
            showCrop(b);
        } catch(Exception e){toast("Cannot open image: "+e.getMessage());}
    }
    private void showRegions(){
        android.util.DisplayMetrics metrics=new android.util.DisplayMetrics();getWindowManager().getDefaultDisplay().getRealMetrics(metrics);
        Bitmap b=Bitmap.createBitmap(metrics.widthPixels,metrics.heightPixels,Bitmap.Config.ARGB_8888);b.eraseColor(Color.BLACK);
        regionEditor=new RegionEditor(this,b,RegionStore.load(this),saved->{
            try{if(saved!=null)RegionStore.save(this,saved);b.recycle();regionEditor=null;render();}catch(RuntimeException e){toast("Could not save regions: "+e.getMessage());}
        });setContentView(regionEditor);
    }
    @Override public void onBackPressed() { if(regionEditor!=null){regionEditor.cancel();}else if(cropBitmap!=null){cropBitmap.recycle();cropBitmap=null;render();}else super.onBackPressed(); }
    private void showCrop(Bitmap b) {
        cropBitmap=b;
        LinearLayout layout=new LinearLayout(this);layout.setOrientation(LinearLayout.VERTICAL);layout.setPadding(dp(12),dp(24),dp(12),dp(16));
        TextView title=new TextView(this);title.setText("Pinch to zoom. Use Move to pan, then Select to draw a crop. No selection = whole image.");title.setPadding(0,dp(12),0,dp(12));layout.addView(title);
        CropView crop=new CropView(this,b);layout.addView(crop,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout tools=new LinearLayout(this);layout.addView(tools);
        Button minus=new Button(this);minus.setText("−");tools.addView(minus,new LinearLayout.LayoutParams(0,-2,1));minus.setOnClickListener(v->crop.zoom(1/1.5f));
        Button plus=new Button(this);plus.setText("+");tools.addView(plus,new LinearLayout.LayoutParams(0,-2,1));plus.setOnClickListener(v->crop.zoom(1.5f));
        Button reset=new Button(this);reset.setText("Fit");tools.addView(reset,new LinearLayout.LayoutParams(0,-2,1));reset.setOnClickListener(v->crop.resetView());
        ToggleButton move=new ToggleButton(this);move.setTextOff("Select");move.setTextOn("Move");move.setChecked(false);tools.addView(move,new LinearLayout.LayoutParams(0,-2,1));move.setOnCheckedChangeListener((v,on)->crop.setPanMode(on));
        Button save=new Button(this);save.setText("Save target");layout.addView(save);save.setOnClickListener(v->{try {Bitmap cut=crop.crop();TargetStore.save(this,cut);if(TapService.instance!=null)TapService.instance.refreshTargets();if(cut!=b)cut.recycle();b.recycle();cropBitmap=null;render();}catch(Exception e){toast(e.getMessage());}});
        Button cancel=new Button(this);cancel.setText("Cancel");layout.addView(cancel);cancel.setOnClickListener(v->{b.recycle();cropBitmap=null;render();});setContentView(layout);
    }
}
