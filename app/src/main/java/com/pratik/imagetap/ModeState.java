package com.pratik.imagetap;
import android.content.Context;
final class ModeState {
 static String selected(Context c){String m=c.getSharedPreferences("config",0).getString("selectedMode","");if(m.equals("auto")||m.equals("smart")||m.equals("chrono"))return m;return c.getSharedPreferences("config",0).getString("runMode","recognition").equals("recognition")?"smart":"chrono";}
 static String name(Context c){return name(selected(c));}
 static String name(String m){return m.equals("auto")?"AutoTap":m.equals("chrono")?"Chrono Tap":"SmartTap";}
 static int tab(String m){return m.equals("auto")?5:m.equals("chrono")?4:1;}
 static void select(Context c,String m){if(!m.equals("auto")&&!m.equals("smart")&&!m.equals("chrono"))throw new IllegalArgumentException("Unknown mode");c.getSharedPreferences("config",0).edit().putString("selectedMode",m).putString("runMode",m.equals("chrono")?"timeline":"recognition").commit();}
 static boolean active(Context c){return TapService.instance!=null&&TapService.instance.sessionLive();}
 static String runtime(Context c){return TapService.instance==null?"Idle · Android access is not connected":TapService.instance.sessionSummary();}
}
