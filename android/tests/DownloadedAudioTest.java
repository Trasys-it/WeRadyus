package com.trasys.weradyus;
import java.io.*;import java.nio.charset.StandardCharsets;import java.nio.file.*;
public final class DownloadedAudioTest {
 static void check(boolean pass,String why){if(!pass)throw new AssertionError(why);}
 static DownloadedAudio.Format detect(String value)throws Exception{byte[] b=value.getBytes(StandardCharsets.ISO_8859_1);return DownloadedAudio.inspect(b,b.length);}
 public static void main(String[] args)throws Exception{
  check(detect("ID3\u0004rest")==DownloadedAudio.Format.MP3,"ID3 MP3");
  check(DownloadedAudio.inspect(new byte[]{(byte)255,(byte)251,(byte)144,0},4)==DownloadedAudio.Format.MP3,"raw MPEG frame");
  check(DownloadedAudio.inspect(new byte[]{(byte)255,(byte)241,80,0},4)==DownloadedAudio.Format.AAC,"AAC ADTS is not mislabeled MP3");
  check(detect("0000ftypM4A ")==DownloadedAudio.Format.M4A,"MP4 audio container remains M4A");
  check(detect("OggSpayload")==DownloadedAudio.Format.OGG,"Ogg");check(detect("fLaCpayload")==DownloadedAudio.Format.FLAC,"FLAC");check(detect("RIFF0000WAVEpayload")==DownloadedAudio.Format.WAV,"WAVE");
  for(String invalid:new String[]{"","ID","<html>error</html>","#EXTM3U\nhttps://example.test/live", "{error:'denied'}"}){boolean rejected=false;try{detect(invalid);}catch(IOException expected){rejected=true;}check(rejected,"reject playlist/error/truncated file");}
  boolean rejected=false;try{DownloadedAudio.key("pod:../../other");}catch(IllegalArgumentException expected){rejected=true;}check(rejected,"safe stable filenames");
  String id="pod:"+"a".repeat(64);check(DownloadedAudio.key(id).length()==64,"valid episode key");
  Path root=Files.createTempDirectory("podcasts-test");Path outside=Files.createTempFile("outside-podcasts",".mp3");Files.write(outside,new byte[]{1,2,3,4,5,6});try{
   Path file=root.resolve("episode.mp3");Files.write(file,new byte[]{'I','D','3',4,5,6});
   check(DownloadedAudio.ready(root.toFile(),file.toString(),6)!=null,"complete file is eligible offline");
   check(DownloadedAudio.ready(root.toFile(),file.toString(),7)==null,"incomplete content excluded");
   check(DownloadedAudio.ready(root.toFile(),outside.toString(),Files.size(outside))==null,"outside app directory excluded");
   check(DownloadedAudio.ready(root.toFile(),file.toString(),0)==null,"zero-size records excluded");
   Files.delete(file);check(DownloadedAudio.ready(root.toFile(),file.toString(),6)==null,"deleted files cannot be played or listed offline");
  }finally{Files.deleteIfExists(outside);Files.deleteIfExists(root);}
  System.out.println("PASS: real container detection, MP3/AAC distinction, HTML/HLS/incomplete rejection, safe filenames and complete/local/existing offline file checks");
 }
}
