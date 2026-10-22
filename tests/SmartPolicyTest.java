package com.pratik.imagetap;
import java.util.*;
public class SmartPolicyTest {
    static void check(boolean b,String msg){if(!b)throw new AssertionError(msg);}
    static SmartPolicy.Candidate button(){SmartPolicy.Candidate c=new SmartPolicy.Candidate(900,40,80,40);c.text="Skip ad";c.node=true;c.clickable=true;c.adContext=true;return c;}
    static SmartPolicy.Candidate score(SmartPolicy.Candidate c){return SmartPolicy.evaluate(c,1080,2400);}
    public static void main(String[] args){
        SmartPolicy.Candidate c=score(button());check(c.score>=85,"UI-labelled skip with context");
        c=button();c.text="Install now";check(score(c).score==0,"Never install");
        c=button();c.text="Skip ad Install";check(score(c).score==0,"Promo veto overrides skip");
        c=button();c.adContext=false;check(score(c).score==0,"Needs ad context");
        c=button();c.enabled=false;check(score(c).score==0,"Disabled node");
        c=button();c.countdown=true;check(score(c).score==0,"Wait countdown");
        c=button();c.text="Skip in 5";check(score(c).score==0,"Text countdown");
        c=button();c.excluded=true;check(score(c).score==0,"Excluded");
        c=button();c.negative=.99;c.positive=.98;check(score(c).score==0,"Negative example veto");
        c=button();c.unknown=.99;check(score(c).score==0,"Unsure veto");
        c=button();c.text="X";c.node=false;c.clickable=false;check(score(c).score<85,"Corner X alone insufficient");
        c.positive=.99;c.learnedLocation=true;check(score(c).score>=85,"Strong taught X and learned location");
        c=button();c.text="";c.node=false;c.clickable=false;c.positive=.99;c.learnedLocation=true;c.adContext=false;check(score(c).score>=85,"Strong known visual and location");
        c=button();c.exactRequired=true;check(score(c).score==0,"100 region requires exact image");c.exactMatch=true;check(score(c).score>0,"Exact image accepted");
        c=score(button());SmartPolicy.Candidate d=score(button());d.x=20;check(SmartPolicy.choose(Arrays.asList(c,d))==null,"Ambiguous choices abstain");
        SmartPolicy.Gate g=new SmartPolicy.Gate();check(!g.observe(c,1000,0),"First frame");check(g.observe(c,1500,0),"Second frame");g.tapped(c,1500);check(!g.observe(c,5000,0),"No repeated tap");check(!g.observe(c,5500,0),"Still blocked");g.unstable();g.unstable();g.unstable();check(!g.observe(c,5700,0),"OCR failures never rearm a tapped button");c.x+=3;check(!g.observe(c,5800,0),"Small coordinate jitter never rearms");c.x-=3;
        g.observe(null,6000,0);g.observe(null,6500,0);g.observe(null,7000,0);check(!g.observe(c,7500,0),"Reappearance frame1");check(g.observe(c,8000,0),"Reappearance frame2");
        g.reset();c=score(button());g.observe(c,9000,0);c.x+=60;check(!g.observe(c,9500,0),"Moving target not stable");
        System.out.println("SmartPolicyTest: passed");
    }
}
