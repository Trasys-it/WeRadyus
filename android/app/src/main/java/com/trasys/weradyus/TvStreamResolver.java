package com.trasys.weradyus;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.*;

/** Recognizes extensionless live endpoints and publisher redirects before choosing a MediaSource. */
final class TvStreamResolver {
 static final class Result {final String url,mime;Result(String url,String mime){this.url=url;this.mime=mime;}}
 static Result resolve(TvDirectory.Stream stream)throws Exception {return resolve(stream.url,stream.userAgent,stream.referrer,0);}
 private static String hint(String url){try{String path=new URI(url).getPath().toLowerCase(Locale.ROOT);if(path.endsWith(".m3u8"))return "application/x-mpegURL";if(path.endsWith(".mp4")||path.endsWith(".m4v")||path.endsWith(".mov"))return "video/mp4";if(path.endsWith(".ts"))return "video/mp2t";if(path.endsWith(".webm"))return "video/webm";if(path.endsWith(".mkv"))return "video/x-matroska";if(path.endsWith(".flv"))return "video/x-flv";}catch(Exception ignored){}return "";}
 private static Result resolve(String initial,String userAgent,String referrer,int wrappers)throws Exception {
  if(wrappers>2)throw new IOException("Too many publisher wrappers");String url=TvDirectory.http(initial);if(url.isEmpty())throw new IOException("Invalid stream URL");String mime=hint(url);if(!mime.isEmpty())return new Result(url,mime);
  for(int redirect=0;redirect<8;redirect++){
   if(Thread.currentThread().isInterrupted())throw new InterruptedIOException("Cancelled");HttpURLConnection connection=(HttpURLConnection)new URL(url).openConnection();connection.setConnectTimeout(8000);connection.setReadTimeout(10000);connection.setInstanceFollowRedirects(false);connection.setRequestProperty("User-Agent",userAgent.isEmpty()?"WeRadyus/0.189":userAgent);connection.setRequestProperty("Accept-Encoding","identity");if(!referrer.isEmpty())connection.setRequestProperty("Referer",referrer);
   try{int status=connection.getResponseCode();if(status==301||status==302||status==303||status==307||status==308){String location=connection.getHeaderField("Location");if(location==null)throw new IOException("Missing redirect");url=TvDirectory.http(new URI(url).resolve(location).toString());if(url.isEmpty())throw new IOException("Invalid redirect");String type=hint(url);if(!type.isEmpty())return new Result(url,type);continue;}if(status<200||status>=300)throw new IOException("HTTP "+status);
    String type=connection.getContentType();type=type==null?"":type.toLowerCase(Locale.ROOT).split(";",2)[0].trim();if(type.contains("mpegurl"))return new Result(url,"application/x-mpegURL");if(type.startsWith("video/"))return new Result(url,type);if(type.startsWith("audio/"))throw new IOException("Audio-only stream");
    byte[] bytes;try(InputStream input=connection.getInputStream();ByteArrayOutputStream buffer=new ByteArrayOutputStream()){byte[] chunk=new byte[1024];int n;while(buffer.size()<8192&&(n=input.read(chunk,0,Math.min(chunk.length,8192-buffer.size())))!=-1){buffer.write(chunk,0,n);String prefix=new String(buffer.toByteArray(),StandardCharsets.UTF_8).trim();if(prefix.startsWith("#EXTM3U"))return new Result(url,"application/x-mpegURL");if(buffer.size()>=12&&buffer.toByteArray()[4]=='f'&&buffer.toByteArray()[5]=='t'&&buffer.toByteArray()[6]=='y'&&buffer.toByteArray()[7]=='p')return new Result(url,"video/mp4");if(Thread.currentThread().isInterrupted())throw new InterruptedIOException("Cancelled");}bytes=buffer.toByteArray();}
    String text=new String(bytes,StandardCharsets.UTF_8).replace("&amp;","&");String target="";if(type.contains("xml")||text.trim().startsWith("<?xml")||text.contains("<![CDATA[")){Matcher matcher=Pattern.compile("<(?:url|stream|location)(?:\\s[^>]*)?>\\s*(?:<!\\[CDATA\\[)?(https?://[^\\s<>\\]\\\"']+)",Pattern.CASE_INSENSITIVE).matcher(text);if(matcher.find())target=TvDirectory.http(matcher.group(1));}if(!target.isEmpty())return resolve(target,userAgent,referrer,wrappers+1);
    throw new IOException("Endpoint does not expose a video stream");
   }finally{connection.disconnect();}
  }throw new IOException("Too many redirects");
 }
}
