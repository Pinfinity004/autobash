package com.pratik.imagetap;

import android.app.*;
import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.*;
import android.graphics.*;
import android.hardware.HardwareBuffer;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.concurrent.*;
import org.opencv.android.OpenCVLoader;
import org.opencv.core.Mat;

/** Isolated practice uses production matching/clocks, without writing user plans or presets. */
public class PracticeActivity extends Activity {
    String mode;
    Board board;
    TextView result;
    Button play;
    final Handler main = new Handler(Looper.getMainLooper());
    final ExecutorService worker = Executors.newSingleThreadExecutor();
    boolean active, foreground, ownsSession;long practiceStarted;final ArrayList<float[]> traces=new ArrayList<>();
    int generation, received, swipes;
    AutoTapRunner auto;
    AutomationClock clock;

    static void launch(Activity a, String mode) {
        if (ModeState.active(a)) {
            Ui.dialog(a).setTitle("Stop session and practice?")
                .setMessage("Practice opens the selected mode. SmartTap can save symbols to your Tap preset; Chrono runs your saved timeline. Back or Home actions can leave practice.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Practice", (v,w)->{
                    if (TapService.instance != null) TapService.instance.stopSession("Practice");
                    open(a,mode);
                }).show();
        } else open(a,mode);
    }
    static void open(Activity a,String mode) {
        a.startActivity(new Intent(a,PracticeActivity.class).putExtra("mode",mode));
    }
    @Override public void onCreate(Bundle state) {
        super.onCreate(state); Ui.window(this);
        mode=getIntent().getStringExtra("mode");
        if (!Arrays.asList("auto","smart","chrono").contains(mode)) mode="auto";
        LinearLayout root=Ui.column(this);
        root.setPadding(Ui.dp(this,20),Ui.dp(this,16),Ui.dp(this,20),Ui.dp(this,16));
        root.setBackgroundColor(Ui.BG);boolean compact=getResources().getConfiguration().screenHeightDp<550||(getResources().getConfiguration().fontScale>1.3f&&getResources().getConfiguration().screenHeightDp<750);
        LinearLayout stage=Ui.column(this);stage.setOrientation(LinearLayout.HORIZONTAL);stage.setBackgroundColor(Ui.BG);if(compact){ScrollView controls=new ScrollView(this);controls.addView(root);stage.addView(controls,new LinearLayout.LayoutParams(0,-1,1));setContentView(stage);}else setContentView(root);
        AutoTapUi.add(root,Ui.label(this,ModeState.name(mode)+" practice",26,Ui.CREAM));
        String instructions=mode.equals("auto")?"Drag the two points. Start sends four taps to this pad."
            :mode.equals("smart")?"Tap a symbol to save it to your Tap preset. Start practice tests your enabled images on this scene."
            :"This blank pad records real taps and swipes. Start practice opens your saved timeline paused; press Resume on its popup.";
        AutoTapUi.add(root,Ui.label(this,instructions+(mode.equals("auto")?" Your saved layout stays unchanged.":" Back or Home actions can leave this screen."),14,Ui.MUTED));
        result=Ui.label(this,"Ready · received touches appear here",14,Ui.GREEN);
        AutoTapUi.add(root,result);
        board=new Board();if(compact){LinearLayout.LayoutParams pad=new LinearLayout.LayoutParams(0,-1,1);pad.setMargins(Ui.dp(this,12),Ui.dp(this,12),0,Ui.dp(this,12));stage.addView(board,0,pad);}else root.addView(board,new LinearLayout.LayoutParams(-1,0,1));
        play=Ui.button(this,"Start practice",true);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,Ui.dp(this,52));lp.topMargin=Ui.dp(this,12);lp.bottomMargin=Ui.dp(this,8);root.addView(play,lp);
        play.setOnClickListener(v->{if(active)stopPractice();else start();});
        if(!mode.equals("auto")){LinearLayout row=new LinearLayout(this);root.addView(row,new LinearLayout.LayoutParams(-1,Ui.dp(this,48)));Button extra=Ui.button(this,mode.equals("smart")?"Shuffle scene":"Run example",false);Button clear=Ui.button(this,"Clear pad",false);LinearLayout.LayoutParams e=new LinearLayout.LayoutParams(0,-1,1);e.rightMargin=Ui.dp(this,8);row.addView(extra,e);row.addView(clear,new LinearLayout.LayoutParams(0,-1,1));extra.setOnClickListener(v->{if(mode.equals("chrono"))startExample();else{stopPractice();board.swap=!board.swap;board.invalidate();}});clear.setOnClickListener(v->{stopPractice();received=swipes=0;traces.clear();board.invalidate();result.setText("Pad cleared");});ActiveSwitch allow=new ActiveSwitch(this);allow.setText("Allow actions");allow.setChecked(getSharedPreferences("config",0).getBoolean("tap",false));Ui.polish(allow);root.addView(allow,new LinearLayout.LayoutParams(-1,Ui.dp(this,48)));allow.setOnCheckedChangeListener((v,on)->getSharedPreferences("config",0).edit().putBoolean("tap",on).apply());}
        AutoTapUi.button(this,root,"Back to "+ModeState.name(mode),this::finish);
    }
    @Override protected void onResume(){super.onResume();foreground=true;}
    @Override protected void onPause(){foreground=false;stopPractice();super.onPause();}
    @Override protected void onDestroy(){worker.shutdownNow();board.icon.recycle();for(Bitmap b:board.samples)b.recycle();super.onDestroy();}
    void stopPractice(){
        if(ownsSession&&TapService.instance!=null)TapService.instance.stopSession("Practice closed");ownsSession=false;
        active=false;generation++;main.removeCallbacksAndMessages(null);
        AutoTapRunner old=auto;auto=null;if(old!=null)old.stop();
        if(play!=null)play.setText("Start practice");
        if(result!=null)result.setText("Stopped · "+received+" taps / "+swipes+" swipes received");
    }
    void fail(String message){stopPractice();result.setText(message);}
    boolean valid(int token){return active&&foreground&&!isFinishing()&&generation==token;}
    void finishExercise(String label){active=false;play.setText("Try again");result.setText(label+" · received "+received+" taps / "+swipes+" swipes");}
    void start(){if(mode.equals("auto")){startExample();return;}TapService service=TapService.instance;if(service==null){Ui.dialog(this).setTitle("Enable Android access").setMessage("Enable AutoBash Accessibility, then return to practice.").setPositiveButton("Open settings",(d,w)->startActivity(new Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS))).setNegativeButton("Cancel",null).show();return;}if(mode.equals("smart")&&TargetStore.allActiveFiles(this).isEmpty()){result.setText("Tap a symbol and save it first.");return;}stopPractice();service.editorOpen=false;getSharedPreferences("config",0).edit().putString("runMode",mode.equals("chrono")?"timeline":"recognition").commit();if(service.startSession()){ownsSession=true;active=true;practiceStarted=SystemClock.uptimeMillis();play.setText("Stop practice");result.setText(mode.equals("chrono")?"Timeline ready · press Resume on the popup":"Live SmartTap · waiting for your saved symbols");}}
    void saveSample(int i){if(active)return;Ui.dialog(this).setTitle("Save practice symbol?").setMessage("Add this image to the active Tap preset. Symbol only ignores the background; Include background saves the visible patch.").setNegativeButton("Cancel",null).setNeutralButton("Include background",(d,w)->saveSample(i,false)).setPositiveButton("Symbol only",(d,w)->saveSample(i,true)).show();}
    void saveSample(int i,boolean transparent){Bitmap b=board.sample(i,transparent);try{Context scope=ActionType.scope(this,ActionType.TAP);java.io.File f=TargetStore.save(scope,b);int width=getResources().getDisplayMetrics().widthPixels;new TargetOptions(true,width>=200?width:0,null,"Practice symbol "+(i+1)).save(scope,f);result.setText("Saved to Tap preset · press Start practice to test");}catch(Exception e){result.setText("Could not save: "+e.getMessage());}finally{b.recycle();}}
    void startExample(){
        if(TapService.instance==null){Ui.dialog(this).setTitle("Enable Android access")
            .setMessage("Practice sends real touches inside this pad. Enable AutoBash, then return here.")
            .setPositiveButton("Open settings",(v,w)->startActivity(new Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)))
            .setNegativeButton("Cancel",null).show();return;}
        if(board.getWidth()==0||board.getHeight()<Ui.dp(this,100)){result.setText("Not enough pad space. Try portrait orientation.");return;}
        stopPractice();active=true;practiceStarted=SystemClock.uptimeMillis();received=swipes=0;traces.clear();board.invalidate();play.setText("Stop practice");int token=++generation;
        if(mode.equals("auto")){
            AutoTapPlan plan=new AutoTapPlan();plan.count(2);plan.hold=100;plan.gap=350;plan.cycles=2;
            auto=new AutoTapRunner(plan,new AutoTapRunner.Scheduler(){
                public long now(){return SystemClock.uptimeMillis();}
                public void post(Runnable r,long delay){main.postDelayed(r,delay);}
                public void cancel(Runnable r){main.removeCallbacks(r);}
            },(target,hold,done)->send(board.px[target]*board.getWidth(),board.py[target]*board.getHeight(),-1,-1,hold,done),
                ()->foreground&&active?null:"Practice stopped",()->{
                    if(auto==null)return;
                    if(auto.done)finishExercise("Four taps sent");
                    else if(!auto.playing&&!auto.pending){active=false;play.setText("Try again");result.setText(auto.message+" · "+received+" taps received");}
                });auto.play();
        }else if(mode.equals("chrono")){
            clock=new AutomationClock(Arrays.asList(TimedAction.create(ActionType.TAP),TimedAction.create(ActionType.RIGHT)),true,false,SystemClock.uptimeMillis());tick(token);
        }else{result.setText("Capturing screen · matching sample");capture(token,null);}
    }
    void tick(int token){
        if(!valid(token))return;
        if(clock.done){finishExercise("Sequence finished");return;}
        int next=clock.take(SystemClock.uptimeMillis());
        if(next<0){result.setText("Step "+(clock.index+1)+" · "+AutomationUi.seconds(clock.remaining(SystemClock.uptimeMillis()))+" remaining");main.postDelayed(()->tick(token),50);return;}
        float w=board.getWidth(),h=board.getHeight();boolean swipe=next==1;
        boolean sent=send(w*.3f,h*.5f,swipe?w*.75f:-1,swipe?h*.5f:-1,swipe?350:100,ok->{
            if(!valid(token))return;
            if(ok){clock.complete(SystemClock.uptimeMillis());tick(token);}else fail("Touch cancelled · try again");
        });if(!sent)fail("Android did not accept the touch");
    }
    boolean send(float x,float y,float endX,float endY,int duration,AutoTapRunner.Result done){
        if(!active||!foreground||!hasWindowFocus()||TapService.instance==null)return false;
        int[] at=new int[2];board.getLocationOnScreen(at);Path path=new Path();path.moveTo(at[0]+x,at[1]+y);
        if(endX>=0)path.lineTo(at[0]+endX,at[1]+endY);
        GestureDescription g=new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(path,0,duration)).build();
        return TapService.instance.dispatchGesture(g,new AccessibilityService.GestureResultCallback(){
            @Override public void onCompleted(GestureDescription d){done.finish(true);}
            @Override public void onCancelled(GestureDescription d){done.finish(false);}
        },main);
    }
    void capture(int token,VisionMatcher.Hit first){
        if(!valid(token))return;
        TapService svc=TapService.instance;if(svc==null){fail("Android access disconnected");return;}
        try{svc.takeScreenshot(Display.DEFAULT_DISPLAY,getMainExecutor(),new AccessibilityService.TakeScreenshotCallback(){
            public void onSuccess(AccessibilityService.ScreenshotResult r){
                Bitmap screenshot=null;HardwareBuffer buffer=r.getHardwareBuffer();
                try{Bitmap hw=Bitmap.wrapHardwareBuffer(buffer,r.getColorSpace());if(hw!=null){screenshot=hw.copy(Bitmap.Config.ARGB_8888,false);hw.recycle();}}
                catch(RuntimeException e){if(valid(token))fail("Screenshot could not be read · retry");}
                finally{buffer.close();}
                if(screenshot==null){if(valid(token))fail("Screenshot unavailable · retry");return;}
                if(!valid(token)){screenshot.recycle();return;}
                Bitmap image=screenshot,template=board.icon.copy(Bitmap.Config.ARGB_8888,false);
                try{worker.execute(()->analyze(image,template,token,first));}
                catch(RejectedExecutionException e){image.recycle();template.recycle();}
            }
            public void onFailure(int code){if(valid(token))fail("Capture unavailable ("+code+"). Wait a moment and retry.");}
        });}catch(RuntimeException e){fail("Capture unavailable · check Android access");}
    }
    void analyze(Bitmap image,Bitmap template,int token,VisionMatcher.Hit first){
        VisionMatcher.Hit hit=null;String error=null;
        try{
            if(!OpenCVLoader.initLocal())throw new IllegalStateException("Matcher could not load");
            Mat frame=mat(image);
            try(ScanEngine engine=new ScanEngine(1)){
                ScanEngine.Result found=engine.scan(frame,Collections.singletonList(new ScanEngine.Job("practice",1,null,()->mat(template),null)),94,Collections.emptyList(),true,false,()->Thread.currentThread().isInterrupted(),n->{});
                hit=found.hits[0];
            }finally{frame.release();}
        }catch(Exception e){error="Matching unavailable: "+e.getMessage();}
        finally{image.recycle();template.recycle();}
        VisionMatcher.Hit match=hit;String message=error;
        main.post(()->{
            if(!valid(token))return;
            if(match==null){fail(message==null?"No match · keep the symbol visible and try again":message);return;}
            if(first==null){result.setText("Found symbol · checking a second screenshot");main.postDelayed(()->capture(token,match),400);return;}
            if(Math.abs(match.x-first.x)>8||Math.abs(match.y-first.y)>8){fail("Symbol moved · try again");return;}
            int[] at=new int[2];board.getLocationOnScreen(at);
            float x=match.x+match.width/2f-at[0],y=match.y+match.height/2f-at[1];
            if(x<0||y<0||x>board.getWidth()||y>board.getHeight()){fail("Match outside pad · no tap sent");return;}
            result.setText(String.format(Locale.US,"Confirmed %.1f%% · tapping symbol",match.score));
            if(!send(x,y,-1,-1,100,ok->{if(valid(token))finishExercise(ok?"Symbol matched; tap completed":"Touch cancelled");}))fail("Android did not accept the tap");
        });
    }
    static Mat mat(Bitmap b){int[] pixels=new int[b.getWidth()*b.getHeight()];b.getPixels(pixels,0,b.getWidth(),0,0,b.getWidth(),b.getHeight());return VisionMatcher.fromArgb(pixels,b.getWidth(),b.getHeight());}
    final class Board extends View {
        final Paint paint=new Paint(3);final Bitmap icon;final ArrayList<Bitmap> samples=new ArrayList<>();boolean swap;
        float[] px={.3f,.7f},py={.45f,.65f};float downX,downY;int drag=-1;
        Board(){super(PracticeActivity.this);setContentDescription("Practice pad. Received touches are counted.");
            int size=Ui.dp(PracticeActivity.this,64);icon=Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(icon);c.drawColor(Ui.RAISED);
            paint.setColor(Ui.CREAM);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(size*.09f);
            c.drawCircle(size*.5f,size*.5f,size*.32f,paint);c.drawLine(size*.3f,size*.5f,size*.7f,size*.5f,paint);c.drawLine(size*.5f,size*.3f,size*.5f,size*.7f,paint);paint.setStyle(Paint.Style.FILL);
            for(int i=0;i<9;i++){int n=Ui.dp(PracticeActivity.this,new int[]{18,28,42}[i%3]);Bitmap b=Bitmap.createBitmap(n+8,n+8,Bitmap.Config.ARGB_8888);Canvas sc=new Canvas(b);paint.setColor(i%3==0?0xffe9c66b:i%3==1?0xfff0ede3:0xff7ce2b2);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(Math.max(2,n*.1f));float left=5,top=5,right=n+3,bottom=n+3,mid=(n+8)/2f;
                switch(i%5){case 0:sc.drawLine(left,top,right,bottom,paint);sc.drawLine(right,top,left,bottom,paint);break;case 1:sc.drawCircle(mid,mid,n*.38f,paint);sc.drawLine(mid,8,mid,n,paint);sc.drawLine(8,mid,n,mid,paint);break;case 2:Path chevron=new Path();chevron.moveTo(left,top);chevron.lineTo(mid,mid);chevron.lineTo(left,bottom);chevron.moveTo(mid,top);chevron.lineTo(right,mid);chevron.lineTo(mid,bottom);sc.drawPath(chevron,paint);break;case 3:sc.drawRect(left,top,right,bottom,paint);break;default:Path triangle=new Path();triangle.moveTo(mid,top);triangle.lineTo(right,bottom);triangle.lineTo(left,bottom);triangle.close();sc.drawPath(triangle,paint);}
                samples.add(b);paint.setStyle(Paint.Style.FILL);}
        }
        Rect sampleBounds(int i){int cellW=Math.max(1,getWidth()/3),cellH=Math.max(1,getHeight()/3);int slot=swap?8-i:i;Bitmap b=samples.get(i);int x=cellW*(slot%3)+(cellW-b.getWidth())/2,y=cellH*(slot/3)+(cellH-b.getHeight())/2;return new Rect(x,y,x+b.getWidth(),y+b.getHeight());}
        Bitmap sample(int i,boolean transparent){Bitmap b=samples.get(i);if(transparent)return b.copy(Bitmap.Config.ARGB_8888,false);Rect r=sampleBounds(i);Bitmap crop=Bitmap.createBitmap(b.getWidth(),b.getHeight(),Bitmap.Config.ARGB_8888);Canvas c=new Canvas(crop);c.translate(-r.left,-r.top);drawScene(c);return crop;}
        void drawScene(Canvas c){int[] colors={0xff183d54,0xff5c344a,0xff474a22,0xff1d5360,0xff2e325e,0xff695447,0xff124340,0xff552f29,0xff303642};for(int i=0;i<9;i++){Rect r=sampleBounds(i);int slot=swap?8-i:i;float x=getWidth()*(slot%3)/3f,y=getHeight()*(slot/3)/3f,w=getWidth()/3f,h=getHeight()/3f;paint.setShader(new LinearGradient(x,y,x+w,y+h,colors[(i+(swap?3:0))%9],0xff101a2c,Shader.TileMode.CLAMP));c.drawRect(x,y,x+w,y+h,paint);paint.setShader(null);paint.setColor(0x4087abcf);for(int stripe=0;stripe<4;stripe++)c.drawLine(x,y+stripe*h/4,x+w,y+h*.25f+stripe*h/4,paint);c.drawBitmap(samples.get(i),r.left,r.top,null);}}

        @Override protected void onDraw(Canvas c){paint.setColor(Ui.RAISED);c.drawRoundRect(0,0,getWidth(),getHeight(),24,24,paint);
            if(mode.equals("smart"))drawScene(c);
            else if(mode.equals("chrono")){/* Blank until a touch is actually received. */}
            else{paint.setTextSize(Ui.dp(PracticeActivity.this,20));paint.setTextAlign(Paint.Align.CENTER);
                for(int i=0;i<2;i++){float x=px[i]*getWidth(),y=py[i]*getHeight();paint.setColor(Ui.GREEN);c.drawCircle(x,y,Ui.dp(PracticeActivity.this,24),paint);paint.setColor(Ui.BG);c.drawText(""+(i+1),x,y+Ui.dp(PracticeActivity.this,7),paint);}}
            paint.setColor(Ui.GREEN);paint.setStrokeWidth(Ui.dp(PracticeActivity.this,3));for(float[] t:traces){c.drawCircle(t[0],t[1],Ui.dp(PracticeActivity.this,7),paint);if(t[4]>0)c.drawLine(t[0],t[1],t[2],t[3],paint);}
        }
        @Override public boolean onTouchEvent(MotionEvent e){
            if(e.getAction()==MotionEvent.ACTION_DOWN){downX=e.getX();downY=e.getY();if(!active&&mode.equals("auto"))for(int i=0;i<2;i++)if(Math.hypot(downX-px[i]*getWidth(),downY-py[i]*getHeight())<Ui.dp(PracticeActivity.this,32))drag=i;return true;}
            if(e.getAction()==MotionEvent.ACTION_MOVE&&drag>=0){px[drag]=Math.max(.1f,Math.min(.9f,e.getX()/getWidth()));py[drag]=Math.max(.1f,Math.min(.9f,e.getY()/getHeight()));invalidate();return true;}
            if(e.getAction()==MotionEvent.ACTION_UP){if(mode.equals("smart")&&!active){for(int i=0;i<samples.size();i++){Rect hit=sampleBounds(i);hit.inset(-Ui.dp(PracticeActivity.this,12),-Ui.dp(PracticeActivity.this,12));if(hit.contains((int)e.getX(),(int)e.getY())){saveSample(i);break;}}drag=-1;return true;}if(drag<0){boolean swipe=Math.hypot(e.getX()-downX,e.getY()-downY)>Ui.dp(PracticeActivity.this,35);if(swipe)swipes++;else received++;traces.add(new float[]{downX,downY,e.getX(),e.getY(),swipe?1:0});if(traces.size()>40)traces.remove(0);invalidate();result.setText(received+" taps / "+swipes+" swipes · "+(swipe?"swipe":"tap")+" at "+Math.round(e.getX())+", "+Math.round(e.getY()));}drag=-1;performClick();return true;}
            if(e.getAction()==MotionEvent.ACTION_CANCEL)drag=-1;return true;
        }
        @Override public boolean performClick(){super.performClick();return true;}
    }
}
