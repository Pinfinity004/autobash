package com.pratik.imagetap;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import org.robolectric.shadows.ShadowAlertDialog;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class) @Config(sdk=34,qualifiers="w360dp-h800dp-notnight-xhdpi") @GraphicsMode(GraphicsMode.Mode.NATIVE)
public class Beta1ReviewTest {
 Context c;
 @Before public void setup(){c=RuntimeEnvironment.getApplication();TapService.instance=null;c.getSharedPreferences("config",0).edit().putBoolean("reduceMotion",true).commit();}
 @After public void clear(){TapService.instance=null;}
 File target()throws Exception{Bitmap b=Bitmap.createBitmap(24,24,Bitmap.Config.ARGB_8888);b.eraseColor(Color.WHITE);try{return TargetStore.save(c,b);}finally{b.recycle();}}
 static View description(View v,String text){if(text.contentEquals(v.getContentDescription()==null?"":v.getContentDescription()))return v;if(v instanceof ViewGroup)for(int i=0;i<((ViewGroup)v).getChildCount();i++){View found=description(((ViewGroup)v).getChildAt(i),text);if(found!=null)return found;}return null;}
 static void inputs(View v,List<EditText> out){if(v instanceof EditText)out.add((EditText)v);if(v instanceof ViewGroup)for(int i=0;i<((ViewGroup)v).getChildCount();i++)inputs(((ViewGroup)v).getChildAt(i),out);}
 @Test public void targetEditorShowsFieldSpecificErrorsAndExpandsRules()throws Exception{
  Activity a=Robolectric.buildActivity(Activity.class).setup().get();File f=target();TargetEditor.open(a,f,()->{});Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();AlertDialog d=ShadowAlertDialog.getLatestAlertDialog();List<EditText> fields=new ArrayList<>();inputs(d.getWindow().getDecorView(),fields);
  assertEquals(6,fields.size());fields.get(2).setText("6");d.getButton(-1).performClick();assertNotNull(fields.get(2).getError());assertNull(fields.get(1).getError());assertEquals(View.VISIBLE,((View)fields.get(2).getParent()).getVisibility());assertTrue(d.isShowing());assertEquals(0,TargetOptions.load(c,f).confirmationFrames);
  fields.get(2).setText("3");fields.get(3).setText("3601");d.getButton(-1).performClick();assertNotNull(fields.get(3).getError());assertNull(fields.get(2).getError());
  fields.get(3).setText("1.5");fields.get(4).setText("2.5");fields.get(5).setText(" exits ");d.getButton(-1).performClick();assertFalse(d.isShowing());TargetOptions saved=TargetOptions.load(c,f);assertEquals(3,saved.confirmationFrames);assertEquals(1500,saved.cooldownMs);assertEquals("exits",saved.tags);a.finish();
 }
 @Test public void corruptedGlobalRegionsRejectedWithoutChangingSetup()throws Exception{
  File f=target();c.getSharedPreferences("config",0).edit().putString("regions","not-json").commit();ByteArrayOutputStream bytes=new ByteArrayOutputStream();GlobalArchive.exportAll(c,bytes);c.getSharedPreferences("config",0).edit().putString("regions","[]").commit();
  try(GlobalArchive.Staged ignored=GlobalArchive.stage(c,new ByteArrayInputStream(bytes.toByteArray()))){fail("Malformed region data must not stage");}catch(org.json.JSONException expected){}
  assertEquals(Collections.singletonList(f),TargetStore.files(c));assertEquals("[]",c.getSharedPreferences("config",0).getString("regions",""));
 }
 @Test public void strictRegionsRejectCoercionBoundsAndExcess()throws Exception{
  for(String json:new String[]{"[{\"l\":-0.1,\"t\":0,\"r\":1,\"b\":1,\"a\":90}]","[{\"l\":0,\"t\":0,\"r\":1,\"b\":1,\"a\":74}]","[{\"l\":0,\"t\":0,\"r\":1,\"b\":1,\"a\":90,\"x\":\"true\"}]","[{\"l\":\"0\",\"t\":0,\"r\":1,\"b\":1,\"a\":90}]"}){try{RegionStore.decodeStrict(json);fail(json);}catch(org.json.JSONException expected){}}
  org.json.JSONArray many=new org.json.JSONArray();for(int i=0;i<21;i++)many.put(new org.json.JSONObject("{l:0,t:0,r:1,b:1,a:90}"));try{RegionStore.decodeStrict(many.toString());fail();}catch(IllegalArgumentException expected){}
  assertEquals(1,RegionStore.decodeStrict("[{\"l\":0,\"t\":0,\"r\":1,\"b\":1,\"a\":100,\"x\":true}]").size());
 }
 @Test public void presetImportPersistsExplicitDisplayOrder()throws Exception{
  File a=target(),b=target();new TargetOptions(true,0,null,"A").save(c,a);new TargetOptions(true,0,null,"B").save(c,b);TargetOrder.move(a.getParentFile(),b,0);
  ByteArrayOutputStream bytes=new ByteArrayOutputStream();PresetArchive.exportSlot(c,0,bytes);try(PresetArchive.Staged s=PresetArchive.stage(c,new ByteArrayInputStream(bytes.toByteArray()))){PresetArchive.install(c,s,1,PresetStore.folder(c,1).getName());}
  File folder=PresetStore.folder(c,1);assertTrue(new File(folder,"order.txt").isFile());List<File> files=PresetStore.files(folder);assertEquals("B",TargetOptions.load(c,files.get(0)).name);assertEquals("A",TargetOptions.load(c,files.get(1)).name);
 }
 @Test public void globalRestoreWritesOrderForEverySlot()throws Exception{
  target();ByteArrayOutputStream bytes=new ByteArrayOutputStream();GlobalArchive.exportAll(c,bytes);try(GlobalArchive.Staged s=GlobalArchive.stage(c,new ByteArrayInputStream(bytes.toByteArray()))){GlobalArchive.install(c,s);}
  for(ActionType a:ActionType.values())for(int i=0;i<3;i++)assertTrue(new File(PresetStore.folder(ActionType.scope(c,a),i),"order.txt").isFile());
 }
 @Test public void homeSetupAndNavigationRemainDiscoverable(){
  MainActivity a=Robolectric.buildActivity(MainActivity.class).setup().get();View root=a.getWindow().getDecorView();assertNotNull(ReviewUiTest.find(root,"Enable Android access"));assertNotNull(ReviewUiTest.find(root,"Start session"));Navigation77Test.render(root,"beta1-home");a.selectMode("smart");assertNotNull(description(a.getWindow().getDecorView(),"Home, selected"));a.finish();
 }
 @Test public void diagnosticsIgnoresMissingDocumentUri(){DiagnosticsActivity a=Robolectric.buildActivity(DiagnosticsActivity.class).setup().get();a.pending="example";a.onActivityResult(9,Activity.RESULT_OK,new Intent());assertFalse(a.isFinishing());Navigation77Test.render(a.getWindow().getDecorView(),"beta1-diagnostics");a.finish();}
 @Test public void reusedMaskPathsPreserveLassoEraseRestore(){
  Bitmap b=Bitmap.createBitmap(40,40,Bitmap.Config.ARGB_8888);b.eraseColor(Color.WHITE);CropView crop=new CropView(c,b);crop.selection.set(0,0,40,40);Path lasso=new Path();lasso.addRect(5,5,35,35,Path.Direction.CW);crop.edits.add(new CropView.MaskEdit(lasso,"Lasso",1));Path line=new Path();line.moveTo(20,10);line.lineTo(20,30);crop.edits.add(new CropView.MaskEdit(line,"Erase",8));crop.edits.add(new CropView.MaskEdit(line,"Restore",2));
  for(int i=0;i<3;i++){Bitmap out=crop.crop();assertEquals(0,Color.alpha(out.getPixel(1,1)));assertEquals(0,Color.alpha(out.getPixel(23,20)));assertEquals(255,Color.alpha(out.getPixel(20,20)));out.recycle();}b.recycle();
 }
}
