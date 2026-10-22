package com.pratik.imagetap;
public class LearnedFeaturesTest {
    static void check(boolean b,String msg){if(!b)throw new AssertionError(msg);}
    public static void main(String[] args){int[] x=new int[576],inverse=new int[576],bar=new int[576],flat=new int[576];for(int y=0;y<24;y++)for(int xx=0;xx<24;xx++){int i=y*24+xx;boolean cross=Math.abs(xx-y)<2||Math.abs(xx+y-23)<2;x[i]=cross?0xffffffff:0xff000000;inverse[i]=cross?0xff000000:0xffffffff;bar[i]=Math.abs(xx-12)<3?0xffffffff:0xff000000;flat[i]=0xff888888;}float[] a=LearnedFeatures.extract(x);check(LearnedFeatures.similarity(a,a)>.999,"identical");check(LearnedFeatures.similarity(a,LearnedFeatures.extract(inverse))>.999,"light dark variant");check(LearnedFeatures.similarity(a,LearnedFeatures.extract(bar))<.9,"different symbol");check(LearnedFeatures.similarity(a,LearnedFeatures.extract(flat))==0,"flat rejected");System.out.println("LearnedFeaturesTest: passed");}
}
