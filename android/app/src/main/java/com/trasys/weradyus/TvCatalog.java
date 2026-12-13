package com.trasys.weradyus;

import android.content.Context;
import java.io.*;
import java.nio.charset.StandardCharsets;
import org.json.*;

/** Daily metadata cache; video is always read from the selected stream. */
final class TvCatalog {
 private static TvDirectory memory;
 private static long loadedAt;
 private static final long TTL=24L*60*60*1000;
 static synchronized TvDirectory load(Context context,boolean refresh)throws Exception {
  if(!refresh&&memory!=null&&System.currentTimeMillis()-loadedAt<TTL)return memory;
  File directory=new File(context.getFilesDir(),"tv-catalog");if(!directory.isDirectory()&&!directory.mkdirs())throw new IOException("Cannot create metadata cache");
  String[] names={"blocklist","streams","channels","logos"};
  for(String name:names){File file=new File(directory,name+".json");if(!refresh&&file.isFile()&&System.currentTimeMillis()-file.lastModified()<TTL)continue;
   try{byte[] bytes=PodcastCatalog.bytes("https://iptv-org.github.io/api/"+name+".json",16*1024*1024);JSONArray parsed=new JSONArray(new String(bytes,StandardCharsets.UTF_8));if(parsed.length()==0&&!name.equals("blocklist"))throw new IOException("Empty catalogue");File temporary=new File(directory,name+".tmp");try(FileOutputStream out=new FileOutputStream(temporary)){out.write(bytes);}if(!temporary.renameTo(file))throw new IOException("Cannot commit metadata");}
   catch(Exception error){DiagLog.d(context,"TV_CATALOG",name+" error="+error);if(!file.isFile()&&!name.equals("logos"))throw error;}
  }
  TvDirectory.Builder builder=new TvDirectory.Builder();builder.block(read(new File(directory,"blocklist.json")));builder.streams(read(new File(directory,"streams.json")));builder.channels(read(new File(directory,"channels.json")));File logos=new File(directory,"logos.json");if(logos.isFile())try{builder.logos(read(logos));}catch(Exception optional){DiagLog.d(context,"TV_CATALOG","logos skipped="+optional);}
  TvDirectory result=builder.build();if(result.size()==0)throw new IOException("No channels with streams");memory=result;loadedAt=System.currentTimeMillis();return result;
 }
 private static JSONArray read(File file)throws Exception {try(FileInputStream in=new FileInputStream(file);ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] bytes=new byte[8192];int n;while((n=in.read(bytes))!=-1){if(out.size()+n>16*1024*1024)throw new IOException("Metadata too large");out.write(bytes,0,n);}try{return new JSONArray(new String(out.toByteArray(),StandardCharsets.UTF_8));}catch(JSONException corrupt){file.delete();throw corrupt;}}}
}
