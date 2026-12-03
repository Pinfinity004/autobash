package com.pratik.imagetap;
import android.view.*;import java.util.*;
/** Keep accessibility controls visible while an intersecting gesture passes beneath. */
final class TouchPassThrough implements AutoCloseable {
 final WindowManager wm;final Map<View,Integer> flags=new LinkedHashMap<>();boolean closed;
 TouchPassThrough(WindowManager manager,Collection<View> views){wm=manager;try{for(View v:views)if(v!=null&&v.isShown()&&v.getLayoutParams() instanceof WindowManager.LayoutParams){WindowManager.LayoutParams p=(WindowManager.LayoutParams)v.getLayoutParams();if((p.flags&WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE)!=0)continue;flags.put(v,p.flags);p.flags|=WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;wm.updateViewLayout(v,p);}}catch(RuntimeException e){close();throw e;}}
 boolean empty(){return flags.isEmpty();}
 public void close(){if(closed)return;closed=true;for(Map.Entry<View,Integer> e:flags.entrySet()){View v=e.getKey();if(v.getLayoutParams() instanceof WindowManager.LayoutParams){WindowManager.LayoutParams p=(WindowManager.LayoutParams)v.getLayoutParams();p.flags=(p.flags&~WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE)|(e.getValue()&WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE);try{wm.updateViewLayout(v,p);}catch(RuntimeException ignored){}}}flags.clear();}
}
