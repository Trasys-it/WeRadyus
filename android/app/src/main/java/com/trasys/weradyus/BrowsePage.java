package com.trasys.weradyus;
import java.util.*;
final class BrowsePage {
 static <T> List<T> slice(List<T> rows,int page,int size){if(page<0||size<=0)return Collections.emptyList();long start=(long)page*size;if(start>=rows.size())return Collections.emptyList();return new ArrayList<>(rows.subList((int)start,(int)Math.min(rows.size(),start+size)));}
}
