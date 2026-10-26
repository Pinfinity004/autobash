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
    private boolean actionCollectionOpen;private boolean radialOpen;private OrbitMenu orbit;private int tab=0,imagePage=0;private final Map<String,Runnable> actions=new HashMap<>();
    private RegionEditor regionEditor;private DuplicateTool duplicateTool;
    private boolean quickFlow;private CropView activeCrop;private Bitmap cropBitmap; private LinearLayout body; private android.content.SharedPreferences prefs;
    private int dp(int n) { return Math.round(n*getResources().getDisplayMetrics().density); }
    private TextView text(String s,int size){TextView t=Ui.label(this,s,size,size>=18?Ui.TEXT:Ui.MUTED);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(12);body.addView(t,p);return t;}
    private void button(String label,Runnable click){Button b=Ui.button(this,label,false);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(10);body.addView(b,p);b.setOnClickListener(v->click.run());}
    private void toast(String s) { Toast.makeText(this,s,Toast.LENGTH_LONG).show(); }
    @Override public void onCreate(Bundle b) { super.onCreate(b);Ui.window(this);if(b!=null){tab=b.getInt("tab",0);radialOpen=b.getBoolean("radialOpen",false);actionCollectionOpen=b.getBoolean("actionCollectionOpen",false);}prefs=getSharedPreferences("config",0);prefs.edit().putBoolean("smart",false).apply();quickFlow=getIntent().getBooleanExtra("quickSave",false);CropDraft retained=(CropDraft)getLastNonConfigurationInstance();if(retained!=null){quickFlow=retained.quick;cropBitmap=retained.bitmap;activeCrop=new CropView(this,cropBitmap);activeCrop.selection.set(retained.selection);activeCrop.edits.addAll(retained.edits);}else if(quickFlow){cropBitmap=BitmapFactory.decodeFile(new File(getCacheDir(),"quick-save.png").getPath());new File(getCacheDir(),"quick-save.png").delete();} }
    static final class CropDraft {final Bitmap bitmap;final RectF selection;final java.util.List<CropView.MaskEdit> edits;final boolean quick;CropDraft(Bitmap b,CropView view,boolean quick){bitmap=b;selection=view==null?new RectF():new RectF(view.selection);edits=view==null?new ArrayList<>():new ArrayList<>(view.edits);this.quick=quick;}}
    @Override public Object onRetainNonConfigurationInstance(){return cropBitmap==null?null:new CropDraft(cropBitmap,activeCrop,quickFlow);}
    @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putBoolean("actionCollectionOpen",actionCollectionOpen);b.putInt("tab",tab);b.putBoolean("radialOpen",radialOpen);}
    @Override protected void onDestroy(){if(duplicateTool!=null)duplicateTool.close();if(quickFlow&&isFinishing()&&TapService.instance!=null)TapService.instance.quickSaveClosed();super.onDestroy();}
    @Override protected void onResume() { super.onResume();if(TapService.instance!=null)TapService.instance.editorOpen=true; if(regionEditor!=null)return; if(cropBitmap!=null)showCrop(cropBitmap);else render(); }
    @Override protected void onPause(){super.onPause();if(TapService.instance!=null){TapService.instance.editorOpen=false;TapService.instance.applyLauncherPreference();}}
    private void render(){
        registerActions();orbit=null;NerveSurface surface=new NerveSurface(this,tab==0);LinearLayout root=Ui.column(this);surface.addView(root,new android.widget.FrameLayout.LayoutParams(-1,-1));setContentView(surface);
        LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);header.setPadding(dp(24),dp(16),dp(24),dp(12));root.addView(header);
        BrainView logo=new BrainView(this,false);logo.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);logo.setContentDescription("AutoBash home");logo.setFocusable(true);logo.setOnClickListener(v->{tab=0;render();});header.addView(logo,new LinearLayout.LayoutParams(dp(34),dp(34)));
        TextView brand=Ui.label(this,"AutoBash",24,Ui.TEXT);brand.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(0,-2,1);bp.leftMargin=dp(10);header.addView(brand,bp);
        TextView tag=Ui.label(this,"6.8",10,Ui.CREAM);tag.setLetterSpacing(.1f);tag.setPadding(dp(10),dp(7),dp(10),dp(7));tag.setBackground(Ui.shape(this,0xff24334a,0,10));header.addView(tag);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setVerticalScrollBarEnabled(false);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));body=Ui.column(this);body.setPadding(dp(24),dp(18),dp(24),dp(24));scroll.addView(body);
        if(tab==0)runPage();else if(tab==1){if(actionCollectionOpen)imagesPage();else actionsPage();}else if(tab==2)studioPage();else settingsPage();
        if(tab==0){LinearLayout controls=new LinearLayout(this);controls.setPadding(dp(24),dp(10),dp(24),dp(12));root.addView(controls);boolean active=prefs.getBoolean("sessionActive",false);Button start=Ui.button(this,active?"Restart session":"Start session",true);controls.addView(start,new LinearLayout.LayoutParams(0,dp(52),1));start.setOnClickListener(v->action("start"));if(active){Button stop=Ui.button(this,"Stop",false);stop.setTextColor(Ui.RED);LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(dp(88),dp(52));sp.leftMargin=dp(10);controls.addView(stop,sp);stop.setOnClickListener(v->{action("stop");render();});}}
        View line=new View(this);line.setBackgroundColor(Ui.LINE);root.addView(line,new LinearLayout.LayoutParams(-1,dp(1)));
        LinearLayout nav=new LinearLayout(this);nav.setPadding(dp(12),dp(8),dp(12),dp(8));root.addView(nav);
        String[] names={"Home","Actions","Regions","Settings"},icons={"run","images","studio","settings"};
        for(int i=0;i<4;i++){final int index=i;LinearLayout item=Ui.column(this);item.setGravity(Gravity.CENTER);item.setPadding(0,dp(7),0,dp(7));item.setBackground(Ui.shape(this,i==tab?0xff24334a:Ui.BG,0,16));nav.addView(item,new LinearLayout.LayoutParams(0,dp(62),1));item.addView(new Ui.Glyph(this,icons[i],i==tab?Ui.CREAM:Ui.MUTED),new LinearLayout.LayoutParams(dp(23),dp(23)));TextView label=Ui.label(this,names[i],11,i==tab?Ui.CREAM:Ui.MUTED);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2);lp.topMargin=dp(5);item.addView(label,lp);item.setContentDescription(names[i]+(i==tab?", selected":""));item.setFocusable(true);item.setOnClickListener(v->{if(tab!=index){tab=index;render();}});}
        Ui.enter(body);
    }
    private void heading(String eyebrow,String title,String description){TextView e=text(eyebrow.toUpperCase(Locale.ROOT),11);e.setTextColor(Ui.CREAM);e.setLetterSpacing(.14f);TextView t=text(title,32);t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));if(!description.isEmpty())text(description,14);}
    private LinearLayout card(){LinearLayout c=Ui.column(this);c.setPadding(dp(18),dp(18),dp(18),dp(18));c.setBackground(Ui.shape(this,Ui.SURFACE,Ui.LINE,24));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(14);body.addView(c,p);return c;}
    private void cardText(LinearLayout card,String title,String sub){TextView t=Ui.label(this,title,17,Ui.TEXT);t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));card.addView(t);if(!sub.isEmpty()){TextView d=Ui.label(this,sub,13,Ui.MUTED);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(7);card.addView(d,p);}}
    private void action(String name){Runnable r=actions.get(name);if(r!=null)r.run();}
    private void actionButton(String title,String key,boolean primary){Button b=Ui.button(this,title,primary);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(10);body.addView(b,p);b.setOnClickListener(v->action(key));}
    private void actionCard(String icon,String title,String sub,Runnable action){LinearLayout c=card();c.setOrientation(LinearLayout.HORIZONTAL);c.setGravity(Gravity.CENTER_VERTICAL);c.addView(new Ui.Glyph(this,icon,Ui.GREEN),new LinearLayout.LayoutParams(dp(26),dp(26)));LinearLayout words=Ui.column(this);LinearLayout.LayoutParams wp=new LinearLayout.LayoutParams(0,-2,1);wp.leftMargin=dp(16);wp.rightMargin=dp(6);c.addView(words,wp);cardText(words,title,sub);c.addView(Ui.label(this,"›",26,Ui.MUTED));c.setFocusable(true);c.setContentDescription(title+". "+sub);c.setOnClickListener(v->action.run());}
    private void toggle(String title,String description,String key,boolean fallback){LinearLayout c=card();Switch sw=new ActiveSwitch(this);sw.setText(title);sw.setChecked(prefs.getBoolean(key,fallback));Ui.polish(sw);c.addView(sw,new LinearLayout.LayoutParams(-1,-2));c.addView(Ui.label(this,description,13,Ui.MUTED));sw.setOnCheckedChangeListener((b,on)->prefs.edit().putBoolean(key,on).apply());}
    private String valueLabel(String key,int value,String suffix){return key.equals("pulseMs")?String.format(Locale.US,"%.1f s",value/1000.0):value+suffix;}
    private void slider(String title,String key,int min,int max,int step,int fallback,String suffix,String note){LinearLayout c=card();LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);c.addView(row);row.addView(Ui.label(this,title,15,Ui.TEXT),new LinearLayout.LayoutParams(0,-2,1));TextView val=Ui.label(this,valueLabel(key,prefs.getInt(key,fallback),suffix),17,Ui.GREEN);row.addView(val);SeekBar bar=new SeekBar(this);bar.setMax((max-min)/step);bar.setProgress((Math.max(min,Math.min(max,prefs.getInt(key,fallback)))-min)/step);Ui.polish(bar);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(48));p.topMargin=dp(10);c.addView(bar,p);c.addView(Ui.label(this,note,12,Ui.MUTED));bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}public void onProgressChanged(SeekBar b,int n,boolean u){int value=min+n*step;prefs.edit().putInt(key,value).apply();val.setText(valueLabel(key,value,suffix));}});}
    private void runPage(){
        boolean active=prefs.getBoolean("sessionActive",false);boolean paused=prefs.getBoolean("sessionPaused",false);
        LinearLayout state=new LinearLayout(this);state.setGravity(Gravity.CENTER_VERTICAL);body.addView(state);
        TextView status=Ui.label(this,active?(paused?"●  PAUSED":"●  SESSION ACTIVE"):"●  READY",11,Ui.GREEN);status.setLetterSpacing(.1f);state.addView(status,new LinearLayout.LayoutParams(0,-2,1));state.addView(Ui.label(this,"ON DEVICE",10,Ui.MUTED));
        TextView hint=Ui.label(this,"",12,Ui.MUTED);hint.setGravity(Gravity.CENTER);
        orbit=new OrbitMenu(this,radialOpen,index->{tab=index;render();},()->PresetEditor.open(this,this::render),open->{radialOpen=open;hint.setText(open?"Choose a destination · tap brain to close":"Tap the brain to open your controls");});body.addView(orbit,new LinearLayout.LayoutParams(-1,dp(getResources().getDisplayMetrics().heightPixels/getResources().getDisplayMetrics().density<700?260:280)));body.addView(hint,new LinearLayout.LayoutParams(-1,dp(34)));
        LinearLayout summary=card();summary.setOrientation(LinearLayout.HORIZONTAL);summary.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout collection=Ui.column(this);TextView name=Ui.label(this,"All action collections",16,Ui.CREAM);name.setMaxLines(1);name.setEllipsize(android.text.TextUtils.TruncateAt.END);collection.addView(name);collection.addView(Ui.label(this,TargetStore.allActiveFiles(this).size()+" active targets across actions",12,Ui.MUTED));summary.addView(collection,new LinearLayout.LayoutParams(0,-2,1));TextView pulse=Ui.label(this,String.format(Locale.US,"%.1f s",prefs.getInt("pulseMs",1000)/1000.0),18,Ui.CREAM);LinearLayout pulseInfo=Ui.column(this);pulseInfo.setGravity(Gravity.END);pulseInfo.addView(pulse);pulseInfo.addView(Ui.label(this,"SCAN PULSE",9,Ui.MUTED));summary.addView(pulseInfo);summary.setContentDescription("Open action collections");summary.setFocusable(true);summary.setOnClickListener(v->{tab=1;actionCollectionOpen=false;render();});
        toggle("Actions on detection","Off previews matches. On performs the selected target’s action after verification.","tap",false);
        
    }
    private void actionsPage(){
        heading("Detection rules","Choose an action.","Each action keeps its own images and three presets. All active collections are scanned together.");
        ActionType[] types=ActionType.values();for(int i=0;i<types.length;i+=2){LinearLayout row=new LinearLayout(this);LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,-2);rp.bottomMargin=dp(12);body.addView(row,rp);for(int j=i;j<Math.min(i+2,types.length);j++){final ActionType a=types[j];Context scope=ActionType.scope(this,a);LinearLayout tile=Ui.column(this);tile.setPadding(dp(16),dp(18),dp(12),dp(18));tile.setBackground(Ui.shape(this,Ui.SURFACE,Ui.LINE,20));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(118),1);if(j==i)lp.rightMargin=dp(10);row.addView(tile,lp);String symbol=a==ActionType.TAP?"◎":a==ActionType.LEFT?"←":a==ActionType.RIGHT?"→":a==ActionType.UP?"↑":a==ActionType.DOWN?"↓":a==ActionType.BACK?"↶":"⌂";tile.addView(Ui.label(this,symbol,26,Ui.GREEN));TextView label=Ui.label(this,a.label,16,Ui.CREAM);tile.addView(label);tile.addView(Ui.label(this,TargetStore.activeFiles(scope).size()+" active · 3 presets",11,Ui.MUTED));tile.setFocusable(true);tile.setContentDescription(a.label+", "+TargetStore.activeFiles(scope).size()+" active images. Open collection.");tile.setOnClickListener(v->{ActionType.select(this,a);actionCollectionOpen=true;imagePage=0;render();});}if(i+1==types.length)row.addView(new View(this),new LinearLayout.LayoutParams(0,dp(118),1));}
    }
    private void imagesPage(){button("‹ All actions",()->{actionCollectionOpen=false;render();});List<File> files=TargetStore.files(this);TextView title=text(ActionType.selected(this).label+" targets",26);title.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));TextView summary=text(PresetStore.name(this,PresetStore.active(this))+" · "+files.size()+" / 500 · "+TargetStore.activeFiles(this).size()+" active",12);summary.setMaxLines(1);summary.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout toolbar=new LinearLayout(this);LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(-1,dp(48));tp.bottomMargin=dp(16);body.addView(toolbar,tp);Button add=Ui.button(this,"+ Add image",true),presets=Ui.button(this,"Presets",false);LinearLayout.LayoutParams addParams=new LinearLayout.LayoutParams(0,-1,1);addParams.rightMargin=dp(8);toolbar.addView(add,addParams);toolbar.addView(presets,new LinearLayout.LayoutParams(0,-1,1));add.setOnClickListener(v->action("add"));presets.setOnClickListener(v->PresetEditor.open(this,()->{imagePage=0;render();}));
        if(files.isEmpty()){LinearLayout c=card();cardText(c,"A clean slate","Add a screenshot, then crop the object that should trigger this action.");}
        imagePage=Math.max(0,Math.min(imagePage,(Math.max(1,files.size())-1)/30));int start=imagePage*30;TargetGrid.add(this,body,files,start,Math.min(files.size(),start+30),this::render);
        if(files.size()>30){if(imagePage>0)button("Previous 30",()->{imagePage--;render();});if((imagePage+1)*30<files.size())button("Next 30",()->{imagePage++;render();});}
        actionCard("images","Find duplicates","Review 80–100% similar entries before merging.",()->action("merge"));if(!TargetStore.backups(this).isEmpty())actionButton("Undo last merge","undo",false);
    }
    private void studioPage(){heading("Screen layout","Focus your scan.","Global areas apply to every saved image.");actionCard("run","Screen regions",RegionStore.load(this).size()+" areas · accuracy and exclusions",()->action("regions"));LinearLayout c=card();cardText(c,"Small symbols, cleaner matches","Use Quick save on the floating control. Crop tightly, then erase the background or keep a freehand shape. Transparent pixels are ignored. For tiny icons, keep their original screenshot resolution.");}
    private void settingsPage(){heading("Fine-tune","Make it yours.","Simple controls. Clear limits.");text("RECOGNITION",11).setLetterSpacing(.12f);
        slider("Scan pulse","pulseMs",100,10000,100,1000," ms","0.1–10 s requested interval. Android screenshot limits may slow captures. Minimum time between scan starts; heavy libraries take longer. Every captured frame checks all active images. The interval stretches if processing takes longer.");toggle("Fast candidate search","Find likely locations first, then verify in detail. Keeps accuracy and two-frame confirmation. Turn off to compare with the slower full-screen method.","hybridSearch",true);toggle("Search alternate sizes","Off checks the expected screenshot-calibrated size. On adds a slower multi-size pass for every unmatched image.","alternateSizes",false);slider("Image similarity","similarity",75,100,1,96,"%","100% requires exact retained pixels. Try 90–94% for changing backgrounds.");slider("Action delay","delayMs",0,5000,10,0," ms","Minimum interval between actions; scans still follow the pulse slider.");toggle("Swipe from screen centre","On uses the detected image only as a trigger and swipes from the centre. Off starts the swipe at the matched object.","swipeFromCentre",false);slider("Swipe duration","swipeMs",150,1000,50,350," ms","Duration of a swipe starting at the matched object. Swipes stay inside the display and avoid the floating controls.");slider("Swipe distance","swipePercent",10,70,5,35,"%","Percentage of screen width or height. Near an edge, the gesture is shortened.");slider("Touch duration","pressMs",40,250,10,100," ms","How long the finger stays down. Default 100 ms; try 150–200 ms if the game ignores completed gestures.");toggle("Screen regions","Use global accuracy areas and do-not-scan zones.","useRegions",true);actionButton("Edit screen regions","regions",false);toggle("Repeat visible targets","Repeat while a match stays on screen, including a still screen.","repeat",true);toggle("Two-frame confirmation","Require the same target in two scans before performing its action.","confirm",true);
        text("APPEARANCE",11).setLetterSpacing(.12f);toggle("Detailed launcher","On shows the full console. Off shows a draggable brain with Stop × in the centre. Applies when you return to the session.","detailedLauncher",true);toggle("Live focus guides","Green brackets show scan regions and detected candidates.","focusGuides",true);toggle("Action effects","Tap rings, directional swipe sparks, Back chevrons and a Home outline mark accepted actions.","touchPulse",true);toggle("Reduce motion","Stops ambient nerve pulses and menu animation; keeps static status and touch marks.","reduceMotion",false);
        text("SESSION",11).setLetterSpacing(.12f);actionCard("settings","Launch app",prefs.getString("appName","None selected"),()->action("launch"));actionButton("Accessibility settings","access",false);actionButton("App & battery settings","battery",false);text("AutoBash\nAndroid can limit protected captures or suspend the service. Temporary capture errors retry automatically.",12);
    }
    private void registerActions(){
        actions.put("add",()-> { startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE),1); });
        actions.put("merge",()->{if(duplicateTool==null)duplicateTool=new DuplicateTool(this,this::render);duplicateTool.open();});
        actions.put("undo",()->{try{TargetStore.undoMerge(this);if(TapService.instance!=null)TapService.instance.refreshTargets();render();toast("Merged images restored.");}catch(Exception e){toast(e.getMessage());}});
        actions.put("launch",this::chooseApp);
        actions.put("regions",this::showRegions);
        actions.put("access",()->new AlertDialog.Builder(this).setTitle("Allow screen matching and actions")
            .setMessage("AutoBash captures screenshots and matches your saved images locally. It sends taps, swipes, Back or Home only when Actions on detection is enabled. Enable AutoBash recognition on the next screen. Use Stop to end the session.")
            .setPositiveButton("Open settings",(d,w)->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))).setNegativeButton("Cancel",null).show());
        actions.put("start",()->{
            if(TargetStore.allActiveFiles(this).isEmpty()){toast("Add or enable at least one target image.");return;}
            String pkg=prefs.getString("app","");
            if(TapService.instance==null){action("access");return;}
            Intent launch=pkg.isEmpty()?null:getPackageManager().getLaunchIntentForPackage(pkg);
            if(TapService.instance.startSession()){
                if(launch!=null)startActivity(launch);
                else startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            }
        });
        actions.put("stop",()->{if(TapService.instance!=null)TapService.instance.stopSession("Stopped");else prefs.edit().putBoolean("sessionActive",false).commit();});
        actions.put("battery",()->startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+getPackageName()))));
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
    @Override public void onBackPressed() { if(orbit!=null&&orbit.isOpen()){orbit.setOpen(false,true);}else if(regionEditor!=null){regionEditor.cancel();}else if(cropBitmap!=null){cropBitmap.recycle();cropBitmap=null;activeCrop=null;if(quickFlow)finish();else render();}else if(tab==1&&actionCollectionOpen){actionCollectionOpen=false;render();}else super.onBackPressed(); }
    private void showCrop(Bitmap b) {
        cropBitmap=b;
        LinearLayout layout=new LinearLayout(this);layout.setOrientation(LinearLayout.VERTICAL);layout.setPadding(dp(12),dp(24),dp(12),dp(16));
        Button destination=Ui.button(this,"Save to: "+ActionType.selected(this).label+" · "+PresetStore.name(this,PresetStore.active(this)),false);layout.addView(destination);destination.setOnClickListener(v->{String[] names=new String[ActionType.values().length];for(int i=0;i<names.length;i++)names[i]=ActionType.values()[i].label;new AlertDialog.Builder(this).setTitle("Choose action for this image").setItems(names,(d,i)->{ActionType.select(this,ActionType.values()[i]);destination.setText("Save to: "+names[i]+" · "+PresetStore.name(this,PresetStore.active(this)));}).show();});
        TextView title=new TextView(this);title.setText("Pinch up to 48×. Select any rectangle. Lasso keeps an outline; Erase removes background. Masked pixels are ignored. Undo reverses mask edits.");title.setPadding(0,dp(12),0,dp(12));layout.addView(title);
        CropView crop=activeCrop!=null&&activeCrop.bitmap==b?activeCrop:new CropView(this,b);activeCrop=crop;if(crop.getParent()!=null)((ViewGroup)crop.getParent()).removeView(crop);layout.addView(crop,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout tools=new LinearLayout(this);layout.addView(tools);
        Button minus=new Button(this);minus.setText("−");tools.addView(minus,new LinearLayout.LayoutParams(0,-2,1));minus.setOnClickListener(v->crop.zoom(1/1.5f));
        Button plus=new Button(this);plus.setText("+");tools.addView(plus,new LinearLayout.LayoutParams(0,-2,1));plus.setOnClickListener(v->crop.zoom(1.5f));
        Button reset=new Button(this);reset.setText("Fit");tools.addView(reset,new LinearLayout.LayoutParams(0,-2,1));reset.setOnClickListener(v->crop.resetView());
        ToggleButton move=new ActiveToggle(this);move.setTextOff("Select");move.setTextOn("Move");move.setChecked(false);tools.addView(move,new LinearLayout.LayoutParams(0,-2,1));move.setOnCheckedChangeListener((v,on)->crop.setPanMode(on));
        LinearLayout masks=new LinearLayout(this);layout.addView(masks);
        for(String mode:new String[]{"Rectangle","Lasso","Erase","Restore"}){Button tool=Ui.button(this,mode,false);tool.setTextSize(11);masks.addView(tool,new LinearLayout.LayoutParams(0,dp(48),1));tool.setOnClickListener(v->{move.setChecked(false);crop.setTool(mode);title.setText(mode+" selected · pinch to zoom; Move pans. Transparent areas are ignored.");});}
        LinearLayout brushRow=new LinearLayout(this);layout.addView(brushRow);TextView brush=Ui.label(this,"Brush 8 px",12,Ui.MUTED);brushRow.addView(brush);SeekBar brushSize=new SeekBar(this);brushSize.setMax(31);brushSize.setProgress(7);brushRow.addView(brushSize,new LinearLayout.LayoutParams(0,dp(40),1));brushSize.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}public void onProgressChanged(SeekBar b,int n,boolean u){crop.brushSize=n+1;brush.setText("Brush "+(n+1)+" px");}});Button undo=Ui.button(this,"Undo",false);brushRow.addView(undo);undo.setOnClickListener(v->crop.undoMask());
        Switch sourceScale=new ActiveSwitch(this);sourceScale.setText("Remember full screenshot width");sourceScale.setChecked(quickFlow);sourceScale.setEnabled(b.getWidth()>=200);layout.addView(sourceScale);
        Button save=new Button(this);save.setText("Save target");layout.addView(save);save.setOnClickListener(v->{try {Bitmap cut=crop.crop();File saved=TargetStore.save(this,cut);if(sourceScale.isChecked()&&b.getWidth()>=200)new TargetOptions(true,b.getWidth(),null,"").save(this,saved);if(TapService.instance!=null)TapService.instance.refreshTargets();if(cut!=b)cut.recycle();b.recycle();cropBitmap=null;activeCrop=null;if(quickFlow)finish();else render();}catch(Exception e){toast(e.getMessage());}});
        Button cancel=new Button(this);cancel.setText("Cancel");layout.addView(cancel);cancel.setOnClickListener(v->{b.recycle();cropBitmap=null;activeCrop=null;if(quickFlow)finish();else render();});setContentView(layout);layout.setBackgroundColor(Ui.BG);Ui.polish(layout);Ui.enter(layout);
    }
}
