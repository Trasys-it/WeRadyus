package com.trasys.weradyus;
import java.util.*;
public final class BrowsePageTest {
 static void check(boolean value){if(!value)throw new AssertionError();}
 public static void main(String[] args){List<Integer> rows=Arrays.asList(0,1,2,3,4);check(BrowsePage.slice(rows,0,2).equals(Arrays.asList(0,1)));check(BrowsePage.slice(rows,2,2).equals(Collections.singletonList(4)));check(BrowsePage.slice(rows,3,2).isEmpty());check(BrowsePage.slice(rows,Integer.MAX_VALUE,Integer.MAX_VALUE).isEmpty());check(BrowsePage.slice(rows,-1,2).isEmpty());check(BrowsePage.slice(rows,0,0).isEmpty());List<Integer> copy=BrowsePage.slice(rows,0,2);copy.clear();check(rows.size()==5);check(Geography.continentOf("IT").equals("EU"));check(Geography.continentOf("US").equals("NA"));check(Geography.continentOf("BR").equals("SA"));check(Geography.continentOf("JP").equals("AS"));check(Geography.continentOf("ZA").equals("AF"));check(Geography.continentOf("AU").equals("OC"));System.out.println("PASS: browsing pagination, overflow, bounds, list isolation and continent routing");}
}
