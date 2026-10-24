package com.pratik.imagetap;

import android.app.*;import android.os.*;import android.content.*;import android.graphics.*;import android.view.*;import android.widget.*;import java.io.*;

/** Manual labels only: outcomes never silently become positive training data. */
public class TeachActivity extends Activity {
    private Bitmap screen;private CropView crop;
    private final java.util.concurrent.ExecutorService loader=java.util.concurrent.Executors.newSingleThreadExecutor();
    @Override public void onCreate(Bundle b){super.onCreate(b);Ui.window(this);TextView loading=new TextView(this);loading.setText("Loading teaching screen…");setContentView(loading);
        loader.execute(()->{try{
            final Bitmap loaded;
            if(getIntent().getData()!=null)loaded=ImageDecoder.decodeBitmap(ImageDecoder.createSource(getContentResolver(),getIntent().getData()),(decoder,info,src)->{decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);if((long)info.getSize().getWidth()*info.getSize().getHeight()>20000000)throw new IllegalArgumentException("Use a normal phone screenshot");});
            else loaded=BitmapFactory.decodeFile((getIntent().getBooleanExtra("attempt",false)?SmartStore.attempted(this):SmartStore.frame(this)).getAbsolutePath());
            if(loaded==null)throw new IOException("No captured screen yet. Use Teach on the floating panel.");
            runOnUiThread(()->{if(isFinishing()||isDestroyed()){loaded.recycle();return;}screen=loaded;show();});
        }catch(Exception e){runOnUiThread(()->{if(!isDestroyed()){Toast.makeText(this,e.getMessage(),Toast.LENGTH_LONG).show();finish();}});}});
    }
    private void show(){
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(Ui.dp(this,20),Ui.dp(this,20),Ui.dp(this,20),Ui.dp(this,16));root.setBackgroundColor(Ui.BG);setContentView(root);
        TextView title=new TextView(this);title.setText("Teach a control\nDraw around one button. Pinch to zoom.");title.setTextSize(18);title.setPadding(0,0,0,Ui.dp(this,12));root.addView(title);
        crop=new CropView(this,screen);
        if(getIntent().getBooleanExtra("cropped",false))crop.selection.set(0,0,screen.getWidth(),screen.getHeight());
        if(getIntent().getBooleanExtra("attempt",false)){android.content.SharedPreferences p=getSharedPreferences("config",0);int x=p.getInt("attemptX",0),y=p.getInt("attemptY",0);crop.selection.set(x,y,x+p.getInt("attemptW",0),y+p.getInt("attemptH",0));}root.addView(crop,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout tools=new LinearLayout(this);root.addView(tools);
        add(tools,"−",()->crop.zoom(1/1.5f));add(tools,"+",()->crop.zoom(1.5f));add(tools,"Fit",()->crop.resetView());
        ToggleButton move=new ToggleButton(this);move.setTextOn("Move");move.setTextOff("Select");move.setChecked(false);tools.addView(move,new LinearLayout.LayoutParams(0,-2,1));move.setOnCheckedChangeListener((v,on)->crop.setPanMode(on));
        CheckBox location=new CheckBox(this);location.setText("Full-screen ad screenshot: learn this button’s location");location.setChecked(getIntent().getData()==null&&!getIntent().getBooleanExtra("cropped",false));root.addView(location);
        TextView note=new TextView(this);note.setText("Use location only for a complete ad screenshot, not a cropped icon.");note.setTextSize(12);note.setPadding(0,0,0,Ui.dp(this,8));root.addView(note);
        for(String label:new String[]{"Skip / close","Do not click","Unsure"}){Button button=new Button(this);button.setText("Save as "+label);root.addView(button);button.setOnClickListener(v->{try{
            RectF r=crop.selection;if(r.isEmpty())throw new IllegalArgumentException("Draw a box around the button first");Rect rect=new Rect(Math.max(0,(int)r.left),Math.max(0,(int)r.top),Math.min(screen.getWidth(),(int)Math.ceil(r.right)),Math.min(screen.getHeight(),(int)Math.ceil(r.bottom)));
            SmartStore.save(this,screen,rect,label,location.isChecked());Toast.makeText(this,"Example saved. It will be used in the next scan.",Toast.LENGTH_LONG).show();finish();
        }catch(Exception e){Toast.makeText(this,e.getMessage(),Toast.LENGTH_LONG).show();}});}
        Button done=new Button(this);done.setText("Cancel");root.addView(done);done.setOnClickListener(v->finish());Ui.polish(root);Ui.enter(root);
    }
    private void add(LinearLayout row,String text,Runnable action){Button b=new Button(this);b.setText(text);row.addView(b,new LinearLayout.LayoutParams(0,-2,1));b.setOnClickListener(v->action.run());}
    @Override protected void onDestroy(){loader.shutdownNow();if(screen!=null)screen.recycle();super.onDestroy();}
}
