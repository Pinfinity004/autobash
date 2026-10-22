package com.pratik.imagetap;

import java.util.*;
import java.util.regex.Pattern;

/** Interpretable evidence score; never a calibrated probability. No Android dependency. */
final class SmartPolicy {
    static final Pattern DISMISS=Pattern.compile("(?i)\\b(skip(?:\\s+(?:ad|video))?|close(?:\\s+ad)?|dismiss)\\b");
    static final Pattern PROMO=Pattern.compile("(?i)\\b(install|download|shop|buy|learn more|visit|open website|play now|get app|sign up|subscribe)\\b");
    static final Pattern AD=Pattern.compile("(?i)\\b(advertisement|sponsored|skip ad|close ad|rewarded ad|ad ends|ads? remaining)\\b");
    static final Pattern COUNT=Pattern.compile("(?i)\\b(?:skip|close|ad ends?)\\s+(?:in\\s+)?[1-9][0-9]?\\b");
    static final class Candidate {
        int x,y,w,h; String text="",source="",reason=""; boolean node,enabled=true,clickable,adContext,countdown,excluded,exactRequired,exactMatch;
        double positive,negative,unknown;boolean learnedLocation,shape;int score,required=85;
        Candidate(int x,int y,int w,int h){this.x=x;this.y=y;this.w=w;this.h=h;}
        int cx(){return x+w/2;}int cy(){return y+h/2;}
        String key(){return text.toLowerCase(Locale.ROOT).replaceAll("\\d+","#")+":"+(cx()/24)+":"+(cy()/24);}
    }
    static boolean dismiss(String text){return DISMISS.matcher(text).find();}
    static boolean promo(String text){return PROMO.matcher(text).find();}
    static boolean ad(String text){return AD.matcher(text).find();}
    static Candidate evaluate(Candidate c,int screenW,int screenH){
        boolean semantic=dismiss(c.text),symbol=c.text.trim().matches("[xX×✕✖❌]|[>»]{2}");
        c.score=0;
        if(c.excluded)return reject(c,"Excluded region");
        if(!c.enabled)return reject(c,"Disabled control");
        if(c.countdown||COUNT.matcher(c.text).find())return reject(c,"Countdown is still active");
        if(promo(c.text))return reject(c,"Promotional wording — avoid");
        if(c.negative>=.92 && c.negative>=c.positive-.02)return reject(c,"Matches a Do not click example");
        if(c.unknown>=.94 && c.unknown>=c.positive-.02)return reject(c,"Matches an Unsure example");
        if(c.w<8||c.h<8||c.w>screenW*.55||c.h>screenH*.2)return reject(c,"Not a small button");
        boolean learned=c.positive>=.90&&c.positive-c.negative>=.06&&c.positive-c.unknown>=.04;
        // A labelled example can supply context only with a strong match AND its learned location.
        boolean context=c.adContext||(learned&&c.positive>=.97&&c.learnedLocation);
        if(!context)return reject(c,"Ad context not established");
        if(!semantic&&!symbol&&!learned)return reject(c,"No dismissal evidence");
        if(c.exactRequired&&!c.exactMatch)return reject(c,"Region requires an exact saved-image match");
        int evidence=0;c.score=20;
        if(semantic){c.score+=40;evidence++;}
        else if(symbol||c.shape){c.score+=15;evidence++;}
        if(c.node&&c.clickable){c.score+=20;evidence++;}
        if(learned){c.score+=25;evidence++;if(c.positive>=.97&&c.learnedLocation)c.score+=25;}
        if(c.learnedLocation){c.score+=10;evidence++;}
        boolean corner=(c.cx()<screenW*.22||c.cx()>screenW*.78)&&(c.cy()<screenH*.25||c.cy()>screenH*.75);
        if(corner)c.score+=5;
        c.score=Math.min(100,c.score);
        if(evidence<2)return reject(c,"Need another independent signal");
        c.reason=c.score>=c.required?"Dismissal evidence agrees":"Evidence below decision threshold";
        return c;
    }
    static Candidate reject(Candidate c,String reason){c.score=0;c.reason=reason;return c;}
    static Candidate choose(List<Candidate> candidates){
        Candidate first=null,second=null;
        for(Candidate c:candidates)if(c.score>=c.required){if(first==null||c.score>first.score){second=first;first=c;}else if(second==null||c.score>second.score)second=c;}
        if(first!=null&&second!=null&&first.score-second.score<8){first.reason="Ambiguous: two plausible buttons";return null;}
        return first;
    }
    /** Stable observations and one tap per appearance. Never repeats on a stuck button. */
    static final class Gate {
        String key="",blocked="";int observations,absent;long lastTap=-10000;int x,y,bx,by,bw,bh;
        boolean observe(Candidate c,long now,int delay){
            if(c==null){observations=0;key="";if(++absent>=3)blocked="";return false;}
            absent=0;String k=c.key();
            if(k.equals(key)&&Math.abs(c.cx()-x)<=10&&Math.abs(c.cy()-y)<=10)observations++;else observations=1;
            key=k;x=c.cx();y=c.cy();
            return observations>=2&&!isBlocked(c)&&now-lastTap>=Math.max(1000,delay);
        }
        void tapped(Candidate c,long now){blocked=c.key();bx=c.cx();by=c.cy();bw=c.w;bh=c.h;lastTap=now;observations=0;}
        boolean isBlocked(Candidate c){return !blocked.isEmpty()&&Math.abs(c.cx()-bx)<=Math.max(20,bw/2)&&Math.abs(c.cy()-by)<=Math.max(20,bh/2);}
        void unstable(){key="";observations=0;absent=0;}
        void reset(){key="";blocked="";observations=0;absent=0;}
    }
}
