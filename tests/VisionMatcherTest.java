package com.pratik.imagetap;
import org.opencv.core.*;
import org.opencv.imgproc.Imgproc;
import java.util.*;
public class VisionMatcherTest {
    static void require(boolean b,String message){if(!b)throw new AssertionError(message);}
    static Mat target(String text){Mat m=new Mat(40,56,CvType.CV_8UC4,new Scalar(50,70,95,255));Imgproc.rectangle(m,new Point(1,1),new Point(54,38),new Scalar(130,190,80,255),2);Imgproc.putText(m,text,new Point(6,29),Imgproc.FONT_HERSHEY_SIMPLEX,.65,new Scalar(240,225,200,255),2);return m;}
    static Mat screen(){return new Mat(360,240,CvType.CV_8UC4,new Scalar(20,24,29,255));}
    static void insert(Mat frame,Mat patch,int x,int y){Mat roi=frame.submat(y,y+patch.rows(),x,x+patch.cols());patch.copyTo(roi);roi.release();}
    static VisionMatcher.Hit find(Mat frame,Mat target,int accuracy,List<RegionRules.Region> areas){try(VisionMatcher.Frame f=new VisionMatcher.Frame(frame,720,accuracy,areas)){return VisionMatcher.find(f,target,null,System.nanoTime()+4000000000L);}}
    public static void main(String[] args){
        nu.pattern.OpenCV.loadLocally();Core.setNumThreads(2);List<RegionRules.Region> none=Collections.emptyList();Mat t=target("A3");
        Mat s=screen();insert(s,t,71,143);VisionMatcher.Hit h=find(s,t,100,none);require(h!=null&&h.x==71&&h.y==143,"Exact original-resolution placement at 100%");
        Mat bright=t.clone();Core.add(bright,new Scalar(15,15,15,0),bright);s=screen();insert(s,bright,80,120);h=find(s,t,94,none);require(h!=null&&Math.abs(h.x-80)<=1,"Brightness tolerance via normalized correlation");
        s=screen();insert(s,bright,80,120);require(find(s,t,100,none)==null,"100% rejects a brightness near-match");
        Mat onePixel=t.clone();byte[] changed=new byte[4];onePixel.get(2,2,changed);changed[2]^=1;onePixel.put(2,2,changed);s=screen();insert(s,onePixel,71,143);require(find(s,t,100,none)==null,"100% detects even a one-pixel difference");onePixel.release();
        Mat scaled=new Mat();Imgproc.resize(t,scaled,new Size(62,44),0,0,Imgproc.INTER_LINEAR);s=screen();insert(s,scaled,100,180);h=find(s,t,92,none);require(h!=null&&Math.abs(h.x-100)<=2,"Scale variation recognition");
        s=screen();require(find(s,t,75,none)==null,"Uniform background must not match even at 75%");
        Mat wrongColor=t.clone();byte[] colors=new byte[(int)wrongColor.total()*4];wrongColor.get(0,0,colors);for(int i=0;i<colors.length;i+=4){int red=colors[i]&255,green=colors[i+1]&255,blue=colors[i+2]&255;if(red<220&&green<220&&blue<220){colors[i]=(byte)Math.min(255,red+140);colors[i+1]=(byte)Math.max(0,green-45);colors[i+2]=(byte)Math.max(0,blue-65);}}wrongColor.put(0,0,colors);s=screen();insert(s,wrongColor,71,143);require(find(s,t,75,none)==null,"Wrong color must not trigger just because its area is similar");wrongColor.release();
        Mat wrong=target("B8");s=screen();insert(s,wrong,71,143);require(find(s,t,96,none)==null,"Same palette / wrong text distractor rejected");
        s=screen();insert(s,t,71,143);require(find(s,t,90,Arrays.asList(new RegionRules.Region(.2f,.35f,.4f,.6f,90,true)))==null,"Excluded area rejects intersecting candidate, not just center");
        s=screen();insert(s,bright,70,10);insert(s,bright,70,180);h=find(s,t,96,Arrays.asList(new RegionRules.Region(0,0,1,.3f,90),new RegionRules.Region(0,.4f,1,.8f,100)));require(h!=null&&h.y<100,"Regional strictness rejects middle near-match but accepts top");
        Mat alpha=new Mat(40,56,CvType.CV_8UC4,new Scalar(0,0,0,0));Imgproc.putText(alpha,"Q7",new Point(3,30),Imgproc.FONT_HERSHEY_SIMPLEX,.75,new Scalar(255,255,255,255),2);
        s=screen();byte[] ap=new byte[40*56*4];alpha.get(0,0,ap);Mat composite=new Mat(40,56,CvType.CV_8UC4,new Scalar(20,24,29,255));byte[] cp=new byte[ap.length];composite.get(0,0,cp);for(int i=0;i<40*56;i++)if((ap[i*4+3]&255)>32)for(int c=0;c<4;c++)cp[i*4+c]=ap[i*4+c];composite.put(0,0,cp);insert(s,composite,130,230);
        h=find(s,alpha,90,none);require(h!=null&&Math.abs(h.x-130)<=1,"Single-color transparent icon silhouette recognized");
        Mat big=new Mat(960,720,CvType.CV_8UC4,new Scalar(20,24,29,255));insert(big,t,301,477);try(VisionMatcher.Frame f=new VisionMatcher.Frame(big,480,100,none)){h=VisionMatcher.find(f,t,null,System.nanoTime()+4000000000L);require(h!=null&&h.x==301&&h.y==477,"Coarse location refines exact full-resolution coordinates");}
        Mat trackingScreen=screen();insert(trackingScreen,t,71,143);VisionMatcher.Hit prior=find(trackingScreen,t,94,none);trackingScreen=screen();insert(trackingScreen,t,78,150);try(VisionMatcher.Frame f=new VisionMatcher.Frame(trackingScreen,720,94,none)){h=VisionMatcher.find(f,t,prior,System.nanoTime()+4000000000L);require(h!=null&&Math.abs(h.x-78)<=1,"Tracking finds a nearby moving target");}
        trackingScreen=screen();insert(trackingScreen,t,170,300);try(VisionMatcher.Frame f=new VisionMatcher.Frame(trackingScreen,720,94,none)){h=VisionMatcher.find(f,t,prior,System.nanoTime()+4000000000L);require(h!=null&&Math.abs(h.x-170)<=1,"Tracking falls back to the full screen after a large move");}
        t.release();bright.release();scaled.release();wrong.release();alpha.release();composite.release();System.out.println("PASS native vision: exact, brightness, scale, background and text distractors, excluded overlap, regional thresholds, alpha icons, full-resolution refinement");
    }
}
