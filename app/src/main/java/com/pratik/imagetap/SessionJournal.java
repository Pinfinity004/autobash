package com.pratik.imagetap;
import java.util.*;
/** Bounded in-memory diagnostics: no screenshots, names, coordinates or app content. */
final class SessionJournal {
 static final SessionJournal INSTANCE=new SessionJournal();
 private final ArrayDeque<String> events=new ArrayDeque<>();private String last="";private long origin=-1;
 synchronized void add(long now,String kind,String message){String value=kind+": "+message;if(value.equals(last))return;last=value;if(origin<0)origin=now;events.addLast(String.format(Locale.US,"+%.2fs %s",(now-origin)/1000.0,value));while(events.size()>250)events.removeFirst();}
 synchronized String report(){return "AutoBash v9 development diagnostics\nIn-memory event history; Android completion is not proof of app response.\n\n"+String.join("\n",events);}
 synchronized void clear(){events.clear();last="";origin=-1;}
}
