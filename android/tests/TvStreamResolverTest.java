package com.trasys.weradyus;
import java.net.*;import java.nio.charset.StandardCharsets;import java.util.*;import org.json.*;import com.sun.net.httpserver.*;
public final class TvStreamResolverTest {
 static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
 static TvDirectory.Stream stream(String url)throws Exception{return new TvDirectory.Stream(new JSONObject().put("url",url).put("user_agent","TestAgent").put("referrer","https://publisher.example/"));}
 static void response(HttpExchange request,String type,String text)throws java.io.IOException {byte[] bytes=text.getBytes(StandardCharsets.UTF_8);request.getResponseHeaders().set("Content-Type",type);request.sendResponseHeaders(200,bytes.length);request.getResponseBody().write(bytes);request.close();}
 public static void main(String[] args)throws Exception {
  HttpServer server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);String base="http://127.0.0.1:"+server.getAddress().getPort();
  server.createContext("/live",request->{check("TestAgent".equals(request.getRequestHeaders().getFirst("User-Agent")),"stream UA");check("https://publisher.example/".equals(request.getRequestHeaders().getFirst("Referer")),"stream referrer");response(request,"text/plain","#EXTM3U\n#EXT-X-TARGETDURATION:10\n#EXTINF:10,\nsegment.ts\n");});
  server.createContext("/mime",request->response(request,"application/vnd.apple.mpegurl; charset=utf-8","#EXTM3U\n"));
  server.createContext("/video",request->response(request,"video/mp4","video"));
  server.createContext("/wrapper",request->response(request,"text/xml","<?xml version='1.0'?><relinker><url type='content'><![CDATA["+base+"/resolved.m3u8]]></url></relinker>"));
  server.createContext("/redirect",request->{request.getResponseHeaders().set("Location","/live");request.sendResponseHeaders(302,-1);request.close();});
  server.createContext("/loop",request->{request.getResponseHeaders().set("Location","/loop");request.sendResponseHeaders(302,-1);request.close();});
  server.createContext("/html",request->response(request,"text/html","<html>No video stream</html>"));
  server.createContext("/audio",request->response(request,"audio/mpeg","audio"));server.start();
  try{check(TvStreamResolver.resolve(stream(base+"/live")).mime.equals("application/x-mpegURL"),"extensionless HLS sniff");check(TvStreamResolver.resolve(stream(base+"/mime")).mime.equals("application/x-mpegURL"),"HLS response MIME");check(TvStreamResolver.resolve(stream(base+"/video")).mime.equals("video/mp4"),"progressive response MIME");check(TvStreamResolver.resolve(stream(base+"/redirect")).url.equals(base+"/live"),"relative redirect resolution");check(TvStreamResolver.resolve(stream(base+"/wrapper")).url.equals(base+"/resolved.m3u8"),"publisher XML wrapper");check(TvStreamResolver.resolve(stream(base+"/direct.m3u8?token=1")).mime.equals("application/x-mpegURL"),"known HLS direct hint preserves query");for(String path:new String[]{"/loop","/html","/audio"}){boolean failed=false;try{TvStreamResolver.resolve(stream(base+path));}catch(Exception expected){failed=true;}check(failed,"reject "+path);}
   float[] fit=TvVideoGeometry.fit(1920,1080,4f/3f);check(Math.abs(fit[0]-.75f)<.001f&&fit[1]==1,"4:3 pillarbox in 16:9 screen");fit=TvVideoGeometry.fit(1080,1920,16f/9f);check(fit[0]==1&&Math.abs(fit[1]-.31640625f)<.001f,"landscape video in portrait container");fit=TvVideoGeometry.fit(1920,1080,2.35f);check(fit[0]==1&&fit[1]<1,"ultrawide letterbox");fit=TvVideoGeometry.fit(0,0,Float.NaN);check(fit[0]==1&&fit[1]==1,"invalid video dimensions");System.out.println("PASS: HLS MIME/sniffing, extensionless URLs, redirects, publisher wrappers, header forwarding, invalid/audio rejection and video letterboxing");
  }finally{server.stop(0);}
 }
}
