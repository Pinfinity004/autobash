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

    private boolean smart,teachRequested;
    private FocusOverlay marker;
    private SmartEngine smartEngine;
    private final SmartPolicy.Gate smartGate=new SmartPolicy.Gate();
    private SmartPolicy.Candidate awaitingOutcome;
    private String beforePackage="",riskPackage="",lastDecision="";
    private int[] beforeSignature;private long outcomeAt;
    private boolean actual,repeat,requireConfirmation,gesturePending; private double maxError;
    private String regionJson="[]";private boolean useRegions;
    private int delayMs,batchSize=4,failures,confirmId=-1,confirmX,confirmY,confirmCount;
    private long lastCapture=-1000,lastTap=-1,taps,gestureStarted;
    private int attempt; private Runnable pendingCapture,watchdog;
    private Future<?> work;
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
    @Override public void onDestroy(){endLoop();try{worker.execute(()->{if(smartEngine!=null)smartEngine.close();for(Mat m:templateCache.values())m.release();templateCache.clear();tracking.clear();});}catch(RejectedExecutionException ignored){}worker.shutdown();if(instance==this)instance=null;super.onDestroy();}
    private void setStatus(String value){if(status!=null)status.setText(value);}
    private boolean current(int token){return running&&generation==token;}
    private String screenWaitReason(){
        if(!((PowerManager)getSystemService(POWER_SERVICE)).isInteractive())return "Waiting • screen is off";
        if(((KeyguardManager)getSystemService(KEYGUARD_SERVICE)).isKeyguardLocked())return "Waiting • screen is locked";
        return null;
    }
    private void settings(){
        smart=prefs.getBoolean("smart",true);actual=prefs.getBoolean("tap",false);repeat=prefs.getBoolean("repeat",true);requireConfirmation=prefs.getBoolean("confirm",false);
        maxError=255*(100-TapTiming.similarity(prefs.getInt("similarity",96)))/100.0;
        regionJson=prefs.getString("regions","[]");useRegions=prefs.getBoolean("useRegions",true);
        delayMs=TapTiming.delay(prefs.getInt("delayMs",0));
    }
    private void loadTargets(){
        targets.clear();targets.addAll(TargetStore.files(this));schedule=new TargetSchedule();
        latched=new boolean[targets.size()];missing=new int[targets.size()];confirmCount=0;confirmId=-1;
    }
    public boolean startSession(){
        if(!visionReady){Toast.makeText(this,"Native recognition could not load. Install the correct ImageTap build for your device.",Toast.LENGTH_LONG).show();return false;}
        endLoop();settings();loadTargets();smartGate.reset();awaitingOutcome=null;riskPackage="";taps=0;failures=0;batchSize=4;lastTap=-1;gesturePending=false;
        try{showPanel();}catch(RuntimeException e){endLoop();Toast.makeText(this,"Could not show Stop control. Session not started.",Toast.LENGTH_LONG).show();return false;}
        prefs.edit().putBoolean("sessionActive",true).commit();running=true;next(generation,500);return true;
    }
    public void refreshTargets(){
        if(!running)return;
        // Cancel the old snapshot so deleting/replacing a target cannot leave a stale tap queued.
        generation++;attempt++;main.removeCallbacksAndMessages(null);if(work!=null)work.cancel(true);
        loadTargets();gesturePending=false;next(generation,350);
    }
    public void stopSession(String reason){
        if(prefs==null)prefs=getSharedPreferences("config",0);
        prefs.edit().putBoolean("sessionActive",false).commit();endLoop();
    }
    private void endLoop(){
        running=false;generation++;attempt++;main.removeCallbacksAndMessages(null);pendingCapture=null;watchdog=null;
        if(work!=null)work.cancel(true);gesturePending=false;
        if(marker!=null){try{wm.removeView(marker);}catch(RuntimeException ignored){}marker=null;}
        if(panel!=null){try{wm.removeView(panel);}catch(RuntimeException ignored){}panel=null;status=null;}
    }
    private void showPanel(){
        panel=Ui.column(this);panel.setPadding(Ui.dp(this,10),Ui.dp(this,10),Ui.dp(this,10),Ui.dp(this,10));panel.setBackground(Ui.shape(this,0xf5111e18,Ui.LINE,24));panel.setElevation(Ui.dp(this,8));
        LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);panel.addView(top);Ui.Glyph emblem=new Ui.Glyph(this,"run",Ui.GREEN);emblem.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);emblem.setContentDescription("Collapse ImageTap controls. Drag to move.");emblem.setFocusable(true);top.addView(emblem,new LinearLayout.LayoutParams(Ui.dp(this,36),Ui.dp(this,36)));TextView brand=Ui.label(this,"ImageTap",14,Ui.TEXT);brand.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(0,-2,1);bp.leftMargin=Ui.dp(this,8);top.addView(brand,bp);
        status=Ui.label(this,actual?"Ready to recognize":"Preview · taps off",11,Ui.MUTED);status.setPadding(Ui.dp(this,4),Ui.dp(this,8),Ui.dp(this,4),Ui.dp(this,10));panel.addView(status,new LinearLayout.LayoutParams(-1,-2));LinearLayout actions=new LinearLayout(this);panel.addView(actions);Button teach=Ui.button(this,"Teach",false),stop=Ui.button(this,"Stop",false);stop.setTextColor(Ui.RED);LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(0,Ui.dp(this,48),1);ap.rightMargin=Ui.dp(this,6);actions.addView(teach,ap);actions.addView(stop,new LinearLayout.LayoutParams(0,Ui.dp(this,48),1));teach.setOnClickListener(v->{teachRequested=true;setStatus("Capturing teaching screen…");});stop.setOnClickListener(v->stopSession("Stopped"));
        WindowManager.LayoutParams p=new WindowManager.LayoutParams(Ui.dp(this,192),-2,WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT);p.gravity=Gravity.TOP|Gravity.END;p.x=Ui.dp(this,12);p.y=Ui.dp(this,110);
        marker=new FocusOverlay(this);android.util.DisplayMetrics metrics=new android.util.DisplayMetrics();wm.getDefaultDisplay().getRealMetrics(metrics);WindowManager.LayoutParams mp=new WindowManager.LayoutParams(metrics.widthPixels,metrics.heightPixels,WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN|WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,PixelFormat.TRANSLUCENT);mp.gravity=Gravity.TOP|Gravity.START;mp.layoutInDisplayCutoutMode=WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;wm.addView(marker,mp);wm.addView(panel,p);
        final boolean[] collapsed={false};emblem.setOnClickListener(v->{collapsed[0]=!collapsed[0];brand.setVisibility(collapsed[0]?View.GONE:View.VISIBLE);status.setVisibility(collapsed[0]?View.GONE:View.VISIBLE);actions.setVisibility(collapsed[0]?View.GONE:View.VISIBLE);p.width=Ui.dp(this,collapsed[0]?56:192);p.x=Math.min(p.x,Math.max(0,getResources().getDisplayMetrics().widthPixels-p.width));p.y=Math.min(p.y,Math.max(0,getResources().getDisplayMetrics().heightPixels-Ui.dp(this,collapsed[0]?56:240)));wm.updateViewLayout(panel,p);emblem.setContentDescription(collapsed[0]?"Expand ImageTap controls. Drag to move.":"Collapse ImageTap controls. Drag to move.");});
        View.OnTouchListener drag=new View.OnTouchListener(){float x,y;int ox,oy;boolean moved;public boolean onTouch(View v,MotionEvent e){if(e.getAction()==MotionEvent.ACTION_DOWN){x=e.getRawX();y=e.getRawY();ox=p.x;oy=p.y;moved=false;return true;}if(e.getAction()==MotionEvent.ACTION_MOVE){if(Math.abs(e.getRawX()-x)+Math.abs(e.getRawY()-y)>Ui.dp(TapService.this,5))moved=true;if(moved){android.util.DisplayMetrics m=getResources().getDisplayMetrics();p.x=Math.max(0,Math.min(m.widthPixels-panel.getWidth(),ox-(int)(e.getRawX()-x)));p.y=Math.max(0,Math.min(m.heightPixels-panel.getHeight(),oy+(int)(e.getRawY()-y)));wm.updateViewLayout(panel,p);}return true;}if(e.getAction()==MotionEvent.ACTION_UP){if(!moved)v.performClick();return true;}return true;}};emblem.setOnTouchListener(drag);status.setOnTouchListener(drag);
    }
    private void focus(Rect rect,String title){if(marker!=null){marker.preferences(prefs.getBoolean("focusGuides",true),prefs.getBoolean("reduceMotion",false));marker.candidate(rect,title);marker.setVisibility(View.VISIBLE);}}
    private void touchPulse(int x,int y){if(marker!=null&&prefs.getBoolean("touchPulse",true)){marker.preferences(prefs.getBoolean("focusGuides",true),prefs.getBoolean("reduceMotion",false));marker.pulse(x,y);marker.setVisibility(View.VISIBLE);}}
    private void next(int token){next(token,0);}
    private void next(int token,long minimumWait){
        if(!current(token))return;
        if(pendingCapture!=null)main.removeCallbacks(pendingCapture);
        long wait=Math.max(minimumWait,TapTiming.captureWait(SystemClock.elapsedRealtime(),lastCapture));
        pendingCapture=()->{if(marker!=null)marker.setVisibility(View.INVISIBLE);main.postDelayed(()->capture(token),80);};main.postDelayed(pendingCapture,wait);
    }
    private void retry(int token,int captureAttempt,String reason){
        if(!current(token)||attempt!=captureAttempt)return;
        if(watchdog!=null)main.removeCallbacks(watchdog);watchdog=null;attempt++;
        confirmCount=0;setStatus(reason+" • retrying");next(token,TapTiming.retryWait(++failures));
    }
    private void capture(int token){
        if(!current(token))return;pendingCapture=null;settings();
        if(work!=null&&!work.isDone()){next(token,100);return;}
        try{
            if(!smart&&targets.isEmpty()){setStatus("Waiting • add a target");next(token,1000);return;}
            String wait=screenWaitReason();if(wait!=null){confirmCount=0;setStatus(wait);next(token,1000);return;}
        }catch(RuntimeException e){setStatus("Waiting for screen access • retrying");next(token,1000);return;}
        if(gesturePending){if(SystemClock.elapsedRealtime()-gestureStarted>2000){gesturePending=false;setStatus("Tap timeout • retrying");}else{next(token,50);return;}}
        int captureAttempt=++attempt;lastCapture=SystemClock.elapsedRealtime();
        watchdog=()->retry(token,captureAttempt,"Capture timeout");main.postDelayed(watchdog,6000);
        try{takeScreenshot(Display.DEFAULT_DISPLAY,getMainExecutor(),new TakeScreenshotCallback(){
            @Override public void onSuccess(ScreenshotResult result){
                HardwareBuffer buffer=result.getHardwareBuffer();Bitmap bitmap=null;
                try{
                    if(!current(token)||attempt!=captureAttempt)return;
                    Bitmap hw=Bitmap.wrapHardwareBuffer(buffer,result.getColorSpace());
                    if(hw!=null){bitmap=hw.copy(Bitmap.Config.ARGB_8888,false);hw.recycle();}
                }catch(RuntimeException ignored){}finally{buffer.close();}
                if(bitmap==null){retry(token,captureAttempt,"Capture unavailable");return;}
                if(marker!=null){WindowManager.LayoutParams ml=(WindowManager.LayoutParams)marker.getLayoutParams();if(ml.width!=bitmap.getWidth()||ml.height!=bitmap.getHeight()){ml.width=bitmap.getWidth();ml.height=bitmap.getHeight();wm.updateViewLayout(marker,ml);}marker.preferences(prefs.getBoolean("focusGuides",true),prefs.getBoolean("reduceMotion",false));marker.scanning(smartAreas(bitmap.getWidth(),bitmap.getHeight()));marker.setVisibility(View.VISIBLE);}
                if(watchdog!=null)main.removeCallbacks(watchdog);watchdog=null;failures=0;
                try{
                    if(teachRequested){teachRequested=false;Bitmap teaching=bitmap;work=worker.submit(()->{try{SmartStore.writeBitmap(SmartStore.frame(TapService.this),teaching);main.post(()->{if(current(token)){startActivity(new Intent(TapService.this,TeachActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));next(token,1000);}});}catch(Exception e){main.post(()->{if(current(token)){setStatus("Teaching capture failed • retry");next(token);}});}finally{teaching.recycle();}});}
                    else if(smart)analyzeSmart(bitmap,token);
                    else analyze(bitmap,token);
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
        while(templateCache.size()>12||cacheBytes>24*1024*1024){String oldest=templateCache.keySet().iterator().next();Mat old=templateCache.remove(oldest);cacheBytes-=old.total()*old.elemSize();old.release();}
        return m;
    }
    private void analyze(Bitmap screen,int token){
        long capturedAt=SystemClock.elapsedRealtime();int originalW=screen.getWidth(),originalH=screen.getHeight();
        File[] files=targets.toArray(new File[0]);int[] batch=schedule.next(files.length,confirmId,batchSize);
        final double limit=maxError;final String scannedRegions=regionJson;final boolean scannedUseRegions=useRegions;
        final int fallbackAccuracy=TapTiming.similarity(prefs.getInt("similarity",96));
        List<RegionRules.Region> areas=scannedUseRegions?RegionStore.decode(scannedRegions):new ArrayList<>();
        int[] location=new int[2];if(panel!=null){panel.getLocationOnScreen(location);float l=Math.max(0,(location[0]-8f)/originalW),t=Math.max(0,(location[1]-8f)/originalH),r=Math.min(1,(location[0]+panel.getWidth()+8f)/originalW),b=Math.min(1,(location[1]+panel.getHeight()+8f)/originalH);if(r>l&&b>t)areas.add(new RegionRules.Region(l,t,r,b,100,true));}
        work=worker.submit(()->{
            try{
                Mat original;try{original=bitmapMat(screen);}finally{screen.recycle();}
                String diagnostic;VisionMatcher.Hit[] hits=new VisionMatcher.Hit[files.length];boolean[] checked=new boolean[files.length];
                try(VisionMatcher.Frame frame=new VisionMatcher.Frame(original,720,fallbackAccuracy,areas)){
                    long budgetEnd=System.nanoTime()+1500000000L;
                    for(int id:batch){
                        if(!current(token)||Thread.currentThread().isInterrupted())return;if(System.nanoTime()>budgetEnd)break;
                        Mat target=template(files[id]);if(target==null){checked[id]=true;continue;}
                        String key=files[id].getAbsolutePath();hits[id]=VisionMatcher.find(frame,target,tracking.get(key),budgetEnd);
                        checked[id]=hits[id]!=null||System.nanoTime()<budgetEnd;
                        if(hits[id]!=null)tracking.put(key,hits[id]);else if(checked[id])tracking.remove(key);
                    }
                    diagnostic=frame.diagnostic();
                }
                main.post(()->{
                    if(!current(token))return;long elapsed=SystemClock.elapsedRealtime()-capturedAt;
                    if(elapsed>1100)batchSize=Math.max(1,batchSize/2);else if(elapsed<250)batchSize=Math.min(4,batchSize+1);
                    if(elapsed>2000){confirmCount=0;setStatus("Slow scan • retrying smaller batch");next(token);return;}
                    try{finish(hits,checked,originalW,originalH,token,limit,scannedRegions,scannedUseRegions,diagnostic);}catch(RuntimeException e){confirmCount=0;setStatus("Screen temporarily unavailable • retrying");next(token,1000);}
                });
            }catch(RuntimeException e){if(!screen.isRecycled())screen.recycle();main.post(()->{if(current(token)){setStatus("Recognition error • retrying");next(token,1000);}});}
        });
    }
    private void finish(VisionMatcher.Hit[] hits,boolean[] checked,int width,int height,int token,double scannedLimit,String scannedRegions,boolean scannedUseRegions,String diagnostic){
        if(!current(token))return;settings();
        if(smart){next(token);return;}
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
        if(best==null){focus(null,"");confirmCount=0;confirmId=-1;setStatus((actual?"Scanning • "+taps+" taps":"Test mode")+"\n"+diagnostic);next(token);return;}
        int x=Math.round(best.x+best.width/2f),y=Math.round(best.y+best.height/2f);
        focus(new Rect(best.x,best.y,best.x+best.width,best.y+best.height),actual?"Target · "+Math.round(best.score)+"%":"Preview · "+Math.round(best.score)+"%");
        if(chosen==confirmId&&Math.abs(x-confirmX)<18&&Math.abs(y-confirmY)<18)confirmCount++;else confirmCount=1;
        confirmId=chosen;confirmX=x;confirmY=y;
        setStatus("Target "+(chosen+1)+" • "+x+", "+y+" • "+String.format(java.util.Locale.US,"%.1f",best.score)+"/"+best.accuracy+"%"+(actual?" • "+delayMs+"ms":" • test"));
        int[] pos=new int[2];panel.getLocationOnScreen(pos);Rect overlay=new Rect(pos[0]-8,pos[1]-8,pos[0]+panel.getWidth()+8,pos[1]+panel.getHeight()+8);
        if(actual&&(!requireConfirmation||confirmCount>=2)&&TapTiming.canTap(SystemClock.elapsedRealtime(),lastTap,delayMs,gesturePending)&&!overlay.contains(x,y)){
            Path path=new Path();path.moveTo(x,y);int id=chosen;gesturePending=true;gestureStarted=SystemClock.elapsedRealtime();
            boolean accepted=dispatchGesture(new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(path,0,25)).build(),new GestureResultCallback(){
                @Override public void onCompleted(GestureDescription g){if(current(token)){gesturePending=false;latched[id]=true;taps++;touchPulse(x,y);}}
                @Override public void onCancelled(GestureDescription g){if(current(token)){gesturePending=false;setStatus("Tap cancelled • retrying");}}
            },main);
            if(accepted){lastTap=SystemClock.elapsedRealtime();confirmCount=0;}else{gesturePending=false;setStatus("Tap unavailable • retrying");}
        }
        next(token);
    }
    private SmartEngine.Snapshot snapshot(){
        SmartEngine.Snapshot out=new SmartEngine.Snapshot();
        AccessibilityNodeInfo root=getRootInActiveWindow();if(root==null)return out;
        try{out.available=true;CharSequence pkg=root.getPackageName();out.packageName=pkg==null?"":pkg.toString();
            ArrayDeque<AccessibilityNodeInfo> queue=new ArrayDeque<>();queue.add(root);int count=0;long until=SystemClock.uptimeMillis()+35;
            try{while(!queue.isEmpty()&&count++<500&&SystemClock.uptimeMillis()<until){AccessibilityNodeInfo n=queue.removeFirst();try{
                if(n.isVisibleToUser()){
                    String label=(n.getText()==null?"":n.getText().toString())+" "+(n.getContentDescription()==null?"":n.getContentDescription().toString());
                    Rect r=new Rect();n.getBoundsInScreen(r);
                    if(!label.trim().isEmpty()&&!r.isEmpty()){
                        SmartPolicy.Candidate c=new SmartPolicy.Candidate(r.left,r.top,r.width(),r.height());c.text=label.trim();c.source="Android UI";c.node=true;c.enabled=n.isEnabled();c.clickable=n.isClickable();
                        if(!c.clickable){AccessibilityNodeInfo parent=n.getParent();if(parent!=null){try{c.clickable=parent.isClickable();c.enabled&=parent.isEnabled();if(parent.getContentDescription()!=null)c.text+=" "+parent.getContentDescription();}finally{parent.recycle();}}}
                        out.nodes.add(c);
                    }
                    for(int i=0;i<n.getChildCount();i++){AccessibilityNodeInfo child=n.getChild(i);if(child!=null)queue.add(child);}
                }
            }finally{if(n!=root)n.recycle();}}}finally{for(AccessibilityNodeInfo n:queue)if(n!=root)n.recycle();}
        }finally{root.recycle();}return out;
    }
    private List<RegionRules.Region> smartAreas(int w,int h){
        List<RegionRules.Region> out=useRegions?RegionStore.decode(regionJson):new ArrayList<>();
        if(panel!=null){int[] p=new int[2];panel.getLocationOnScreen(p);float l=Math.max(0,(p[0]-8f)/w),t=Math.max(0,(p[1]-8f)/h),r=Math.min(1,(p[0]+panel.getWidth()+8f)/w),b=Math.min(1,(p[1]+panel.getHeight()+8f)/h);if(r>l&&b>t)out.add(new RegionRules.Region(l,t,r,b,100,true));}
        return out;
    }
    private void analyzeSmart(Bitmap screen,int token){
        SmartEngine.Snapshot ui=snapshot();int w=screen.getWidth(),h=screen.getHeight();
        if(ui.packageName.equals(getPackageName())){screen.recycle();smartGate.unstable();setStatus("Settings / teaching open • watching");next(token,1000);return;}
        final String scannedRegions=regionJson;final boolean scannedUse=useRegions;final int threshold=Math.max(75,Math.min(100,prefs.getInt("decisionThreshold",85)));
        final long at=SystemClock.elapsedRealtime(),learningRevision=prefs.getLong("learningRevision",0);List<RegionRules.Region> areas=smartAreas(w,h);
        work=worker.submit(()->{try{
            if(smartEngine==null)smartEngine=new SmartEngine();SmartEngine.Result result=smartEngine.scan(this,screen,ui,areas,threshold);
            // Keep only the latest proposed frame locally for explicit outcome feedback.
            if(current(token)&&result.chosen!=null)SmartStore.writeBitmap(SmartStore.frame(this),screen);
            main.post(()->{if(!current(token))return;settings();
                if(!smart||prefs.getLong("learningRevision",0)!=learningRevision||!regionJson.equals(scannedRegions)||useRegions!=scannedUse||prefs.getInt("decisionThreshold",85)!=threshold){smartGate.reset();next(token);return;}
                if(SystemClock.elapsedRealtime()-at>2000){smartGate.unstable();setStatus("Stale scan • watching again");next(token);return;}
                finishSmart(result,ui,w,h,token);
            });
        }catch(Exception e){main.post(()->{if(current(token)){smartGate.unstable();setStatus("Smart recognition unavailable • retrying");next(token,1000);}});}finally{screen.recycle();}});
    }
    private void decision(String action,String detail){
        String key=action+detail;if(!key.equals(lastDecision)){lastDecision=key;SmartStore.log(this,action,detail);}
    }
    private void finishSmart(SmartEngine.Result result,SmartEngine.Snapshot ui,int w,int h,int token){
        long now=SystemClock.elapsedRealtime();String wait=screenWaitReason();
        if(wait!=null){smartGate.unstable();setStatus(wait);next(token,1000);return;}
        android.util.DisplayMetrics dm=new android.util.DisplayMetrics();wm.getDefaultDisplay().getRealMetrics(dm);
        if(dm.widthPixels!=w||dm.heightPixels!=h){smartGate.reset();next(token);return;}
        if(!result.complete){smartGate.unstable();setStatus(result.explanation);next(token,500);return;}
        if(awaitingOutcome!=null){
            boolean navigation=!beforePackage.isEmpty()&&!ui.packageName.isEmpty()&&!beforePackage.equals(ui.packageName);
            boolean remains=false;for(SmartPolicy.Candidate c:result.candidates)if(SmartEngine.overlap(c,awaitingOutcome)>.5&&(SmartPolicy.dismiss(c.text)||c.positive>.90))remains=true;
            String outcome=null;
            if(navigation){outcome="App changed after tap — verify in review";riskPackage=ui.packageName;}
            else if(now-outcomeAt>=1200&&!remains&&SmartEngine.change(beforeSignature,result.signature)>.10)outcome="Screen changed; dismissal NOT confirmed. Review result.";
            else if(now-outcomeAt>6000)outcome="No confirmed dismissal. This button will not be repeatedly tapped.";
            if(outcome!=null){decision("Observed outcome",outcome);awaitingOutcome=null;}
            else{setStatus("Checking tap outcome…");next(token,400);return;}
        }
        if(!riskPackage.isEmpty()){
            if(ui.packageName.equals(riskPackage)){setStatus("Unexpected navigation • scanning only\nReturn to the previous app to resume clicks");next(token,800);return;}
            riskPackage="";
        }
        SmartPolicy.Candidate chosen=result.chosen;
        focus(chosen==null?null:new Rect(chosen.x,chosen.y,chosen.x+chosen.w,chosen.y+chosen.h),chosen==null?"":(actual?"Candidate · ":"Preview · ")+chosen.score);
        boolean stable=smartGate.observe(chosen,now,delayMs);
        if(chosen==null){setStatus("Smart • watching\n"+result.explanation);decision("No tap",result.explanation);next(token,100);return;}
        String detail=chosen.source+" • "+chosen.text+" • "+chosen.cx()+","+chosen.cy()+" • score "+chosen.score+"/"+chosen.required;
        setStatus((actual?"Smart • ":"Preview • ")+detail+"\n"+(stable?"Stable candidate":"Checking stability"));
        decision(actual?"Candidate":"Preview",detail);
        if(!actual||!stable||gesturePending){next(token,100);return;}
        // Re-read the active package immediately before dispatch. Unknown identity is allowed.
        SmartEngine.Snapshot fresh=snapshot();if(fresh.packageName.equals(getPackageName())){next(token);return;}if(!ui.packageName.isEmpty()&&!fresh.packageName.isEmpty()&&!ui.packageName.equals(fresh.packageName)){smartGate.reset();next(token);return;}
        if(chosen.node&&fresh.available){boolean stillThere=false;for(SmartPolicy.Candidate n:fresh.nodes)if(n.enabled&&SmartEngine.overlap(n,chosen)>.5&&(SmartPolicy.dismiss(n.text)||n.text.trim().matches("[xX×✕✖❌]")))stillThere=true;if(!stillThere){smartGate.unstable();next(token);return;}}
        if(SmartEngine.excluded(chosen,smartAreas(w,h),w,h)){next(token);return;}
        try{java.nio.file.Files.copy(SmartStore.frame(this).toPath(),SmartStore.attempted(this).toPath(),java.nio.file.StandardCopyOption.REPLACE_EXISTING);}catch(Exception e){setStatus("Could not save tap review • watching");next(token);return;}
        prefs.edit().putInt("attemptX",chosen.x).putInt("attemptY",chosen.y).putInt("attemptW",chosen.w).putInt("attemptH",chosen.h).putLong("attemptAt",System.currentTimeMillis()).apply();
        Path path=new Path();path.moveTo(chosen.cx(),chosen.cy());gesturePending=true;gestureStarted=now;
        boolean accepted=dispatchGesture(new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(path,0,25)).build(),new GestureResultCallback(){
            @Override public void onCompleted(GestureDescription g){if(current(token)){gesturePending=false;taps++;touchPulse(chosen.cx(),chosen.cy());awaitingOutcome=chosen;beforePackage=ui.packageName;beforeSignature=result.signature;outcomeAt=SystemClock.elapsedRealtime();decision("Tap sent",detail);}}
            @Override public void onCancelled(GestureDescription g){if(current(token)){gesturePending=false;decision("Tap cancelled",detail);}}
        },main);
        if(accepted){lastTap=now;smartGate.tapped(chosen,now);}else{gesturePending=false;decision("Tap unavailable",detail);}
        next(token,400);
    }

}
