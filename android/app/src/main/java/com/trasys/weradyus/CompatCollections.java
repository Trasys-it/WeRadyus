package com.trasys.weradyus;
import java.util.*;

/** Collection helpers without API 24 Java-library default methods. */
final class CompatCollections {
 interface Filter<T>{boolean test(T value);}
 static <T> void removeIf(Collection<T> values,Filter<T> filter){Iterator<T> it=values.iterator();while(it.hasNext())if(filter.test(it.next()))it.remove();}
 static String join(String separator,Iterable<String> values){StringBuilder text=new StringBuilder();boolean first=true;for(String value:values){if(!first)text.append(separator);text.append(value);first=false;}return text.toString();}
}
