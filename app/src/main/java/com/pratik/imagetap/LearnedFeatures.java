package com.pratik.imagetap;

/** Small example-trained nearest-neighbour classifier. Inputs are 24x24 ARGB patches. */
final class LearnedFeatures {
    static float[] extract(int[] pixels){
        if(pixels.length!=576)throw new IllegalArgumentException("24x24 pixels required");
        float[] f=new float[578];double mean=0,variance=0;
        for(int i=0;i<576;i++){int p=pixels[i];f[i]=(float)(.299*((p>>16)&255)+.587*((p>>8)&255)+.114*(p&255));mean+=f[i];}
        mean/=576;for(int i=0;i<576;i++)variance+=(f[i]-mean)*(f[i]-mean);
        double sd=Math.sqrt(variance/576);for(int i=0;i<576;i++)f[i]=(float)((f[i]-mean)/Math.max(8,sd));
        f[576]=(float)sd;f[577]=(float)mean;return f;
    }
    static double similarity(float[] a,float[] b){
        if(a.length!=578||b.length!=578||a[576]<8||b[576]<8)return 0;
        double dot=0,aa=0,bb=0;for(int i=0;i<576;i++){dot+=a[i]*b[i];aa+=a[i]*a[i];bb+=b[i]*b[i];}
        // Absolute correlation permits light/dark icon variants; negative examples still veto.
        return aa==0||bb==0?0:Math.min(1,Math.abs(dot/Math.sqrt(aa*bb)));
    }
}
