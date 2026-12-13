package com.trasys.weradyus;
import java.io.*;
import java.util.Arrays;

/** Byte-for-byte regression coverage for pre-Android-13 replacements. */
public final class CompatIoTest {
 private static void check(boolean ok){if(!ok)throw new AssertionError();}
 public static void main(String[] args)throws Exception{
  byte[] original=new byte[20003];for(int i=0;i<original.length;i++)original[i]=(byte)i;
  InputStream shortReads=new ByteArrayInputStream(original){public synchronized int read(byte[] b,int o,int n){return super.read(b,o,Math.min(n,7));}};
  check(Arrays.equals(original,CompatIo.readAll(shortReads)));
  ByteArrayInputStream prefix=new ByteArrayInputStream(original);
  check(Arrays.equals(Arrays.copyOf(original,128),CompatIo.readPrefix(prefix,128)));check(prefix.read()==(original[128]&255));
  check(CompatIo.readPrefix(new ByteArrayInputStream(new byte[]{1,2}),8).length==2);
  check(CompatIo.readPrefix(new ByteArrayInputStream(original),0).length==0);
  ByteArrayOutputStream out=new ByteArrayOutputStream();check(CompatIo.copy(new ByteArrayInputStream(original),out)==original.length);check(Arrays.equals(original,out.toByteArray()));
  check(CompatIo.isBlank("\t\n \u2003"));check(!CompatIo.isBlank(" a "));check(!CompatIo.isBlank("🎧"));check(CompatIo.isBlank(""));
  InputStream broken=new InputStream(){public int read()throws IOException{throw new IOException("expected");}};
  try{CompatIo.readAll(broken);throw new AssertionError();}catch(IOException expected){}
  java.util.List<String> rows=new java.util.ArrayList<>(Arrays.asList("a","b","a","c"));CompatCollections.removeIf(rows,value->value.equals("a"));check(rows.equals(Arrays.asList("b","c")));check(CompatCollections.join(" · ",rows).equals("b · c"));check(CompatCollections.join(",",java.util.Collections.emptyList()).equals(""));
  System.out.println("CompatIoTest PASS (streams, Unicode whitespace and collections)");
 }
}
