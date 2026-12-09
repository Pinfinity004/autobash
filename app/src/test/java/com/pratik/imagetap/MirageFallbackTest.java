package com.pratik.imagetap;

import org.junit.Test;
import org.opencv.core.Rect;
import java.util.Collections;
import static org.junit.Assert.*;

public class MirageFallbackTest {
    private ScanEngine.Result result(boolean[] checked, VisionMatcher.Hit... hits) {
        return new ScanEngine.Result(hits,checked,checked.length,1,0,"");
    }

    @Test public void requiresNonemptyCompleteMiss() {
        assertFalse(MirageFallback.completeMiss(result(new boolean[0])));
        assertTrue(MirageFallback.completeMiss(result(new boolean[]{true,true},null,null)));
        assertFalse(MirageFallback.completeMiss(result(new boolean[]{true,false},null,null)));
        assertFalse(MirageFallback.completeMiss(result(new boolean[]{true,true},null,new VisionMatcher.Hit(1,1,8,8,99,96))));
    }

    @Test public void rejectsPartialOverlapWithExcludedAreaAndOutsideTargetArea() {
        Rect box=new Rect(10,10,20,20);
        RegionRules.Region blocked=new RegionRules.Region(.25f,.25f,.5f,.5f,96,true);
        assertEquals(101,MirageFallback.threshold(box,100,100,null,Collections.singletonList(blocked),96));
        RegionRules.Region area=new RegionRules.Region(.2f,0,1,1,96);
        assertEquals(101,MirageFallback.threshold(box,100,100,area,Collections.emptyList(),96));
        assertEquals(96,MirageFallback.threshold(box,100,100,null,Collections.emptyList(),96));
    }
}
