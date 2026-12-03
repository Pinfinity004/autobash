package com.pratik.imagetap;
import android.app.*;import android.content.*;import android.os.*;import android.net.Uri;import android.widget.*;import java.io.*;
public class GlobalTransferActivity extends Activity {
 boolean exporting,busy;GlobalArchive.Staged staged;TextView status;
 static void launch(Activity a,boolean export){a.startActivity(new Intent(a,GlobalTransferActivity.class).putExtra("export",export));}
 public void onCreate(Bundle b){super.onCreate(b);Ui.window(this);if(TapService.instance!=null)TapService.instance.stopSession("Global backup");exporting=getIntent().getBooleanExtra("export",false);LinearLayout root=Ui.column(this);root.setPadding(Ui.dp(this,24),Ui.dp(this,48),Ui.dp(this,24),Ui.dp(this,24));root.setBackgroundColor(Ui.BG);root.addView(Ui.label(this,exporting?"Export everything":"Restore everything",26,Ui.CREAM));status=Ui.label(this,"All actions • 21 preset slots • layouts • settings",16,Ui.MUTED);root.addView(status);setContentView(root);if(b!=null){status.setText("File operation interrupted. Return and try again.");Button back=Ui.button(this,"Back",true);root.addView(back);back.setOnClickListener(v->finish());return;}Intent i=new Intent(exporting?Intent.ACTION_CREATE_DOCUMENT:Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(exporting?"application/zip":"*/*");if(exporting)i.putExtra(Intent.EXTRA_TITLE,"AutoBash-everything.autobash.zip");try{startActivityForResult(i,1);}catch(ActivityNotFoundException e){error("No file picker is available.");}}
 protected void onActivityResult(int r,int code,Intent data){super.onActivityResult(r,code,data);if(r!=1)return;if(busy)return;if(code!=RESULT_OK||data==null||data.getData()==null){finish();return;}Uri uri=data.getData();busy=true;status.setText(exporting?"Saving the whole app setup…":"Checking the backup…");new Thread(()->{try{if(exporting){try(OutputStream o=getContentResolver().openOutputStream(uri,"wt")){if(o==null)throw new IOException("Cannot write this file.");GlobalArchive.exportAll(this,o);}runOnUiThread(()->{busy=false;if(isFinishing()||isDestroyed())return;status.setText("Everything exported.");sheet(Ui.dialog(this).setTitle("Backup saved").setMessage("This file contains all action presets, regions, timelines, Auto Tap layouts and portable settings. Restore it from Settings → Back up or restore everything.").setPositiveButton("Done",(d,w)->finish()).create());});}else{GlobalArchive.Staged ready;try(InputStream in=getContentResolver().openInputStream(uri)){if(in==null)throw new IOException("Cannot read this file.");ready=GlobalArchive.stage(this,in);}runOnUiThread(()->{busy=false;if(isFinishing()||isDestroyed()){ready.close();return;}if(staged!=null)staged.close();staged=ready;sheet(Ui.dialog(this).setTitle("Replace the whole app setup?").setMessage(staged.count()+" images across all 21 slots, plus layouts and settings. Current collections will be replaced. Export your current setup first if you want to keep it. Actions remain OFF after restore.").setNegativeButton("Cancel",(d,w)->finish()).setPositiveButton("Replace & restore",(d,w)->install()).setOnCancelListener(d->finish()).create());});}}catch(Exception e){runOnUiThread(()->{busy=false;error(e.getMessage());});}},"global-backup").start();}
 void install(){
  if(busy||staged==null||isFinishing()||isDestroyed())return;
  final GlobalArchive.Staged restoring=staged;
  staged=null; // The worker owns this staging tree until install finishes.
  busy=true;status.setText("Restoring…");
  new Thread(()->{
   String failure=null;
   try{GlobalArchive.install(getApplicationContext(),restoring);}
   catch(Exception e){failure=e.getMessage();if(failure==null)failure="Restore could not finish.";}
   finally{restoring.close();}
   final String message=failure;
   runOnUiThread(()->{busy=false;if(isFinishing()||isDestroyed())return;
    if(message!=null)error(message);
    else{Toast.makeText(this,"Restored. Review your setup before enabling actions.",Toast.LENGTH_LONG).show();finish();}
   });
  },"global-restore").start();
 }
 void sheet(AlertDialog d){if(isFinishing()||isDestroyed()){if(staged!=null&&!busy)staged.close();return;}d.show();Ui.sheet(d);}
 void error(String s){if(isFinishing()||isDestroyed())return;sheet(Ui.dialog(this).setTitle("Backup could not finish").setMessage(s).setPositiveButton("Back",(d,w)->finish()).create());}
 public void onBackPressed(){if(!busy)finish();else Toast.makeText(this,"Please wait for the file operation.",Toast.LENGTH_SHORT).show();}
 protected void onDestroy(){if(staged!=null&&!busy)staged.close();super.onDestroy();}
}
