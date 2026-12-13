package com.trasys.weradyus;
import java.io.*;
import java.nio.charset.StandardCharsets;

/** Detect the actual container; never rename a playlist or an HTML error page to MP3. */
final class DownloadedAudio {
 enum Format {MP3("mp3","audio/mpeg"),M4A("m4a","audio/mp4"),AAC("aac","audio/aac"),OGG("ogg","audio/ogg"),FLAC("flac","audio/flac"),WAV("wav","audio/wav");final String extension,mime;Format(String e,String m){extension=e;mime=m;}}
 static Format inspect(File file)throws IOException{try(InputStream in=new FileInputStream(file)){byte[] b=new byte[64];int n=in.read(b);return inspect(b,n);}}
 static Format inspect(byte[] b,int n)throws IOException{
  if(n<4)throw new IOException("Incomplete audio");String head=new String(b,0,Math.min(n,16),StandardCharsets.ISO_8859_1);
  if(head.startsWith("ID3"))return Format.MP3;
  if((b[0]&255)==255&&(b[1]&246)==240)return Format.AAC;
  if((b[0]&255)==255&&(b[1]&224)==224&&(b[1]&6)!=0&&((b[2]&240)!=0)&&((b[2]&240)!=240))return Format.MP3;
  if(head.startsWith("OggS"))return Format.OGG;if(head.startsWith("fLaC"))return Format.FLAC;
  if(n>=12&&head.startsWith("RIFF")&&head.substring(8,12).equals("WAVE"))return Format.WAV;
  if(n>=12&&head.substring(4,8).equals("ftyp"))return Format.M4A;
  throw new IOException("Not a downloadable audio file");
 }
 static File ready(File root,String path,long bytes){try{if(root==null||path==null||bytes<=0)return null;File file=new File(path).getCanonicalFile();return file.getParentFile().equals(root.getCanonicalFile())&&file.isFile()&&file.length()==bytes?file:null;}catch(Exception failure){return null;}}
 static String key(String id){if(id==null||!id.matches("pod:[a-f0-9]{64}"))throw new IllegalArgumentException("Invalid episode ID");return id.substring(4);}
}
