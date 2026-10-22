package com.pratik.imagetap;

import android.content.Context;
import android.graphics.*;
import org.json.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;

final class SmartStore {
    static final class Example {
        String id,label;float[] features;float x,y,aspect;boolean location;File image;
    }
    static File folder(Context c){File f=new File(c.getFilesDir(),"learning");f.mkdirs();return f;}
    static File frame(Context c){return new File(c.getCacheDir(),"teach-screen.png");}
    static File attempted(Context c){return new File(folder(c),"last-attempt.png");}
    static float[] features(Bitmap b){Bitmap small=Bitmap.createScaledBitmap(b,24,24,true);int[] p=new int[576];small.getPixels(p,0,24,0,0,24,24);if(small!=b)small.recycle();return LearnedFeatures.extract(p);}
    static synchronized List<Example> load(Context c){
        List<Example> out=new ArrayList<>();File[] files=folder(c).listFiles((d,n)->n.endsWith(".json")&&!n.equals("history.json"));if(files==null)return out;
        Arrays.sort(files,Comparator.comparing(File::getName));
        for(File f:files)try{JSONObject j=new JSONObject(new String(Files.readAllBytes(f.toPath()),java.nio.charset.StandardCharsets.UTF_8));Example e=new Example();e.id=j.getString("id");e.label=j.getString("label");e.x=(float)j.optDouble("x");e.y=(float)j.optDouble("y");e.aspect=(float)j.getDouble("aspect");e.location=j.optBoolean("location");e.image=new File(folder(c),e.id+".png");JSONArray a=j.getJSONArray("features");e.features=new float[a.length()];for(int i=0;i<a.length();i++)e.features[i]=(float)a.getDouble(i);if(e.features.length==578&&e.image.isFile())out.add(e);}catch(Exception ignored){}
        return out;
    }
    static synchronized void save(Context c,Bitmap screen,Rect rect,String label,boolean location)throws Exception {
        if(load(c).size()>=100)throw new IOException("Maximum 100 teaching examples. Delete one first.");
        if(!Arrays.asList("Skip / close","Do not click","Unsure").contains(label))throw new IOException("Invalid label");
        if(rect.width()<8||rect.height()<8)throw new IOException("Select a larger button");
        Bitmap crop=Bitmap.createBitmap(screen,rect.left,rect.top,rect.width(),rect.height());
        String id=System.currentTimeMillis()+"_"+UUID.randomUUID();File png=new File(folder(c),id+".png");
        try{
            JSONObject j=new JSONObject();j.put("id",id);j.put("label",label);j.put("x",rect.exactCenterX()/screen.getWidth());j.put("y",rect.exactCenterY()/screen.getHeight());j.put("aspect",rect.width()/(double)rect.height());j.put("location",location);
            JSONArray a=new JSONArray();for(float v:features(crop))a.put(v);j.put("features",a);
            writeBitmap(png,crop);
            Bitmap surrounding=Bitmap.createScaledBitmap(screen,Math.min(720,screen.getWidth()),Math.max(1,Math.round(screen.getHeight()*Math.min(1f,720f/screen.getWidth()))),true);
            try(FileOutputStream out=new FileOutputStream(new File(folder(c),id+".context.jpg"))){surrounding.compress(Bitmap.CompressFormat.JPEG,80,out);}finally{if(surrounding!=screen)surrounding.recycle();}
            atomicText(new File(folder(c),id+".json"),j.toString());c.getSharedPreferences("config",0).edit().putLong("learningRevision",System.nanoTime()).apply();
        }finally{if(crop!=screen)crop.recycle();}
    }
    static synchronized void remove(Context c,Example e)throws IOException{Files.deleteIfExists(new File(folder(c),e.id+".json").toPath());Files.deleteIfExists(e.image.toPath());Files.deleteIfExists(new File(folder(c),e.id+".context.jpg").toPath());c.getSharedPreferences("config",0).edit().putLong("learningRevision",System.nanoTime()).apply();}
    static void writeBitmap(File dest,Bitmap b)throws IOException{
        File temp=new File(dest.getPath()+".tmp");try(FileOutputStream o=new FileOutputStream(temp)){if(!b.compress(Bitmap.CompressFormat.PNG,100,o))throw new IOException("Image save failed");}Files.move(temp.toPath(),dest.toPath(),StandardCopyOption.REPLACE_EXISTING);
    }
    static void atomicText(File dest,String s)throws IOException{File temp=new File(dest.getPath()+".tmp");Files.write(temp.toPath(),s.getBytes(java.nio.charset.StandardCharsets.UTF_8));Files.move(temp.toPath(),dest.toPath(),StandardCopyOption.REPLACE_EXISTING);}
    static synchronized void log(Context c,String action,String detail){try{JSONArray a=history(c),b=new JSONArray();for(int i=Math.max(0,a.length()-99);i<a.length();i++)b.put(a.get(i));b.put(new JSONObject().put("time",System.currentTimeMillis()).put("action",action).put("detail",detail));atomicText(new File(folder(c),"history.json"),b.toString());}catch(Exception ignored){}}
    static synchronized JSONArray history(Context c){try{return new JSONArray(new String(Files.readAllBytes(new File(folder(c),"history.json").toPath()),java.nio.charset.StandardCharsets.UTF_8));}catch(Exception e){return new JSONArray();}}
}
