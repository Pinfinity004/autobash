package com.pratik.imagetap;
/** Pure rules used by recognition and independently testable without Android. */
final class DecisionPolicy {
 static int frames(int override,boolean global){return override==0?(global?2:1):Math.max(1,Math.min(5,override));}
 static boolean cooling(long now,long previous,long cooldown){return previous>=0&&now-previous<Math.max(0,cooldown);}
 static boolean ambiguous(double best,double runnerUp,double margin){return margin>0&&Double.isFinite(runnerUp)&&best-runnerUp<margin;}
}
