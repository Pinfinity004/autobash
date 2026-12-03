package com.pratik.imagetap;
import java.util.*;
/** Greedy measured-cost assignment; deterministic tie breaking and bounded costs. */
final class WorkBalancer {
 static int[] assign(List<String> keys,Map<String,Long> costs,int count){int lanes=Math.max(1,count);int[] result=new int[keys.size()];long[] load=new long[lanes];List<Integer> order=new ArrayList<>();for(int i=0;i<keys.size();i++)order.add(i);order.sort((a,b)->Long.compare(cost(costs,keys.get(b)),cost(costs,keys.get(a))));for(int id:order){int best=Math.floorMod(keys.get(id).hashCode(),lanes);for(int n=0;n<lanes;n++)if(load[n]<load[best])best=n;result[id]=best;load[best]+=cost(costs,keys.get(id));}return result;}
 static long cost(Map<String,Long> costs,String key){return Math.max(1,Math.min(10000000000L,costs.getOrDefault(key,1000000L)));}
}
