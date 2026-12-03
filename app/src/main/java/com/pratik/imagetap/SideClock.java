package com.pratik.imagetap;
/** Independent, completion-relative timer; missed deadlines never accumulate. */
final class SideClock {
 long interval,due,remaining;boolean playing,pending;long completed;
 SideClock(long interval){setInterval(interval);remaining=interval;}
 void setInterval(long value){if(value<100||value>3600000)throw new IllegalArgumentException("Use 0.1–3600 seconds");interval=value;}
 void play(long now){if(playing||pending)return;playing=true;due=now+remaining;}
 void pause(long now){if(playing&&!pending)remaining=Math.max(0,due-now);playing=false;}
 boolean ready(long now){return playing&&!pending&&now>=due;}
 boolean take(long now){if(!ready(now))return false;pending=true;return true;}
 void finish(long now,boolean ok){if(!pending)return;pending=false;remaining=interval;if(ok)completed++;else playing=false;due=now+interval;}
 long left(long now){return playing&&!pending?Math.max(0,due-now):remaining;}
}
