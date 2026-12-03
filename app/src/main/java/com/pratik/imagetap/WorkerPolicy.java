package com.pratik.imagetap;
/** Native frame workspaces dominate memory; a user request is an upper bound. */
final class WorkerPolicy {
 static int effective(int requested,int cores,long availableBytes,int memoryClass,boolean lowRam,int width,int height,int targets){
  int desired=requested==0?Math.min(8,Math.max(1,cores)):Math.max(1,Math.min(32,requested));
  long budget=Math.min(Math.max(32L<<20,availableBytes/8),Math.max(32L<<20,(long)memoryClass*1024*1024));
  long lane=24L*1024*1024+Math.max(1L,(long)width*height)*48L;
  int cap=(int)Math.max(1,Math.min(32,budget/lane));
  if(lowRam)cap=Math.min(cap,2);
  return Math.max(1,Math.min(Math.min(desired,cap),Math.max(1,targets)));
 }
}
