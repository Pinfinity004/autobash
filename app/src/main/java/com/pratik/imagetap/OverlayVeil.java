package com.pratik.imagetap;
import android.view.View;import java.util.*;
/** Idempotent visibility lease: never reveals a window that was already hidden. */
final class OverlayVeil implements AutoCloseable {
 private final List<View> hidden=new ArrayList<>();private boolean closed;
 OverlayVeil(Collection<View> views){for(View v:views)if(v!=null&&v.getVisibility()==View.VISIBLE){hidden.add(v);v.setVisibility(View.INVISIBLE);}}
 boolean empty(){return hidden.isEmpty();}
 public void close(){if(closed)return;closed=true;for(View v:hidden)if(v.getVisibility()==View.INVISIBLE)v.setVisibility(View.VISIBLE);hidden.clear();}
}
