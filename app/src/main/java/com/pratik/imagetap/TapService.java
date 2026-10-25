package com.pratik.imagetap;

import android.accessibilityservice.*;
import android.app.KeyguardManager;
import android.content.*;
import android.graphics.*;
import android.hardware.HardwareBuffer;
import android.os.*;
import android.view.*;
import android.view.accessibility.*;
import android.widget.*;
import java.io.File;
import java.util.*;
import java.util.concurrent.*;
import org.opencv.core.Mat;
import org.opencv.core.Core;

public class TapService extends AccessibilityService {
    public static TapService instance;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private WindowManager wm; private LinearLayout panel; private TextView status;
    private volatile boolean running; private volatile int generation;
    private SharedPreferences prefs;private boolean visionReady;
    // Native objects are used/released only by the recognition worker.
    private final LinkedHashMap<String,Mat> templateCache=new LinkedHashMap<>(16,.75f,true);
    private final Map<String,VisionMatcher.Hit> tracking=new HashMap<>();
    private long cacheBytes;

    private boolean quickRequested;
    public boolean editorOpen;
    private FocusOverlay marker;
    private ProgressBar pulseProgress;
    private Runnable pulseTick;private TextView pulseLabel;
    private int pulseMs=1000;
    private boolean actual,repeat,requireConfirmation,gesturePending; private double maxError;
    private String regionJson="[]";private boolean useRegions;
    private int delayMs,batchSize=4,failures,confirmId=-1,confirmX,confirmY,confirmCount;
    private long lastCapture=-1000,lastTap=-1,taps,gestureStarted;
    private int attempt; private Runnable pendingCapture,watchdog;
    private Future<?> work;private final CaptureGate captureGate=new CaptureGate();
    private final BitSet sweep=new BitSet();private long sweepStart;private String coverage="";
    private final List<File> targets=new ArrayList<>(); private TargetSchedule schedule;
    private boolean[] latched; private int[] missing;
    @Override protected void onServiceConnected(){
        instance=this;wm=(WindowManager)getSystemService(WINDOW_SERVICE);prefs=getSharedPreferences("config",0);
        try{System.loadLibrary("opencv_java4");Core.setNumThreads(2);visionReady=true;}catch(UnsatisfiedLinkError|RuntimeException e){visionReady=false;}
        // Resume only a session previously started by the user and not explicitly stopped.
        if(prefs.getBoolean("sessionActive",false))startSession();
    }
    @Override public void onAccessibilityEvent(AccessibilityEvent event){}
    @Override public void onInterrupt(){if(running){setStatus("Interrupted • retrying");next(generation,1000);}}
    @Override public void onDestroy(){endLoop();try{worker.execute(()->{for(Mat m:templateCache.values())m.release();templateCache.clear();tracking.clear();});}catch(RejectedExecutionException ignored){}worker.shutdown();if(instance==this)instance=null;super.onDestroy();}
    private void setStatus(String value){if(status!=null)status.setText(value);}
    private boolean current(int token){return running&&generation==token;}
    private String screenWaitReason(){
        if(!((PowerManager)getSystemService(POWER_SERVICE)).isInteractive())return "Waiting • screen is off";
        if(((KeyguardManager)getSystemService(KEYGUARD_SERVICE)).isKeyguardLocked())return "Waiting • screen is locked";
        return null;
    }
    private void settings(){
        actual=prefs.getBoolean("tap",false);repeat=prefs.getBoolean("repeat",true);requireConfirmation=prefs.getBoolean("confirm",true);
        maxError=255*(100-TapTiming.similarity(prefs.getInt("similarity",96)))/100.0;
        regionJson=prefs.getString("regions","[]");useRegions=prefs.getBoolean("useRegions",true);
        delayMs=TapTiming.delay(prefs.getInt("delayMs",0));pulseMs=Math.max(500,Math.min(10000,prefs.getInt("pulseMs",1000)));
    }
    private void loadTargets(){
        targets.clear();targets.addAll(TargetStore.activeFiles(this));schedule=new TargetSchedule();
        sweep.clear();sweepStart=SystemClock.elapsedRealtime();coverage="";latched=new boolean[targets.size()];missing=new int[targets.size()];confirmCount=0;confirmId=-1;
    }
    public boolean startSession(){
        if(!visionReady){Toast.makeText(this,"Native recognition could not load. Install the correct Skiptap build for your device.",Toast.LENGTH_LONG).show();return false;}
        endLoop();settings();loadTargets();taps=0;failures=0;batchSize=4;lastTap=-1;gesturePending=false;
        try{showPanel();}catch(RuntimeException e){endLoop();Toast.makeText(this,"Could not show Stop control. Session not started.",Toast.LENGTH_LONG).show();return false;}
        prefs.edit().putBoolean("sessionActive",true).commit();running=true;next(generation,500);return true;
    }
    public void refreshTargets(){
        if(!running)return;
        // Cancel the old snapshot so deleting/replacing a target cannot leave a stale tap queued.
        generation++;attempt++;main.removeCallbacksAndMessages(null);captureGate.reset();
        loadTargets();gesturePending=false;next(generation,350);
    }
    public void stopSession(String reason){
        if(prefs==null)prefs=getSharedPreferences("config",0);
        prefs.edit().putBoolean("sessionActive",false).commit();endLoop();
    }
    private void endLoop(){
        if(pulseTick!=null)main.removeCallbacks(pulseTick);
        running=false;generation++;attempt++;main.removeCallbacksAndMessages(null);pendingCapture=null;watchdog=null;
        captureGate.reset();gesturePending=false;
        if(marker!=null){try{wm.removeView(marker);}catch(RuntimeException ignored){}marker=null;}
        if(panel!=null){try{wm.removeView(panel);}catch(RuntimeException ignored){}panel=null;status=null;}
    }
    private void showPanel(){
        panel=Ui.column(this);panel.setPadding(Ui.dp(this,10),Ui.dp(this,10),Ui.dp(this,10),Ui.dp(this,10));panel.setBackground(Ui.shape(this,0xf5111e18,Ui.LINE,24));panel.setElevation(Ui.dp(this,8));
        LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);panel.addView(top);Ui.Glyph emblem=new Ui.Glyph(this,"run",Ui.GREEN);emblem.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);emblem.setContentDescription("Collapse Skiptap controls. Drag to move.");emblem.setFocusable(true);top.addView(emblem,new LinearLayout.LayoutParams(Ui.dp(this,36),Ui.dp(this,36)));TextView brand=Ui.label(this,"Skiptap",14,Ui.TEXT);brand.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(0,-2,1);bp.leftMargin=Ui.dp(this,8);top.addView(brand,bp);
        status=Ui.label(this,actual?"Ready to recognize":"Preview · taps off",11,Ui.MUTED);status.setPadding(Ui.dp(this,4),Ui.dp(this,8),Ui.dp(this,4),Ui.dp(this,10));panel.addView(status,new LinearLayout.LayoutParams(-1,-2));LinearLayout actions=new LinearLayout(this);panel.addView(actions);Button teach=Ui.button(this,"Quick save",false),stop=Ui.button(this,"Stop",false);stop.setTextColor(Ui.RED);LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(0,Ui.dp(this,48),1);ap.rightMargin=Ui.dp(this,6);actions.addView(teach,ap);actions.addView(stop,new LinearLayout.LayoutParams(0,Ui.dp(this,48),1));teach.setTextSize(11);teach.setOnClickListener(v->{quickRequested=true;setStatus("Capturing screen…");next(generation,0);});stop.setOnClickListener(v->stopSession("Stopped"));
        pulseLabel=Ui.label(this,"Next scan",10,Ui.MUTED);pulseLabel.setPadding(0,Ui.dp(this,8),0,0);panel.addView(pulseLabel);
        pulseProgress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);pulseProgress.setMax(1000);pulseProgress.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(Ui.LINE));pulseProgress.setProgressTintList(android.content.res.ColorStateList.valueOf(Ui.GREEN));panel.addView(pulseProgress,new LinearLayout.LayoutParams(-1,Ui.dp(this,6)));
        WindowManager.LayoutParams p=new WindowManager.LayoutParams(Ui.dp(this,192),-2,WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT);p.gravity=Gravity.TOP|Gravity.END;p.x=Ui.dp(this,12);p.y=Ui.dp(this,110);
        marker=new FocusOverlay(this);android.util.DisplayMetrics metrics=new android.util.DisplayMetrics();wm.getDefaultDisplay().getRealMetrics(metrics);WindowManager.LayoutParams mp=new WindowManager.LayoutParams(metrics.widthPixels,metrics.heightPixels,WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN|WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,PixelFormat.TRANSLUCENT);mp.gravity=Gravity.TOP|Gravity.START;mp.layoutInDisplayCutoutMode=WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;wm.addView(marker,mp);wm.addView(panel,p);
        final boolean[] collapsed={false};emblem.setOnClickListener(v->{collapsed[0]=!collapsed[0];brand.setVisibility(collapsed[0]?View.GONE:View.VISIBLE);status.setVisibility(collapsed[0]?View.GONE:View.VISIBLE);actions.setVisibility(collapsed[0]?View.GONE:View.VISIBLE);pulseProgress.setVisibility(collapsed[0]?View.GONE:View.VISIBLE);pulseLabel.setVisibility(collapsed[0]?View.GONE:View.VISIBLE);p.width=Ui.dp(this,collapsed[0]?56:192);p.x=Math.min(p.x,Math.max(0,getResources().getDisplayMetrics().widthPixels-p.width));p.y=Math.min(p.y,Math.max(0,getResources().getDisplayMetrics().heightPixels-Ui.dp(this,collapsed[0]?56:240)));wm.updateViewLayout(panel,p);emblem.setContentDescription(collapsed[0]?"Expand Skiptap controls. Drag to move.":"Collapse Skiptap controls. Drag to move.");});
        View.OnTouchListener drag=new View.OnTouchListener(){float x,y;int ox,oy;boolean moved;public boolean onTouch(View v,MotionEvent e){if(e.getAction()==MotionEvent.ACTION_DOWN){x=e.getRawX();y=e.getRawY();ox=p.x;oy=p.y;moved=false;return true;}if(e.getAction()==MotionEvent.ACTION_MOVE){if(Math.abs(e.getRawX()-x)+Math.abs(e.getRawY()-y)>Ui.dp(TapService.this,5))moved=true;if(moved){android.util.DisplayMetrics m=getResources().getDisplayMetrics();p.x=Math.max(0,Math.min(m.widthPixels-panel.getWidth(),ox-(int)(e.getRawX()-x)));p.y=Math.max(0,Math.min(m.heightPixels-panel.getHeight(),oy+(int)(e.getRawY()-y)));wm.updateViewLayout(panel,p);}return true;}if(e.getAction()==MotionEvent.ACTION_UP){if(!moved)v.performClick();return true;}return true;}};emblem.setOnTouchListener(drag);status.setOnTouchListener(drag);
    }
    private void focus(Rect rect,String title){if(marker!=null){marker.preferences(prefs.getBoolean("focusGuides",true),prefs.getBoolean("reduceMotion",false));marker.candidate(rect,title);marker.setVisibility(View.VISIBLE);}}
    private void touchPulse(int x,int y){if(marker!=null&&prefs.getBoolean("touchPulse",true)){marker.preferences(prefs.getBoolean("focusGuides",true),prefs.getBoolean("reduceMotion",false));marker.pulse(x,y);marker.setVisibility(View.VISIBLE);}}
    private void next(int token){next(token,0);}
    private void next(int token,long minimumWait){
        if(!current(token))return;
        if(pendingCapture!=null)main.removeCallbacks(pendingCapture);
        settings();long wait=Math.max(minimumWait,Math.max(0,lastCapture+(quickRequested?350:pulseMs)-SystemClock.elapsedRealtime()));
        if(pulseTick!=null)main.removeCallbacks(pulseTick);
        if(pulseProgress!=null){pulseProgress.setIndeterminate(false);pulseProgress.setProgress(0);final long starts=SystemClock.elapsedRealtime(),duration=wait;
            pulseTick=new Runnable(){public void run(){if(!current(token)||pulseProgress==null)return;long elapsed=SystemClock.elapsedRealtime()-starts,remaining=Math.max(0,duration-elapsed);pulseProgress.setProgress(duration==0?1000:(int)Math.min(1000,elapsed*1000/duration));if(pulseLabel!=null)pulseLabel.setText(String.format(java.util.Locale.US,"Next scan · %.1f s",remaining/1000.0));if(remaining>0)main.postDelayed(this,100);}};pulseTick.run();}


        pendingCapture=()->{if(marker!=null)marker.setVisibility(View.INVISIBLE);main.postDelayed(()->capture(token),80);};main.postDelayed(pendingCapture,wait);
    }
    private void retry(int token,int captureAttempt,String reason){
        if(!current(token)||attempt!=captureAttempt)return;
        if(panel!=null)panel.setVisibility(View.VISIBLE);
        if(watchdog!=null)main.removeCallbacks(watchdog);watchdog=null;attempt++;
        captureGate.reset();confirmCount=0;setStatus(reason+" • retrying");next(token,TapTiming.retryWait(++failures));
    }
    private void capture(int token){
        if(!current(token))return;pendingCapture=null;settings();if(captureGate.busy())return;
        if(editorOpen&&!quickRequested){setStatus("Image editor / app open");next(token,500);return;}
        if(work!=null&&!work.isDone()){next(token,100);return;}
        try{
            if(!quickRequested&&targets.isEmpty()){setStatus("Waiting • add a target");next(token,1000);return;}
            String wait=screenWaitReason();if(wait!=null){confirmCount=0;setStatus(wait);next(token,1000);return;}
        }catch(RuntimeException e){setStatus("Waiting for screen access • retrying");next(token,1000);return;}
        if(gesturePending){if(SystemClock.elapsedRealtime()-gestureStarted>2000){gesturePending=false;setStatus("Tap timeout • retrying");}else{next(token,50);return;}}
        boolean quickCapture=quickRequested;int ticket=captureGate.begin();if(ticket==0)return;
        if(quickCapture&&panel!=null)panel.setVisibility(View.INVISIBLE);
        main.postDelayed(()->requestScreenshot(token,quickCapture,ticket),quickCapture?80:0);
    }
    private void requestScreenshot(int token,boolean quickCapture,int ticket){
        if(!current(token))return;
        int captureAttempt=++attempt;lastCapture=SystemClock.elapsedRealtime();if(pulseTick!=null)main.removeCallbacks(pulseTick);if(pulseProgress!=null)pulseProgress.setIndeterminate(true);if(pulseLabel!=null)pulseLabel.setText("Scanning this pulse…");setStatus("Scanning…");
        watchdog=()->retry(token,captureAttempt,"Capture timeout");main.postDelayed(watchdog,6000);
        try{takeScreenshot(Display.DEFAULT_DISPLAY,getMainExecutor(),new TakeScreenshotCallback(){
            @Override public void onSuccess(ScreenshotResult result){
                HardwareBuffer buffer=result.getHardwareBuffer();Bitmap bitmap=null;
                try{
                    if(!current(token)||attempt!=captureAttempt)return;
                    Bitmap hw=Bitmap.wrapHardwareBuffer(buffer,result.getColorSpace());
                    if(hw!=null){bitmap=hw.copy(Bitmap.Config.ARGB_8888,false);hw.recycle();}
                }catch(RuntimeException ignored){}finally{buffer.close();}
                if(!captureGate.finish(ticket)){if(bitmap!=null)bitmap.recycle();return;}
                if(panel!=null)panel.setVisibility(View.VISIBLE);
                if(bitmap==null){retry(token,captureAttempt,"Capture unavailable");return;}
                if(marker!=null){WindowManager.LayoutParams ml=(WindowManager.LayoutParams)marker.getLayoutParams();if(ml.width!=bitmap.getWidth()||ml.height!=bitmap.getHeight()){ml.width=bitmap.getWidth();ml.height=bitmap.getHeight();wm.updateViewLayout(marker,ml);}marker.preferences(prefs.getBoolean("focusGuides",true),prefs.getBoolean("reduceMotion",false));marker.scanning(scanAreas(bitmap.getWidth(),bitmap.getHeight()));marker.setVisibility(View.VISIBLE);}
                if(watchdog!=null)main.removeCallbacks(watchdog);watchdog=null;failures=0;
                try{
                    if(quickCapture){quickRequested=false;Bitmap captured=bitmap;work=worker.submit(()->{try{File file=new File(getCacheDir(),"quick-save.png");try(java.io.FileOutputStream out=new java.io.FileOutputStream(file)){if(!captured.compress(Bitmap.CompressFormat.PNG,100,out))throw new java.io.IOException("Capture failed");}main.post(()->{if(current(token)){editorOpen=true;startActivity(new Intent(TapService.this,MainActivity.class).putExtra("quickSave",true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP));next(token,1000);}});}catch(Exception e){main.post(()->{if(current(token)){setStatus("Quick save failed • retry");next(token);}});}finally{captured.recycle();}});}
                    else analyze(bitmap,token,result.getTimestamp());
                }catch(RuntimeException e){if(!bitmap.isRecycled())bitmap.recycle();retry(token,captureAttempt,"Processing unavailable");}
            }
            @Override public void onFailure(int error){retry(token,captureAttempt,"Capture unavailable ("+error+")");}
        });}catch(RuntimeException e){retry(token,captureAttempt,"Capture unavailable");}
    }
    private static Mat bitmapMat(Bitmap bitmap){
        int[] p=new int[bitmap.getWidth()*bitmap.getHeight()];bitmap.getPixels(p,0,bitmap.getWidth(),0,0,bitmap.getWidth(),bitmap.getHeight());return VisionMatcher.fromArgb(p,bitmap.getWidth(),bitmap.getHeight());
    }
    private Mat template(File file){
        String key=file.getAbsolutePath()+"#"+file.lastModified()+"#"+file.length();Mat cached=templateCache.get(key);if(cached!=null)return cached;
        Bitmap bitmap=TargetStore.load(file);if(bitmap==null)return null;Mat m;try{m=bitmapMat(bitmap);}finally{bitmap.recycle();}
        templateCache.put(key,m);cacheBytes+=m.total()*m.elemSize();
        while(templateCache.size()>500||cacheBytes>48*1024*1024){String oldest=templateCache.keySet().iterator().next();Mat old=templateCache.remove(oldest);cacheBytes-=old.total()*old.elemSize();old.release();}
        return m;
    }
    private void analyze(Bitmap screen,int token,long capturedAt){
        if(!CaptureGate.fresh(SystemClock.uptimeMillis(),capturedAt)){screen.recycle();setStatus("Old screenshot • retrying");next(token);return;}int originalW=screen.getWidth(),originalH=screen.getHeight();
        File[] files=targets.toArray(new File[0]);TargetOptions[] options=new TargetOptions[files.length];for(int i=0;i<files.length;i++)options[i]=TargetOptions.load(this,files[i]);TargetSchedule scannedSchedule=schedule;int[] batch=scannedSchedule.next(files.length,confirmId,batchSize);
        final double limit=maxError;final String scannedRegions=regionJson;final boolean scannedUseRegions=useRegions;
        final int fallbackAccuracy=TapTiming.similarity(prefs.getInt("similarity",96));
        List<RegionRules.Region> areas=scannedUseRegions?RegionStore.decode(scannedRegions):new ArrayList<>();
        int[] location=new int[2];if(panel!=null){panel.getLocationOnScreen(location);float l=Math.max(0,(location[0]-8f)/originalW),t=Math.max(0,(location[1]-8f)/originalH),r=Math.min(1,(location[0]+panel.getWidth()+8f)/originalW),b=Math.min(1,(location[1]+panel.getHeight()+8f)/originalH);if(r>l&&b>t)areas.add(new RegionRules.Region(l,t,r,b,100,true));}
        work=worker.submit(()->{
            try{
                Mat original;try{original=bitmapMat(screen);}finally{screen.recycle();}
                String diagnostic;VisionMatcher.Hit[] hits=new VisionMatcher.Hit[files.length];boolean[] checked=new boolean[files.length];
                try(VisionMatcher.Frame frame=new VisionMatcher.Frame(original,720,fallbackAccuracy,areas)){
                    VisionMatcher.Frame fine=null;try{
                    long budgetEnd=System.nanoTime()+1500000000L;
                    for(int id:batch){
                        if(!current(token)||Thread.currentThread().isInterrupted())return;if(System.nanoTime()>budgetEnd){scannedSchedule.defer(id);break;}
                        Mat target=template(files[id]);if(target==null){checked[id]=true;continue;}
                        String key=files[id].getAbsolutePath();double baseScale=options[id].scale(originalW);
                        if(Math.min(target.cols(),target.rows())*baseScale*frame.factor<24){
                            if(fine==null)fine=new VisionMatcher.Frame(frame.original.clone(),originalW,fallbackAccuracy,areas);
                            hits[id]=VisionMatcher.find(fine,target,tracking.get(key),budgetEnd,baseScale,options[id].area);frame.observe(fine.closest,fine.closestRequired,fine.strictMismatch);
                        }else hits[id]=VisionMatcher.find(frame,target,tracking.get(key),budgetEnd,baseScale,options[id].area);
                        checked[id]=hits[id]!=null||System.nanoTime()<budgetEnd;if(!checked[id]){scannedSchedule.timedOut(id);break;}scannedSchedule.completed(id);
                        if(hits[id]!=null)tracking.put(key,hits[id]);else if(checked[id])tracking.remove(key);
                    }
                    int scanned=0;for(boolean c:checked)if(c)scanned++;diagnostic=scanned+" / "+files.length+" active images checked\n"+frame.diagnostic();
                    }finally{if(fine!=null)fine.close();}
                }
                main.post(()->{
                    if(!current(token))return;long elapsed=SystemClock.uptimeMillis()-capturedAt;
                    if(elapsed>1100)batchSize=Math.max(1,batchSize/2);else if(elapsed<250)batchSize=Math.min(4,batchSize+1);
                    if(!CaptureGate.fresh(SystemClock.uptimeMillis(),capturedAt)){confirmCount=0;setStatus("Slow scan • retrying smaller batch");next(token);return;}
                    for(int i=0;i<checked.length;i++)if(checked[i])sweep.set(i);
                    coverage="Cycle "+sweep.cardinality()+"/"+files.length+" · "+elapsed+" ms";
                    if(sweep.cardinality()==files.length){coverage="Cycle complete · "+((SystemClock.elapsedRealtime()-sweepStart)/1000)+" s";sweep.clear();sweepStart=SystemClock.elapsedRealtime();}
                    try{finish(hits,checked,originalW,originalH,token,limit,scannedRegions,scannedUseRegions,diagnostic,capturedAt);}catch(RuntimeException e){confirmCount=0;setStatus("Screen temporarily unavailable • retrying");next(token,1000);}
                });
            }catch(RuntimeException e){if(!screen.isRecycled())screen.recycle();main.post(()->{if(current(token)){setStatus("Recognition error • retrying");next(token,1000);}});}
        });
    }
    private void finish(VisionMatcher.Hit[] hits,boolean[] checked,int width,int height,int token,double scannedLimit,String scannedRegions,boolean scannedUseRegions,String diagnostic,long capturedAt){
        if(!current(token))return;settings();
        if(editorOpen||!CaptureGate.fresh(SystemClock.uptimeMillis(),capturedAt)){next(token);return;}
        if(Double.compare(maxError,scannedLimit)!=0||!regionJson.equals(scannedRegions)||useRegions!=scannedUseRegions){confirmCount=0;confirmId=-1;next(token);return;}
        String wait=screenWaitReason();if(wait!=null){confirmCount=0;setStatus(wait);next(token,1000);return;}
        android.util.DisplayMetrics dm=new android.util.DisplayMetrics();wm.getDefaultDisplay().getRealMetrics(dm);
        if(dm.widthPixels!=width||dm.heightPixels!=height){confirmCount=0;next(token);return;}
        int chosen=-1;VisionMatcher.Hit best=null;
        for(int i=0;i<hits.length;i++){
            if(!checked[i])continue;
            if(hits[i]==null){if(++missing[i]>=2)latched[i]=false;}
            else{missing[i]=0;if((repeat||!latched[i])&&(best==null||(i==confirmId)||(!(chosen==confirmId)&&hits[i].score>best.score))){chosen=i;best=hits[i];}}
        }
        if(best==null){focus(null,"");confirmCount=0;confirmId=-1;setStatus((actual?"Scanning • "+taps+" taps":"Test mode")+"\n"+coverage+"\n"+diagnostic);next(token);return;}
        int x=Math.round(best.x+best.width/2f),y=Math.round(best.y+best.height/2f);
        focus(new Rect(best.x,best.y,best.x+best.width,best.y+best.height),actual?"Target · "+Math.round(best.score)+"%":"Preview · "+Math.round(best.score)+"%");
        if(chosen==confirmId&&Math.abs(x-confirmX)<18&&Math.abs(y-confirmY)<18)confirmCount++;else confirmCount=1;
        confirmId=chosen;confirmX=x;confirmY=y;
        setStatus("Target "+(chosen+1)+" • "+x+", "+y+" • "+String.format(java.util.Locale.US,"%.1f",best.score)+"/"+best.accuracy+"%"+(actual?" • "+delayMs+"ms":" • test"));
        int[] pos=new int[2];panel.getLocationOnScreen(pos);Rect overlay=new Rect(pos[0]-8,pos[1]-8,pos[0]+panel.getWidth()+8,pos[1]+panel.getHeight()+8);
        if(actual&&CaptureGate.fresh(SystemClock.uptimeMillis(),capturedAt)&&(!requireConfirmation||confirmCount>=2)&&TapTiming.canTap(SystemClock.elapsedRealtime(),lastTap,delayMs,gesturePending)&&!overlay.contains(x,y)){
            Path path=new Path();path.moveTo(x,y);int id=chosen;gesturePending=true;gestureStarted=SystemClock.elapsedRealtime();
            boolean accepted=dispatchGesture(new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(path,0,25)).build(),new GestureResultCallback(){
                @Override public void onCompleted(GestureDescription g){if(current(token)){gesturePending=false;latched[id]=true;taps++;touchPulse(x,y);}}
                @Override public void onCancelled(GestureDescription g){if(current(token)){gesturePending=false;setStatus("Tap cancelled • retrying");}}
            },main);
            if(accepted){lastTap=SystemClock.elapsedRealtime();confirmCount=0;}else{gesturePending=false;setStatus("Tap unavailable • retrying");}
        }
        next(token);
    }
    private List<RegionRules.Region> scanAreas(int w,int h){
        List<RegionRules.Region> out=useRegions?RegionStore.decode(regionJson):new ArrayList<>();
        if(panel!=null){int[] p=new int[2];panel.getLocationOnScreen(p);float l=Math.max(0,(p[0]-8f)/w),t=Math.max(0,(p[1]-8f)/h),r=Math.min(1,(p[0]+panel.getWidth()+8f)/w),b=Math.min(1,(p[1]+panel.getHeight()+8f)/h);if(r>l&&b>t)out.add(new RegionRules.Region(l,t,r,b,100,true));}
        return out;
    }
}
