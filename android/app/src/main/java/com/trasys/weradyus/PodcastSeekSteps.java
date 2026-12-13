package com.trasys.weradyus;

/** Keeps rapid taps cumulative even before the remote controller reports the last seek. */
final class PodcastSeekSteps {
 static final long BURST_MS=1200;
 private String media="";private long target,lastTap=-1;private int direction,count;
 long add(String id,long reported,long duration,long delta,long now){
  boolean burst=lastTap>=0&&now>=lastTap&&now-lastTap<=BURST_MS&&media.equals(id);
  long base=Math.max(0,burst?target:reported);
  int nextDirection=delta<0?-1:1;
  count=burst&&direction==nextDirection?Math.min(count+1,1000000):1;
  direction=nextDirection;media=id;lastTap=now;
  target=delta>0&&base>Long.MAX_VALUE-delta?Long.MAX_VALUE:Math.max(0,base+delta);
  if(duration>0)target=Math.min(duration,target);
  return target;
 }
 int count(){return count;}
 void reset(){media="";lastTap=-1;target=0;direction=0;count=0;}
}
