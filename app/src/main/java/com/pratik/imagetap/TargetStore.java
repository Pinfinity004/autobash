package com.pratik.imagetap;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import java.io.*;
import java.util.*;
final class TargetStore {
    static File folder(Context c) { File f=new File(c.getFilesDir(),"targets"); f.mkdirs(); return f; }
    static List<File> files(Context c) {
        File[] a=folder(c).listFiles((d,n)->n.endsWith(".png"));
        List<File> out=new ArrayList<>(); if(a!=null) Collections.addAll(out,a);
        out.sort(Comparator.comparing(File::getName)); return out;
    }
    static void save(Context c, Bitmap b) throws IOException {
        if(files(c).size()>=100) throw new IOException("Maximum 100 targets. Delete one first.");
        File f=new File(folder(c),"Target_"+System.currentTimeMillis()+"_"+UUID.randomUUID()+".png");
        try(FileOutputStream o=new FileOutputStream(f)) { if(!b.compress(Bitmap.CompressFormat.PNG,100,o)) throw new IOException("Could not save image"); }
    }
    static Bitmap thumbnail(File f) {
        BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;BitmapFactory.decodeFile(f.getAbsolutePath(),o);
        o.inSampleSize=1;while(Math.max(o.outWidth,o.outHeight)/o.inSampleSize>180)o.inSampleSize*=2;
        o.inJustDecodeBounds=false;return BitmapFactory.decodeFile(f.getAbsolutePath(),o);
    }
    static Bitmap load(File f) { return BitmapFactory.decodeFile(f.getAbsolutePath()); }
    static File backupRoot(Context c){File f=new File(c.getFilesDir(),"merge-backups");f.mkdirs();return f;}
    static List<File> backups(Context c){return MergeStorage.backups(backupRoot(c));}
    static void merge(Context c,List<File> group,File keep)throws IOException{MergeStorage.merge(backupRoot(c),group,keep);}
    static void undoMerge(Context c)throws IOException{MergeStorage.undoMerge(folder(c),backupRoot(c));}
}
