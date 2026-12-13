package com.trasys.weradyus;
import java.util.*;

/** Reorders only the visible favorites' slots; all stored entries and metadata survive. */
final class FavoriteOrder {
 static List<Integer> permutation(List<String> all,List<String> visible){
  Set<String> selected=new HashSet<>(visible);Map<String,ArrayDeque<Integer>> byId=new HashMap<>();
  List<Integer> result=new ArrayList<>(),slots=new ArrayList<>(),ordered=new ArrayList<>();
  for(int i=0;i<all.size();i++){result.add(i);if(selected.contains(all.get(i))){slots.add(i);ArrayDeque<Integer> queue=byId.get(all.get(i));if(queue==null){queue=new ArrayDeque<>();byId.put(all.get(i),queue);}queue.add(i);}}
  for(String id:visible){ArrayDeque<Integer> queue=byId.get(id);if(queue!=null&&!queue.isEmpty())ordered.add(queue.removeFirst());}
  Set<Integer> used=new HashSet<>(ordered);for(int index:slots)if(!used.contains(index))ordered.add(index);
  for(int i=0;i<slots.size();i++)result.set(slots.get(i),ordered.get(i));
  return result;
 }
}
