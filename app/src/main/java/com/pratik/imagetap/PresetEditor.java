package com.pratik.imagetap;
import android.app.*;import android.widget.*;
final class PresetEditor {
 static void open(Activity a,Runnable changed){
  LinearLayout form=Ui.column(a);int p=Ui.dp(a,18);form.setPadding(p,p,p,p);form.addView(Ui.label(a,"Each slot keeps its own images and image options automatically. Global scan settings and screen regions stay shared.",13,Ui.MUTED));
  AlertDialog dialog=new AlertDialog.Builder(a).setTitle("Three presets").setView(form).setNegativeButton("Done",null).create();
  for(int i=0;i<PresetStore.COUNT;i++){final int slot=i;String name=PresetStore.name(a,i);form.addView(Ui.label(a,(PresetStore.active(a)==i?"● ":"")+name+" · "+PresetStore.files(PresetStore.folder(a,i)).size()+" images",16,Ui.TEXT));LinearLayout row=new LinearLayout(a);form.addView(row);
   Button use=Ui.button(a,"Open",false),rename=Ui.button(a,"Rename",false),save=Ui.button(a,"Save here",false);for(Button b:new Button[]{use,rename,save}){b.setTextSize(11);row.addView(b,new LinearLayout.LayoutParams(0,Ui.dp(a,48),1));}
   use.setOnClickListener(v->{PresetStore.open(a,slot);if(TapService.instance!=null)TapService.instance.refreshTargets();dialog.dismiss();changed.run();});
   rename.setOnClickListener(v->nameDialog(a,slot,false,dialog,changed));save.setOnClickListener(v->nameDialog(a,slot,true,dialog,changed));
  }dialog.show();
 }
 static void nameDialog(Activity a,int slot,boolean copy,AlertDialog parent,Runnable changed){EditText name=new EditText(a);name.setSingleLine(true);name.setText(PresetStore.name(a,slot));AlertDialog d=new AlertDialog.Builder(a).setTitle(copy?"Save current set to slot "+(slot+1):"Rename preset").setMessage(copy?"This replaces the selected slot's saved set. Your current collection stays intact.":"Choose a name for this collection.").setView(name).setNegativeButton("Cancel",null).setPositiveButton(copy?"Save":"Rename",null).create();d.show();d.getButton(-1).setOnClickListener(v->{String n=name.getText().toString().trim();if(n.isEmpty()){name.setError("Enter a name");return;}d.dismiss();parent.dismiss();if(TapService.instance!=null)TapService.instance.refreshTargets();ProgressDialog busy=new ProgressDialog(a);busy.setMessage(copy?"Saving preset…":"Renaming…");busy.setCancelable(false);busy.show();new Thread(()->{String error=null;try{if(copy)PresetStore.copyCurrent(a,slot,n);else PresetStore.rename(a,slot,n);}catch(Exception e){error=e.getMessage();}String result=error;a.runOnUiThread(()->{if(!a.isDestroyed()){busy.dismiss();if(result!=null)Toast.makeText(a,result,Toast.LENGTH_LONG).show();else{if(TapService.instance!=null)TapService.instance.refreshTargets();changed.run();}}});},"preset-save").start();});}
}
