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
    private int tab=0;private final Map<String,Runnable> actions=new HashMap<>();
    private RegionEditor regionEditor;private DuplicateTool duplicateTool;
    private Bitmap cropBitmap; private LinearLayout body; private android.content.SharedPreferences prefs;
    private int dp(int n) { return Math.round(n*getResources().getDisplayMetrics().density); }
    private TextView text(String s,int size){TextView t=Ui.label(this,s,size,size>=18?Ui.TEXT:Ui.MUTED);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(12);body.addView(t,p);return t;}
    private void button(String label,Runnable click){Button b=Ui.button(this,label,false);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(10);body.addView(b,p);b.setOnClickListener(v->click.run());}
    private void toast(String s) { Toast.makeText(this,s,Toast.LENGTH_LONG).show(); }
    @Override public void onCreate(Bundle b) { super.onCreate(b);Ui.window(this);if(b!=null)tab=b.getInt("tab",0);prefs=getSharedPreferences("config",0); }
    @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putInt("tab",tab);}
    @Override protected void onDestroy(){if(duplicateTool!=null)duplicateTool.close();super.onDestroy();}
    @Override protected void onResume() { super.onResume(); if(regionEditor!=null)return; if(cropBitmap!=null)showCrop(cropBitmap);else render(); }
    private void render(){
        registerActions();LinearLayout root=Ui.column(this);root.setBackgroundColor(Ui.BG);setContentView(root);
        LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);header.setPadding(dp(24),dp(16),dp(24),dp(12));root.addView(header);
        Ui.Glyph logo=new Ui.Glyph(this,"run",Ui.GREEN);header.addView(logo,new LinearLayout.LayoutParams(dp(28),dp(28)));
        TextView brand=Ui.label(this,"ImageTap",20,Ui.TEXT);brand.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(0,-2,1);bp.leftMargin=dp(10);header.addView(brand,bp);
        TextView tag=Ui.label(this,"UI PROTO 01",10,Ui.GREEN);tag.setLetterSpacing(.1f);tag.setPadding(dp(10),dp(7),dp(10),dp(7));tag.setBackground(Ui.shape(this,0xff18382a,0,10));header.addView(tag);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setVerticalScrollBarEnabled(false);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));body=Ui.column(this);body.setPadding(dp(24),dp(18),dp(24),dp(24));scroll.addView(body);
        if(tab==0)runPage();else if(tab==1)imagesPage();else if(tab==2)studioPage();else settingsPage();
        if(tab==0){LinearLayout controls=new LinearLayout(this);controls.setPadding(dp(24),dp(10),dp(24),dp(12));root.addView(controls);boolean active=prefs.getBoolean("sessionActive",false);Button start=Ui.button(this,active?"Restart session":"Start session",true);controls.addView(start,new LinearLayout.LayoutParams(0,dp(52),1));start.setOnClickListener(v->action("start"));if(active){Button stop=Ui.button(this,"Stop",false);stop.setTextColor(Ui.RED);LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(dp(88),dp(52));sp.leftMargin=dp(10);controls.addView(stop,sp);stop.setOnClickListener(v->{action("stop");render();});}}
        View line=new View(this);line.setBackgroundColor(Ui.LINE);root.addView(line,new LinearLayout.LayoutParams(-1,dp(1)));
        LinearLayout nav=new LinearLayout(this);nav.setPadding(dp(12),dp(8),dp(12),dp(8));root.addView(nav);
        String[] names={"Run","Images","Studio","Settings"},icons={"run","images","studio","settings"};
        for(int i=0;i<4;i++){final int index=i;LinearLayout item=Ui.column(this);item.setGravity(Gravity.CENTER);item.setPadding(0,dp(7),0,dp(7));item.setBackground(Ui.shape(this,i==tab?0xff18382a:Ui.BG,0,16));nav.addView(item,new LinearLayout.LayoutParams(0,dp(62),1));item.addView(new Ui.Glyph(this,icons[i],i==tab?Ui.GREEN:Ui.MUTED),new LinearLayout.LayoutParams(dp(23),dp(23)));TextView label=Ui.label(this,names[i],11,i==tab?Ui.GREEN:Ui.MUTED);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2);lp.topMargin=dp(5);item.addView(label,lp);item.setContentDescription(names[i]+(i==tab?", selected":""));item.setFocusable(true);item.setOnClickListener(v->{if(tab!=index){tab=index;render();}});}
        Ui.enter(body);
    }
    private void heading(String eyebrow,String title,String description){TextView e=text(eyebrow.toUpperCase(Locale.ROOT),11);e.setTextColor(Ui.GREEN);e.setLetterSpacing(.14f);TextView t=text(title,32);t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));if(!description.isEmpty())text(description,14);}
    private LinearLayout card(){LinearLayout c=Ui.column(this);c.setPadding(dp(18),dp(18),dp(18),dp(18));c.setBackground(Ui.shape(this,Ui.SURFACE,Ui.LINE,24));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(14);body.addView(c,p);return c;}
    private void cardText(LinearLayout card,String title,String sub){TextView t=Ui.label(this,title,17,Ui.TEXT);t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));card.addView(t);if(!sub.isEmpty()){TextView d=Ui.label(this,sub,13,Ui.MUTED);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(7);card.addView(d,p);}}
    private void action(String name){Runnable r=actions.get(name);if(r!=null)r.run();}
    private void actionButton(String title,String key,boolean primary){Button b=Ui.button(this,title,primary);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(10);body.addView(b,p);b.setOnClickListener(v->action(key));}
    private void actionCard(String icon,String title,String sub,Runnable action){LinearLayout c=card();c.setOrientation(LinearLayout.HORIZONTAL);c.setGravity(Gravity.CENTER_VERTICAL);c.addView(new Ui.Glyph(this,icon,Ui.GREEN),new LinearLayout.LayoutParams(dp(26),dp(26)));LinearLayout words=Ui.column(this);LinearLayout.LayoutParams wp=new LinearLayout.LayoutParams(0,-2,1);wp.leftMargin=dp(16);wp.rightMargin=dp(6);c.addView(words,wp);cardText(words,title,sub);c.addView(Ui.label(this,"›",26,Ui.MUTED));c.setFocusable(true);c.setContentDescription(title+". "+sub);c.setOnClickListener(v->action.run());}
    private void toggle(String title,String description,String key,boolean fallback){LinearLayout c=card();Switch sw=new Switch(this);sw.setText(title);sw.setChecked(prefs.getBoolean(key,fallback));Ui.polish(sw);c.addView(sw,new LinearLayout.LayoutParams(-1,-2));c.addView(Ui.label(this,description,13,Ui.MUTED));sw.setOnCheckedChangeListener((b,on)->prefs.edit().putBoolean(key,on).apply());}
    private void slider(String title,String key,int min,int max,int step,int fallback,String suffix,String note){LinearLayout c=card();LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);c.addView(row);row.addView(Ui.label(this,title,15,Ui.TEXT),new LinearLayout.LayoutParams(0,-2,1));TextView val=Ui.label(this,prefs.getInt(key,fallback)+suffix,17,Ui.GREEN);row.addView(val);SeekBar bar=new SeekBar(this);bar.setMax((max-min)/step);bar.setProgress((Math.max(min,Math.min(max,prefs.getInt(key,fallback)))-min)/step);Ui.polish(bar);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(48));p.topMargin=dp(10);c.addView(bar,p);c.addView(Ui.label(this,note,12,Ui.MUTED));bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}public void onProgressChanged(SeekBar b,int n,boolean u){int value=min+n*step;prefs.edit().putInt(key,value).apply();val.setText(value+suffix);}});}
    private void runPage(){
        boolean active=prefs.getBoolean("sessionActive",false),smart=prefs.getBoolean("smart",true);
        boolean compact=getResources().getDisplayMetrics().heightPixels/getResources().getDisplayMetrics().density<700;
        heading("Your control center",active?"In focus.":compact?"Ready to scan.":"Ready when\nyou are.","Find the right control. Make every touch intentional.");
        LinearLayout hero=card();LinearLayout row=new LinearLayout(this);hero.addView(row);TextView status=Ui.label(this,active?"●  SESSION ACTIVE":"●  READY TO SCAN",11,Ui.GREEN);status.setLetterSpacing(.06f);row.addView(status,new LinearLayout.LayoutParams(0,-2,1));row.addView(Ui.label(this,"ON DEVICE",10,Ui.MUTED));hero.addView(new FocusPreview(this),new LinearLayout.LayoutParams(-1,dp(compact?90:130)));cardText(hero,smart?"Smart recognition":"Image matching",smart?"Text, appearance and your examples, working together.":"Find saved targets with shape and color matching.");
        LinearLayout modes=new LinearLayout(this);LinearLayout.LayoutParams mp=new LinearLayout.LayoutParams(-1,-2);mp.topMargin=dp(16);hero.addView(modes,mp);for(int i=0;i<2;i++){final boolean selected=i==0;Button mode=Ui.button(this,i==0?"Smart":"Image",smart==selected);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(48),1);if(i==0)p.rightMargin=dp(8);modes.addView(mode,p);mode.setOnClickListener(v->{prefs.edit().putBoolean("smart",selected).apply();if(TapService.instance!=null)TapService.instance.refreshTargets();render();});}
        toggle("Tap on detection","Off = preview only. Highlights show candidates without touching the screen.","tap",false);
        if(TapService.instance==null)actionCard("settings","Connect accessibility","Allow screen recognition and touch input.",()->action("access"));
        TextView footer=text("PRIVATE BY DESIGN · PROCESSED ON YOUR PHONE",10);footer.setGravity(Gravity.CENTER);footer.setPadding(0,dp(10),0,0);
    }
    private void imagesPage(){List<File> files=TargetStore.files(this);heading("Image library","Your targets.",files.size()+" of 100 images · zoom and crop before saving.");actionButton("+  Add an image","add",true);
        if(files.isEmpty()){LinearLayout c=card();cardText(c,"A clean slate","Add a screenshot, then crop the icon or button you want Image mode to find.");}
        int index=0;for(File f:files){index++;LinearLayout row=card();row.setOrientation(LinearLayout.HORIZONTAL);row.setGravity(Gravity.CENTER_VERTICAL);ImageView img=new ImageView(this);img.setImageBitmap(TargetStore.thumbnail(f));img.setScaleType(ImageView.ScaleType.FIT_CENTER);img.setBackground(Ui.shape(this,Ui.BG,0,12));img.setClipToOutline(true);row.addView(img,new LinearLayout.LayoutParams(dp(64),dp(64)));LinearLayout info=Ui.column(this);LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(0,-2,1);ip.leftMargin=dp(14);row.addView(info,ip);cardText(info,String.format(Locale.US,"Target %02d",index),"Saved image");Button remove=Ui.button(this,"×",false);remove.setTextSize(22);remove.setTextColor(Ui.RED);remove.setContentDescription("Delete target "+index);row.addView(remove,new LinearLayout.LayoutParams(dp(48),dp(48)));remove.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("Delete this target?").setNegativeButton("Keep",null).setPositiveButton("Delete",(d,w)->{if(!f.delete())toast("Could not remove target");else if(TapService.instance!=null)TapService.instance.refreshTargets();render();}).show());}
        actionCard("images","Find duplicates","Review 99–100% similar entries before merging.",()->action("merge"));if(!TargetStore.backups(this).isEmpty())actionButton("Undo last merge","undo",false);
    }
    private void studioPage(){heading("Learning studio","Teach what matters.","Good examples help. Counterexamples help just as much.");LinearLayout guide=card();cardText(guide,"Three clear labels","Skip / close · Do not click · Unsure");TextView hint=Ui.label(this,"Use Teach on the floating control to label the current screen.",13,Ui.MUTED);hint.setPadding(0,dp(12),0,0);guide.addView(hint);actionButton("+  Teach from a screenshot","teach",true);
        actionCard("studio","Teaching examples",SmartStore.load(this).size()+" / 100 saved · review or remove",()->action("examples"));actionCard("images","Use a saved target","Turn an image into a labeled example.",()->action("teachTarget"));actionCard("run","Review last touch","Tell ImageTap whether the result was correct.",()->action("review"));actionCard("settings","Decision history","See the evidence behind recent decisions.",()->action("history"));actionCard("run","Screen regions",RegionStore.load(this).size()+" areas · accuracy and exclusions",()->action("regions"));
    }
    private void settingsPage(){heading("Fine-tune","Make it yours.","Simple controls. Clear limits.");text("RECOGNITION",11).setLetterSpacing(.12f);
        slider("Smart decision score","decisionThreshold",75,100,1,85," / 100","Evidence strength, not probability. Smart mode checks two stable frames.");slider("Image similarity","similarity",75,100,1,96,"%","Image mode only. Start at 90–94%; 100% requires exact pixels.");slider("Tap delay","delayMs",0,5000,10,0," ms","0 adds no delay in Image mode. Smart mode waits at least one second and checks the outcome.");toggle("Screen regions","Use global accuracy areas and do-not-scan zones.","useRegions",true);actionButton("Edit screen regions","regions",false);toggle("Repeat visible targets","Image mode only. Repeat while a match stays on screen.","repeat",true);toggle("Two-frame confirmation","Image mode only. Smart mode always checks stability.","confirm",false);
        text("APPEARANCE",11).setLetterSpacing(.12f);toggle("Live focus guides","Green brackets show scan regions and detected candidates.","focusGuides",true);toggle("Touch pulse","A fading ring marks a completed touch gesture.","touchPulse",true);toggle("Reduce motion","Still highlights and a brief touch mark replace animation.","reduceMotion",false);
        text("SESSION",11).setLetterSpacing(.12f);actionCard("settings","Launch app",prefs.getString("appName","None selected"),()->action("launch"));actionButton("Accessibility settings","access",false);actionButton("App & battery settings","battery",false);actionButton("Delete teaching data & history","clear",false);text("ImageTap_UI_Proto_1\nAndroid can limit protected captures or suspend the service. Temporary capture errors retry automatically.",12);
    }
    private void registerActions(){
        actions.put("add",()-> { startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE),1); });
        actions.put("merge",()->{if(duplicateTool==null)duplicateTool=new DuplicateTool(this,this::render);duplicateTool.open();});
        actions.put("undo",()->{try{TargetStore.undoMerge(this);if(TapService.instance!=null)TapService.instance.refreshTargets();render();toast("Merged images restored.");}catch(Exception e){toast(e.getMessage());}});
        actions.put("launch",this::chooseApp);
        actions.put("regions",this::showRegions);
        actions.put("access",()->new AlertDialog.Builder(this).setTitle("Allow screen matching and taps")
            .setMessage("ImageTap uses Accessibility to read on-screen button labels, capture the screen and send taps. OCR and teaching run locally. Teaching examples and the latest attempted-tap screenshot stay on this phone until deleted. Nothing is uploaded. Enable “ImageTap 7 smart recognition” on the next screen. You can turn it off there at any time.")
            .setPositiveButton("Open settings",(d,w)->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))).setNegativeButton("Cancel",null).show());
        actions.put("start",()->{
            if(!prefs.getBoolean("smart",true)&&TargetStore.files(this).isEmpty()){toast("Add at least one target image.");return;}
            String pkg=prefs.getString("app","");
            if(TapService.instance==null){toast("Enable ImageTap 7 in Accessibility settings first.");return;}
            Intent launch=pkg.isEmpty()?null:getPackageManager().getLaunchIntentForPackage(pkg);
            if(TapService.instance.startSession()){
                if(launch!=null)startActivity(launch);
                else startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            }
        });
        actions.put("stop",()->{if(TapService.instance!=null)TapService.instance.stopSession("Stopped");else prefs.edit().putBoolean("sessionActive",false).commit();});
        actions.put("battery",()->startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+getPackageName()))));
        actions.put("teach",()->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE),7));
        actions.put("examples",this::manageExamples);
        actions.put("teachTarget",()->{List<File> files=TargetStore.files(this);if(files.isEmpty()){toast("Add a target first.");return;}String[] labels=new String[files.size()];for(int i=0;i<labels.length;i++)labels[i]="Target "+(i+1);new AlertDialog.Builder(this).setTitle("Choose a target to label").setItems(labels,(d,i)->{try{Bitmap b=TargetStore.load(files.get(i));if(b==null)throw new IOException("Cannot read image");SmartStore.writeBitmap(SmartStore.frame(this),b);b.recycle();startActivity(new Intent(this,TeachActivity.class).putExtra("cropped",true));}catch(Exception e){toast(e.getMessage());}}).show();});
        actions.put("review",()->{if(!SmartStore.attempted(this).isFile()){toast("No Smart-mode tap has been attempted yet.");return;}new AlertDialog.Builder(this).setTitle("What happened after the last tap?").setItems(new String[]{"Correct dismissal","Wrong click / navigation","Unclear / no effect","Label a button in that screenshot"},(d,i)->{if(i<3){String[] outcomes={"Correct dismissal","Wrong click / navigation","Unclear / no effect"};SmartStore.log(this,"User feedback",outcomes[i]);try{long at=prefs.getLong("attemptAt",0);if(at==0||prefs.getLong("feedbackAt",-1)==at){toast("Feedback recorded; this attempt is already labeled or has no saved bounds.");return;}Bitmap b=BitmapFactory.decodeFile(SmartStore.attempted(this).getPath());if(b==null)throw new IOException("Screenshot unavailable");try{int x=prefs.getInt("attemptX",0),y=prefs.getInt("attemptY",0);SmartStore.save(this,b,new Rect(x,y,x+prefs.getInt("attemptW",0),y+prefs.getInt("attemptH",0)),new String[]{"Skip / close","Do not click","Unsure"}[i],i==0);}finally{b.recycle();}prefs.edit().putLong("feedbackAt",at).apply();toast("Feedback saved as a teaching example.");render();}catch(Exception e){toast("Feedback recorded, but example could not be saved: "+e.getMessage());}}else startActivity(new Intent(this,TeachActivity.class).putExtra("attempt",true));}).show();});
        actions.put("history",()->{org.json.JSONArray a=SmartStore.history(this);StringBuilder report=new StringBuilder("Local diagnostic history (latest 100 events). Automated observations are not verified success.\n\n");for(int i=a.length()-1;i>=0;i--){org.json.JSONObject j=a.optJSONObject(i);if(j!=null)report.append(android.text.format.DateFormat.format("MM-dd HH:mm:ss",j.optLong("time"))).append(" • ").append(j.optString("action")).append("\n").append(j.optString("detail")).append("\n\n");}TextView t=new TextView(this);t.setPadding(24,20,24,20);t.setText(report);t.setTextIsSelectable(true);ScrollView scroll=new ScrollView(this);scroll.addView(t);new AlertDialog.Builder(this).setTitle("Why ImageTap acted").setView(scroll).setPositiveButton("Close",null).show();});
        actions.put("clear",()->new AlertDialog.Builder(this).setTitle("Delete teaching data?").setMessage("Removes all teaching examples, review screenshots and diagnostic history. Saved image targets and regions remain.").setNegativeButton("Cancel",null).setPositiveButton("Delete",(d,w)->{try{if(TapService.instance!=null)TapService.instance.stopSession("Deleting teaching data");for(File f:SmartStore.folder(this).listFiles())java.nio.file.Files.deleteIfExists(f.toPath());java.nio.file.Files.deleteIfExists(SmartStore.frame(this).toPath());render();}catch(Exception e){toast(e.getMessage());}}).show());
    }
    private void manageExamples(){
        List<SmartStore.Example> examples=SmartStore.load(this);if(examples.isEmpty()){toast("No examples yet. Use Teach from a screenshot or the floating TEACH button.");return;}
        LinearLayout list=new LinearLayout(this);list.setOrientation(LinearLayout.VERTICAL);ScrollView scroll=new ScrollView(this);scroll.addView(list);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Teaching examples").setView(scroll).setPositiveButton("Done",null).create();
        for(SmartStore.Example e:examples){LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);list.addView(row);ImageView img=new ImageView(this);img.setImageBitmap(TargetStore.thumbnail(e.image));img.setScaleType(ImageView.ScaleType.FIT_CENTER);row.addView(img,new LinearLayout.LayoutParams(dp(64),dp(60)));TextView name=new TextView(this);name.setText(e.label+(e.location?" • location learned":""));row.addView(name,new LinearLayout.LayoutParams(0,-2,1));Button delete=new Button(this);delete.setText("Delete");row.addView(delete);delete.setOnClickListener(v->{try{SmartStore.remove(this,e);dialog.dismiss();render();manageExamples();}catch(Exception ex){toast(ex.getMessage());}});}dialog.show();Ui.polish(list);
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
        });setContentView(regionEditor);regionEditor.setBackgroundColor(Ui.BG);Ui.polish(regionEditor);Ui.enter(regionEditor);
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
        Button cancel=new Button(this);cancel.setText("Cancel");layout.addView(cancel);cancel.setOnClickListener(v->{b.recycle();cropBitmap=null;render();});setContentView(layout);layout.setBackgroundColor(Ui.BG);Ui.polish(layout);Ui.enter(layout);
    }
}
