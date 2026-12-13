package com.trasys.weradyus;
import java.util.*;

public final class PlayerUpdatesTest {
 static void check(boolean pass,String why){if(!pass)throw new AssertionError(why);}
 static List<String> order(List<String> all,List<String> visible){List<String> out=new ArrayList<>();for(int i:FavoriteOrder.permutation(all,visible))out.add(all.get(i));return out;}
 public static void main(String[] args){
  PodcastSeekSteps seek=new PodcastSeekSteps();
  check(seek.add("episode",60000,600000,10000,0)==70000,"first forward tap");
  check(seek.add("episode",60000,600000,10000,100)==80000,"second tap accumulates despite stale controller position");
  check(seek.add("episode",60000,600000,10000,200)==90000&&seek.count()==3,"third tap reaches 30 seconds with x3 feedback");
  check(seek.add("episode",60000,600000,-10000,300)==80000&&seek.count()==1,"direction change subtracts from pending target and resets multiplier");
  check(seek.add("episode",60000,600000,-10000,400)==70000&&seek.count()==2,"repeated rewind accumulates");
  check(seek.add("episode",120000,600000,10000,2000)==130000&&seek.count()==1,"new burst uses actual playback position");
  check(seek.add("new-episode",5000,600000,-10000,2100)==0&&seek.count()==1,"episode switch and start bound");
  seek.reset();check(seek.add("new-episode",590000,600000,10000,2200)==600000,"end bound");
  check(seek.add("new-episode",590000,600000,10000,2300)==600000,"repeated taps cannot pass duration");
  seek.reset();check(seek.add("episode",Long.MAX_VALUE-5,-1,10000,2400)==Long.MAX_VALUE,"overflow-safe unknown duration");
  seek.reset();check(seek.add("episode",200000,600000,-10000,2500)==190000&&seek.count()==1,"manual reset discards pending target");
  List<String> all=Arrays.asList("A","B","C","D","E");
  check(order(all,Arrays.asList("E","A","B","C","D")).equals(Arrays.asList("E","A","B","C","D")),"last favorite dragged first");
  check(order(all,Arrays.asList("B","C","D","E","A")).equals(Arrays.asList("B","C","D","E","A")),"first favorite dragged last");
  check(order(all,Arrays.asList("E","B")).equals(Arrays.asList("A","E","C","D","B")),"filtered drag preserves hidden slots");
  check(order(all,Arrays.asList("missing","E","B")).equals(Arrays.asList("A","E","C","D","B")),"removed favorite ignored while new/unseen favorites survive");
  check(order(all,Collections.emptyList()).equals(all),"empty drop cannot remove favorites");
  check(order(Arrays.asList("A","A","B"),Arrays.asList("B","A")).equals(Arrays.asList("B","A","A")),"legacy duplicate IDs do not lose metadata entries");
  Random random=new Random(185);for(int trial=0;trial<100;trial++){List<String> visible=new ArrayList<>(all);Collections.shuffle(visible,random);List<Integer> permutation=FavoriteOrder.permutation(all,visible);check(new HashSet<>(permutation).size()==all.size(),"every result retains each original JSON entry exactly once");check(order(all,visible).equals(visible),"shuffled full-list order");}
  System.out.println("PASS: rapid +/-10-second taps, x2/x3 bursts, direction/reset/episode/boundary handling, and favorite permutations including filtered and changed lists");
 }
}
