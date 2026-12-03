package com.pratik.imagetap;
import android.content.Context;
import org.json.*;
import java.util.*;
final class RegionStore {
    static List<RegionRules.Region> decodeStrict(String json)throws JSONException{
        JSONArray a=new JSONArray(json);if(a.length()>20)throw new IllegalArgumentException("Too many screen regions");
        List<RegionRules.Region> regions=new ArrayList<>(a.length());
        for(int i=0;i<a.length();i++){
            JSONObject r=a.getJSONObject(i);
            double l=number(r,"l"),t=number(r,"t"),right=number(r,"r"),bottom=number(r,"b"),accuracy=number(r,"a");
            if(l<0||t<0||right>1||bottom>1||right<=l||bottom<=t||accuracy<75||accuracy>100||accuracy!=Math.rint(accuracy))throw new JSONException("Invalid screen region bounds or accuracy");
            Object excluded=r.opt("x");
            if(excluded!=null&&!(excluded instanceof Boolean))throw new JSONException("Invalid exclusion flag");
            regions.add(new RegionRules.Region((float)l,(float)t,(float)right,(float)bottom,(int)accuracy,Boolean.TRUE.equals(excluded)));
        }
        return regions;
    }
    private static double number(JSONObject object,String key)throws JSONException{
        Object value=object.get(key);
        if(!(value instanceof Number)||!Double.isFinite(((Number)value).doubleValue()))throw new JSONException("Invalid region number: "+key);
        return ((Number)value).doubleValue();
    }
    static List<RegionRules.Region> decode(String json){
        List<RegionRules.Region> regions=new ArrayList<>();
        try{JSONArray a=new JSONArray(json);for(int i=0;i<Math.min(20,a.length());i++){
            try{JSONObject r=a.getJSONObject(i);regions.add(new RegionRules.Region((float)r.getDouble("l"),(float)r.getDouble("t"),(float)r.getDouble("r"),(float)r.getDouble("b"),r.getInt("a"),r.optBoolean("x",false)));}catch(JSONException|IllegalArgumentException ignored){}
        }}catch(JSONException ignored){}return regions;
    }
    static List<RegionRules.Region> load(Context c){return decode(c.getSharedPreferences("config",0).getString("regions","[]"));}
    static void save(Context c,List<RegionRules.Region> regions){
        JSONArray a=new JSONArray();for(RegionRules.Region r:regions){try{JSONObject o=new JSONObject();o.put("l",r.left);o.put("t",r.top);o.put("r",r.right);o.put("b",r.bottom);o.put("a",r.accuracy);o.put("x",r.excluded);a.put(o);}catch(JSONException e){throw new IllegalArgumentException("Could not save area",e);}}
        c.getSharedPreferences("config",0).edit().putString("regions",a.toString()).apply();
    }
}
