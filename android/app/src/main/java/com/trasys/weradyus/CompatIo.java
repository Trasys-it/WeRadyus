package com.trasys.weradyus;

import java.io.*;

/** Stream operations available on every supported Android release (API 23+). */
final class CompatIo {
 private CompatIo() {}
 static byte[] readAll(InputStream in) throws IOException {
  ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buffer=new byte[8192];int n;
  while((n=in.read(buffer))!=-1){if(out.size()>32*1024*1024-n)throw new IOException("Response too large");out.write(buffer,0,n);}
  return out.toByteArray();
 }
 static byte[] readPrefix(InputStream in,int limit) throws IOException {
  if(limit<0)throw new IllegalArgumentException("Negative limit");
  ByteArrayOutputStream out=new ByteArrayOutputStream(Math.min(limit,8192));byte[] buffer=new byte[8192];
  while(out.size()<limit){int n=in.read(buffer,0,Math.min(buffer.length,limit-out.size()));if(n==-1)break;out.write(buffer,0,n);}
  return out.toByteArray();
 }
 static long copy(InputStream in,OutputStream out) throws IOException {
  byte[] buffer=new byte[8192];long total=0;int n;while((n=in.read(buffer))!=-1){out.write(buffer,0,n);total+=n;}return total;
 }
 static boolean isBlank(String text){for(int i=0;i<text.length();){int cp=text.codePointAt(i);if(!Character.isWhitespace(cp))return false;i+=Character.charCount(cp);}return true;}
}
