package com.pratik.imagetap;

import android.content.res.AssetManager;
import android.util.Log;
import org.json.*;
import org.opencv.core.*;
import org.opencv.imgproc.Imgproc;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.BooleanSupplier;
import java.util.zip.CRC32;

/** Worker-confined discovery. The existing dispatcher still owns every action. */
final class MirageFallback {
    private static synchronized native boolean load(AssetManager assets);
    private static synchronized native byte[] describe(byte[] rgb, int width, int height);
    private boolean attempted, available;
    private final Map<String,List<Item>> references = new HashMap<>();

    static boolean completeMiss(ScanEngine.Result result) {
        if (result.checked.length == 0) return false;
        for (int i=0; i<result.checked.length; i++)
            if (!result.checked[i] || result.hits[i] != null) return false;
        return true;
    }

    private static final class Item {
        final boolean text;
        final String label;
        final Rect box;
        final double score;
        Item(boolean text, String label, Rect box, double score) {
            this.text=text; this.label=label; this.box=box; this.score=score;
        }
    }

    private static List<Item> inspect(Mat rgba) throws JSONException {
        int w=rgba.cols(), h=rgba.rows();
        Mat rgb=new Mat();
        byte[] bytes;
        try {
            Imgproc.cvtColor(rgba,rgb,Imgproc.COLOR_RGBA2RGB);
            bytes=new byte[Math.multiplyExact(Math.multiplyExact(w,h),3)];
            rgb.get(0,0,bytes);
        } finally { rgb.release(); }
        byte[] output=describe(bytes,w,h);
        if (output==null) throw new IllegalStateException("Mirage inference failed");
        JSONObject json=new JSONObject(new String(output,StandardCharsets.UTF_8));
        List<Item> found=new ArrayList<>();
        for (String section : new String[]{"text","objects"}) {
            boolean text=section.equals("text");
            JSONArray items=json.optJSONArray(section);
            if (items==null) continue;
            for (int i=0;i<items.length();i++) {
                JSONObject item=items.optJSONObject(i);
                if (item==null) continue;
                String label=item.optString(text?"string":"name","").trim().toLowerCase(Locale.ROOT).replaceAll("\\s+"," ");
                JSONArray b=item.optJSONArray("bbox");
                double score=item.optDouble("score",Double.NaN);
                if (label.length()<(text?3:1) || b==null || b.length()!=4 || !(score>=0.5 && score<=1)) continue;
                double l=b.optDouble(0), t=b.optDouble(1), r=b.optDouble(2), d=b.optDouble(3);
                if (!(0<=l && l<r && r<=1000 && 0<=t && t<d && d<=1000)) continue;
                int x=(int)Math.floor(l*w/1000), y=(int)Math.floor(t*h/1000);
                Rect box=new Rect(x,y,(int)Math.ceil(r*w/1000)-x,(int)Math.ceil(d*h/1000)-y);
                found.add(new Item(text,label,box,score));
            }
        }
        return found;
    }

    static int threshold(Rect box, int w,int h, RegionRules.Region target, List<RegionRules.Region> regions,int base) {
        double l=box.x/(double)w,t=box.y/(double)h,r=(box.x+box.width)/(double)w,b=(box.y+box.height)/(double)h;
        if (target!=null && (l<target.left || r>target.right || t<target.top || b>target.bottom)) return 101;
        int local=0;
        for (RegionRules.Region area:regions) {
            if (l>=area.right || r<=area.left || t>=area.bottom || b<=area.top) continue;
            if (area.excluded) return 101;
            local=Math.max(local,area.accuracy);
        }
        return local==0?base:local;
    }

    static long checksum(Mat frame, Rect box) {
        CRC32 crc=new CRC32();
        byte[] row=new byte[box.width*4];
        for (int y=box.y;y<box.y+box.height;y++) {
            frame.get(y,box.x,row);
            crc.update(row);
        }
        return crc.getValue();
    }

    void search(AssetManager assets, Mat screen,List<ScanEngine.Job> jobs,ScanEngine.Result scan,
                List<RegionRules.Region> regions,int base,BooleanSupplier cancelled) {
        if (!completeMiss(scan) || cancelled.getAsBoolean()) return;
        try {
            if (!attempted) {
                attempted=true;
                System.loadLibrary("autobash_mirage");
                available=load(assets);
            }
            if (!available) return;
            Set<String> keys=new HashSet<>();
            for (ScanEngine.Job job:jobs) keys.add(job.key);
            references.keySet().retainAll(keys);
            int indexed=0;
            for (ScanEngine.Job job:jobs) {
                if (cancelled.getAsBoolean()) return;
                if (references.containsKey(job.key)) continue;
                if (indexed++==2) return; // Yield between indexing batches so normal scans keep running.
                Mat crop=job.loader.get();
                if (crop==null) return;
                try { references.put(job.key,inspect(crop)); } finally { crop.release(); }
            }
            if (cancelled.getAsBoolean()) return;
            List<Item> scene=inspect(screen);
            VisionMatcher.Hit winner=null;
            int winnerIndex=-1;
            for (int i=0;i<jobs.size();i++) {
                if (cancelled.getAsBoolean()) return;
                ScanEngine.Job job=jobs.get(i);
                List<Item> refs=references.get(job.key);
                // Mixed labels in one reference crop cannot identify a unique tap point.
                List<Item> labels=new ArrayList<>();
                for (Item ref:refs) if (ref.text) labels.add(ref);
                if (labels.isEmpty()) labels.addAll(refs);
                if (labels.size()!=1) continue;
                Item ref=labels.get(0);
                for (Item live:scene) {
                    if (live.text!=ref.text || !ref.label.equals(live.label)) continue;
                    Rect box=live.box;
                    int required=threshold(box,screen.cols(),screen.rows(),job.area,regions,base);
                    if (required>100) continue;
                    double score=100*Math.min(ref.score,live.score);
                    VisionMatcher.Hit candidate;
                    if (live.text) {
                        if (score<required) continue;
                        candidate=new VisionMatcher.Hit(box.x,box.y,box.width,box.height,score,required);
                    } else {
                        Mat target=job.loader.get();
                        if (target==null) continue;
                        try (VisionMatcher.Frame frame=new VisionMatcher.Frame(screen.submat(0,screen.rows(),0,screen.cols()),screen.cols(),base,regions)) {
                            frame.cancelled=cancelled;
                            VisionMatcher.Hit proposal=new VisionMatcher.Hit(box.x,box.y,box.width,box.height,score,required);
                            candidate=VisionMatcher.recheck(frame,target,proposal,job.area,System.nanoTime()+250000000L);
                        } finally { target.release(); }
                        if (candidate==null) continue;
                    }
                    if (winner!=null) return; // The preset or the screen has multiple plausible targets.
                    winner=candidate;
                    winnerIndex=i;
                }
            }
            if (winner!=null && !cancelled.getAsBoolean()) {
                Rect box=new Rect(winner.x,winner.y,winner.width,winner.height);
                if(threshold(box,screen.cols(),screen.rows(),jobs.get(winnerIndex).area,regions,base)>winner.score) return;
                winner.mirageChecksum=checksum(screen,box);
                scan.hits[winnerIndex]=winner;
                Log.d("AutoBash","Mirage fallback found preset target "+(winnerIndex+1));
            }
        } catch (LinkageError | RuntimeException | JSONException failure) {
            Log.w("AutoBash","Mirage fallback unavailable",failure);
        }
    }
}
