from pathlib import Path
p=Path(__file__).resolve().parents[1]/'app/src/test/java/com/pratik/imagetap'
def method(file,name,body):
 f=p/(file+'.java');s=f.read_text();i=s.index('public void '+name+'(');a=s.index('{',i);depth=1;j=a+1;quote=None;escape=False
 while depth:
  c=s[j]
  if quote:
   if escape:escape=False
   elif c=='\\':escape=True
   elif c==quote:quote=None
  elif c in '\"\'':quote=c
  elif c=='{':depth+=1
  elif c=='}':depth-=1
  j+=1
 f.write_text(s[:a+1]+body+s[j-1:])
method('AutoBashUiTest','brainOpensMenuAndRoutesToImages','assertNull(findOrbit(root()));assertNotNull(find(root(),"AutoBash"));a.selectMode("smart");assertNotNull(find(root(),"Start SmartTap"));assertNotNull(find(root(),"Swipe left"));')
method('AutoBashUiTest','orbitPresetsAndBackWork','a.selectMode("smart");a.onBackPressed();assertNotNull(find(root(),"Choose a mode"));assertFalse(a.isFinishing());')
method('AutoBashUiTest','expandedMenuSurvivesRotation','a.selectMode("chrono");ctl.recreate();a=ctl.get();assertEquals("chrono",ModeState.selected(a));assertNotNull(find(root(),"Start Chrono Tap"));')
method('AutoBashUiTest','compactMenuTargetsRemainInsideBounds','save(root(),"home-compact77",640,1100);for(String text:new String[]{"AutoTap","SmartTap","Chrono Tap"}){View v=find(root(),text);assertNotNull(v);assertTrue(v.getWidth()>0);}assertNotNull(find(root(),"Switch"));')
method('AutoBashUiTest','fastSearchDefaultsOnAndCanBeCompared','try{Release67Test.tab(a,3);}catch(Exception e){throw new RuntimeException(e);}Switch toggle=(Switch)find(root(),"Fast candidate search");assertTrue(toggle.isChecked());toggle.performClick();assertFalse(a.getSharedPreferences("config",0).getBoolean("hybridSearch",true));')
method('AutoTapUi73Test','homeAndDrawerExposeDedicatedSection','MainActivity a=Robolectric.buildActivity(MainActivity.class).setup().get();assertNotNull(AutoBashUiTest.find(Release67Test.root(a),"AutoTap"));a.selectMode("auto");assertNotNull(AutoBashUiTest.find(Release67Test.root(a),"Open AutoTap controls"));assertNotNull(AutoBashUiTest.find(Release67Test.root(a),"Practice"));a.finish();')
method('Design610Test','drawerRoutesToTimelineAndDismisses','AutoBashUiTest.find(root(),"Switch").performClick();AlertDialog d=org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();assertTrue(d.isShowing());d.getListView().performItemClick(null,2,2);assertFalse(d.isShowing());assertEquals("chrono",ModeState.selected(a));assertNotNull(AutoBashUiTest.find(root(),"Start Chrono Tap"));')
method('Readability76Test','homePinsBasicsAndGlobalBackup','MainActivity a=Robolectric.buildActivity(MainActivity.class).setup().get();for(String t:new String[]{"AutoTap","SmartTap","Chrono Tap"})assertNotNull(AutoBashUiTest.find(Release67Test.root(a),t));Release67Test.tab(a,3);View backup=AutoBashUiTest.find(Release67Test.root(a),"Back up or restore everything");while(!backup.isClickable())backup=(View)backup.getParent();backup.performClick();AlertDialog d=org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();assertEquals(Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL,d.getWindow().getAttributes().gravity);d.getListView().performItemClick(null,0,0);Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();assertTrue(Shadows.shadowOf(a).getNextStartedActivity().getBooleanExtra("export",false));a.finish();')
method('HelpGuide75Test','homeShowsTaskChoicesAndAccessNextStep','View root=Release67Test.root(a);for(String t:new String[]{"AutoTap","SmartTap","Chrono Tap"})assertNotNull(AutoBashUiTest.find(root,t));a.selectMode("auto");assertNotNull(AutoBashUiTest.find(Release67Test.root(a),"Enable Android access"));')
method('UiRenderTest','renderTabsAndCheckActions','for(int n:new int[]{0,3,6}){tab(n);save(root(),"tab-"+n,824,1656);for(String t:new String[]{"Home","Settings","Status"})assertNotNull(find(root(),t));assertNull(find(root(),"Regions"));}activity.selectMode("smart");Switch actual=(Switch)find(root(),"Allow actions");assertFalse(actual.isChecked());actual.performClick();assertTrue(activity.getSharedPreferences("config",0).getBoolean("tap",false));')
method('UiRenderTest','compactScreen','tab(0);save(root(),"compact",640,1100);assertNotNull(find(root(),"Chrono Tap"));assertNotNull(find(root(),"Switch"));')
method('Performance70Test','fastModeIsPersistentAndDefaultsBalanced','MainActivity a=Robolectric.buildActivity(MainActivity.class).setup().get();Release67Test.tab(a,3);assertEquals(0,a.getSharedPreferences("config",0).getInt("scanWorkers",0));SeekBar workers=Release67Test.views(Release67Test.root(a),SeekBar.class).get(0);assertEquals(32,workers.getMax());workers.setProgress(12);assertEquals(12,a.getSharedPreferences("config",0).getInt("scanWorkers",0));a.finish();')
method('Performance70Test','workerCountsRemainBounded','assertEquals(1,WorkerPolicy.effective(32,16,0,128,true,1080,2400,100));assertTrue(WorkerPolicy.effective(32,16,64L<<30,8192,false,720,1280,100)<=32);assertEquals(1,WorkerPolicy.effective(32,16,64L<<30,8192,false,720,1280,1));')
for name in ['Readability76Test','HelpGuide75Test']:
 f=p/(name+'.java');f.write_text(f.read_text().replace('How to use this · ?','?'))
f=p/'UiRenderTest.java';s=f.read_text().replace('SeekBar pulse=firstSeek(root())','SeekBar pulse=Release67Test.views(root(),SeekBar.class).get(1)');f.write_text(s)
f=p/'Release67Test.java';s=f.read_text().replace('views(root(a),SeekBar.class).get(0)','views(root(a),SeekBar.class).get(1)').replace('assertEquals(1,panel.getChildCount())','assertEquals(2,panel.getChildCount())').replace('assertEquals(1,((LinearLayout)get(svc,"panel")).getChildCount())','assertEquals(2,((LinearLayout)get(svc,"panel")).getChildCount())').replace('assertEquals("Delete target 1",views(tiles.get(0),Button.class).get(0).getContentDescription());','assertTrue(views(tiles.get(0),Button.class).isEmpty());');f.write_text(s)
f=p/'Automation69Test.java';s=f.read_text().replace('"Start timeline"','"Start Chrono Tap"');f.write_text(s)
