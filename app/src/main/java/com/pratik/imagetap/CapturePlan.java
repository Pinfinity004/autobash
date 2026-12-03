package com.pratik.imagetap;
import android.graphics.*;import java.util.*;
/** Maps a window screenshot to display coordinates without stretching stale geometry. */
final class CapturePlan {
 final int windowId,width,height;final Rect bounds;final List<Rect> covered;
 CapturePlan(int id,Rect b,int w,int h,List<Rect> hidden){windowId=id;bounds=new Rect(b);width=w;height=h;covered=new ArrayList<>();for(Rect r:hidden)covered.add(new Rect(r));}
 boolean sameWindow(CapturePlan other){return windowId==other.windowId&&width==other.width&&height==other.height&&bounds.equals(other.bounds)&&covered.equals(other.covered);}
 Bitmap place(Bitmap source){if(source.getWidth()!=bounds.width()||source.getHeight()!=bounds.height())return null;if(bounds.equals(new Rect(0,0,width,height)))return source;Bitmap result=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);Canvas canvas=new Canvas(result);canvas.drawColor(Color.BLACK);canvas.drawBitmap(source,bounds.left,bounds.top,null);return result;}
 List<RegionRules.Region> exclusions(){List<RegionRules.Region> out=new ArrayList<>();add(out,new Rect(0,0,width,bounds.top));add(out,new Rect(0,bounds.bottom,width,height));add(out,new Rect(0,bounds.top,bounds.left,bounds.bottom));add(out,new Rect(bounds.right,bounds.top,width,bounds.bottom));for(Rect r:covered)add(out,r);return out;}
 private void add(List<RegionRules.Region> out,Rect r){Rect clipped=new Rect(r);if(clipped.intersect(0,0,width,height)&&!clipped.isEmpty())out.add(new RegionRules.Region(clipped.left/(float)width,clipped.top/(float)height,clipped.right/(float)width,clipped.bottom/(float)height,100,true));}
}
