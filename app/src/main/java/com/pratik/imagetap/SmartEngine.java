package com.pratik.imagetap;

import android.content.Context;
import android.graphics.*;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.*;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import com.google.android.gms.tasks.*;
import org.opencv.core.*;
import org.opencv.imgproc.Imgproc;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Local OCR + native proposals + user-trained nearest-neighbour classification. */
final class SmartEngine implements AutoCloseable {
    final TextRecognizer ocr=TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
    private Task<Text> pending;private int offset;
    static final class Snapshot {
        String packageName="",text="";boolean available;final List<SmartPolicy.Candidate> nodes=new ArrayList<>();
    }
    static final class Result {
        final List<SmartPolicy.Candidate> candidates=new ArrayList<>();SmartPolicy.Candidate chosen;
        String explanation="No dismissal found",screenText="";boolean complete=true;int[] signature;
    }
    Result scan(Context context,Bitmap screen,Snapshot ui,List<RegionRules.Region> areas,int threshold){
        Result result=new Result();int w=screen.getWidth(),h=screen.getHeight();result.signature=signature(screen);
        // Remove excluded pixels before OCR or proposal generation. UI nodes receive the same exclusion rule.
        Bitmap visible=screen.copy(Bitmap.Config.ARGB_8888,true);Canvas canvas=new Canvas(visible);Paint black=new Paint();black.setColor(Color.BLACK);
        for(RegionRules.Region r:areas)if(r.excluded)canvas.drawRect(r.left*w,r.top*h,r.right*w,r.bottom*h,black);
        try{
            for(SmartPolicy.Candidate c:ui.nodes)if(!excluded(c,areas,w,h))result.candidates.add(c);
            StringBuilder words=new StringBuilder();for(SmartPolicy.Candidate c:result.candidates)words.append(c.text).append('\n');
            if(pending!=null&&!pending.isComplete()){result.complete=false;result.explanation="Text recognition is busy • waiting";return result;}
            Bitmap input=visible.copy(Bitmap.Config.ARGB_8888,false);
            pending=ocr.process(InputImage.fromBitmap(input,0));pending.addOnCompleteListener(Runnable::run,t->input.recycle());
            try{
                Text text=Tasks.await(pending,1800,TimeUnit.MILLISECONDS);
                for(Text.TextBlock block:text.getTextBlocks())for(Text.Line line:block.getLines()){
                    android.graphics.Rect r=line.getBoundingBox();if(r==null)continue;
                    SmartPolicy.Candidate c=new SmartPolicy.Candidate(r.left,r.top,r.width(),r.height());c.text=line.getText();c.source="OCR";
                    if(!excluded(c,areas,w,h)){words.append(c.text).append('\n');result.candidates.add(c);}
                }
            }catch(Exception e){result.complete=false;result.explanation="OCR unavailable or still loading • retrying";return result;}
            result.screenText=words.toString();
            boolean ad=SmartPolicy.ad(result.screenText)||result.screenText.matches("(?is).*\\b(?:Ad|Advertisement)\\s*(?:\\n|$).*");
            boolean countdown=SmartPolicy.COUNT.matcher(result.screenText).find();
            List<SmartStore.Example> examples=SmartStore.load(context);
            proposals(visible,result.candidates);
            // Seed search with saved positive templates; bounded round robin across the whole set.
            List<SmartStore.Example> positive=new ArrayList<>();for(SmartStore.Example e:examples)if(e.label.equals("Skip / close"))positive.add(e);
            if(!positive.isEmpty()){
                int[] pixels=new int[w*h];visible.getPixels(pixels,0,w,0,0,w,h);
                try(VisionMatcher.Frame frame=new VisionMatcher.Frame(VisionMatcher.fromArgb(pixels,w,h),720,90,areas)){
                    long deadline=System.nanoTime()+350000000L;
                    for(int j=0;j<Math.min(2,positive.size());j++){
                        SmartStore.Example e=positive.get((offset++)%positive.size());Bitmap b=BitmapFactory.decodeFile(e.image.getPath());if(b==null)continue;
                        int[] p=new int[b.getWidth()*b.getHeight()];b.getPixels(p,0,b.getWidth(),0,0,b.getWidth(),b.getHeight());Mat template=VisionMatcher.fromArgb(p,b.getWidth(),b.getHeight());b.recycle();
                        try{VisionMatcher.Hit hit=VisionMatcher.find(frame,template,null,deadline);if(hit!=null){SmartPolicy.Candidate c=new SmartPolicy.Candidate(hit.x,hit.y,hit.width,hit.height);c.source="Saved pattern";result.candidates.add(c);}}finally{template.release();}
                        if(System.nanoTime()>deadline)break;
                    }
                }
            }
            List<SmartPolicy.Candidate> dedup=new ArrayList<>();
            for(SmartPolicy.Candidate c:result.candidates){
                if(c.x<0||c.y<0||c.w<8||c.h<8||c.x+c.w>w||c.y+c.h>h)continue;
                if(c.w>w*.55||c.h>h*.2)continue;
                SmartPolicy.Candidate existing=null;for(SmartPolicy.Candidate old:dedup)if(overlap(old,c)>.45){existing=old;break;}
                if(existing!=null){if(!c.text.isEmpty()&&!existing.text.contains(c.text))existing.text+=" "+c.text;existing.node|=c.node;existing.clickable|=c.clickable;existing.enabled&=c.enabled;}else dedup.add(c);
            }
            result.candidates.clear();result.candidates.addAll(dedup);
            for(SmartPolicy.Candidate c:result.candidates){
                c.adContext=ad;c.countdown=countdown;
                for(SmartPolicy.Candidate timer:result.candidates)if(timer.text.trim().matches("(?:0:)?[0-9]?[1-9]s?")&&Math.hypot(timer.cx()-c.cx(),timer.cy()-c.cy())<Math.max(80,w*.09))c.countdown=true;
                c.required=threshold;c.excluded=excluded(c,areas,w,h);
                boolean hasRegion=false;for(RegionRules.Region r:areas)if(!r.excluded&&c.cx()>=r.left*w&&c.cx()<=r.right*w&&c.cy()>=r.top*h&&c.cy()<=r.bottom*h){c.required=hasRegion?Math.max(c.required,r.accuracy):r.accuracy;hasRegion=true;c.exactRequired|=r.accuracy==100;}
                Bitmap crop=Bitmap.createBitmap(screen,c.x,c.y,c.w,c.h);
                try{
                    float[] descriptor=SmartStore.features(crop);
                    for(SmartStore.Example e:examples){
                        double ratio=(c.w/(double)c.h)/e.aspect;if(ratio<.65||ratio>1.54)continue;
                        double sim=LearnedFeatures.similarity(descriptor,e.features);
                        if(e.label.equals("Do not click"))c.negative=Math.max(c.negative,sim);
                        else if(e.label.equals("Unsure"))c.unknown=Math.max(c.unknown,sim);
                        else if(sim>c.positive){c.positive=sim;c.learnedLocation=e.location&&Math.hypot(c.cx()/(double)w-e.x,c.cy()/(double)h-e.y)<.12;
                            if(c.exactRequired&&sim>.999){Bitmap original=BitmapFactory.decodeFile(e.image.getPath());if(original!=null){c.exactMatch=crop.sameAs(original);original.recycle();}}
                        }
                    }
                }finally{if(crop!=screen)crop.recycle();}
                SmartPolicy.evaluate(c,w,h);
            }
            result.chosen=SmartPolicy.choose(result.candidates);
            result.candidates.sort((a,b)->Integer.compare(b.score,a.score));
            if(result.chosen!=null)result.explanation=result.chosen.reason+" • score "+result.chosen.score+"/"+result.chosen.required;
            else if(!result.candidates.isEmpty())result.explanation=result.candidates.get(0).reason;
            return result;
        }finally{visible.recycle();}
    }
    static boolean excluded(SmartPolicy.Candidate c,List<RegionRules.Region> areas,int w,int h){for(RegionRules.Region r:areas)if(r.excluded&&c.x+c.w>r.left*w&&c.x<r.right*w&&c.y+c.h>r.top*h&&c.y<r.bottom*h)return true;return false;}
    static double overlap(SmartPolicy.Candidate a,SmartPolicy.Candidate b){int intersection=Math.max(0,Math.min(a.x+a.w,b.x+b.w)-Math.max(a.x,b.x))*Math.max(0,Math.min(a.y+a.h,b.y+b.h)-Math.max(a.y,b.y));return intersection/(double)Math.max(1,Math.min(a.w*a.h,b.w*b.h));}
    private void proposals(Bitmap screen,List<SmartPolicy.Candidate> out){
        int w=screen.getWidth(),h=screen.getHeight();double scale=Math.min(1,720.0/w);Bitmap small=Bitmap.createScaledBitmap(screen,(int)(w*scale),(int)(h*scale),true);int[] p=new int[small.getWidth()*small.getHeight()];small.getPixels(p,0,small.getWidth(),0,0,small.getWidth(),small.getHeight());Mat rgba=VisionMatcher.fromArgb(p,small.getWidth(),small.getHeight()),gray=new Mat(),edges=new Mat(),hierarchy=new Mat();if(small!=screen)small.recycle();List<MatOfPoint> contours=new ArrayList<>();
        try{Imgproc.cvtColor(rgba,gray,Imgproc.COLOR_RGBA2GRAY);Imgproc.Canny(gray,edges,60,150);Imgproc.findContours(edges,contours,hierarchy,Imgproc.RETR_LIST,Imgproc.CHAIN_APPROX_SIMPLE);
            // Sort larger useful outlines first; cap work on noisy screens.
            contours.sort((a,b)->Double.compare(Imgproc.boundingRect(b).area(),Imgproc.boundingRect(a).area()));int count=0;
            for(MatOfPoint contour:contours){org.opencv.core.Rect r=Imgproc.boundingRect(contour);if(r.width<10||r.height<10||r.width>150||r.height>100)continue;
                int pad=3,x=Math.max(0,(int)((r.x-pad)/scale)),y=Math.max(0,(int)((r.y-pad)/scale));int right=Math.min(w,(int)((r.x+r.width+pad)/scale)),bottom=Math.min(h,(int)((r.y+r.height+pad)/scale));
                SmartPolicy.Candidate c=new SmartPolicy.Candidate(x,y,right-x,bottom-y);c.source="Visual proposal";out.add(c);if(++count>=100)break;
            }
        }finally{for(MatOfPoint c:contours)c.release();rgba.release();gray.release();edges.release();hierarchy.release();}
    }
    static int[] signature(Bitmap b){Bitmap s=Bitmap.createScaledBitmap(b,24,40,true);int[] p=new int[960];s.getPixels(p,0,24,0,0,24,40);if(s!=b)s.recycle();return p;}
    static double change(int[] a,int[] b){if(a==null||b==null||a.length!=b.length)return 1;long diff=0;for(int i=0;i<a.length;i++)for(int shift:new int[]{0,8,16})diff+=Math.abs(((a[i]>>shift)&255)-((b[i]>>shift)&255));return diff/(a.length*3.0*255);}
    @Override public void close(){ocr.close();}
}
