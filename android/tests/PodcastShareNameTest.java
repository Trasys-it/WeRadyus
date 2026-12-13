package com.trasys.weradyus;
public final class PodcastShareNameTest {
 static void check(boolean pass,String why){if(!pass)throw new AssertionError(why);}
 public static void main(String[] args){
  check(PodcastShareName.name("David Guetta","Playlist #847","mp3").equals("David Guetta - Playlist #847.mp3"),"friendly show and episode filename");
  check(PodcastShareName.name(null,null,"m4a").equals("Podcast.m4a"),"empty title fallback retains real format");
  check(PodcastShareName.name("Música española","Una canción","MP3").equals("Música española - Una canción.mp3"),"unicode and normalized extension");
  String unsafe=PodcastShareName.name("../../channel\\folder", "Episode\n1:*?\"<>|", "wav");check(!unsafe.contains("/")&&!unsafe.contains("\\")&&!unsafe.contains("\n")&&!unsafe.contains(":"),"no separators or control characters");
  check(PodcastShareName.name("Same","same","flac").equals("same.flac"),"avoid duplicate titles");
  String longTitle=PodcastShareName.name("","🎵".repeat(200),"mp3");check(longTitle.codePointCount(0,longTitle.length())==124,"bound display name without splitting unicode code points");
  boolean rejected=false;try{PodcastShareName.name("Show","Episode","html");}catch(IllegalArgumentException expected){rejected=true;}check(rejected,"only supported audio extensions can be exported");
  System.out.println("PASS: readable sharing filenames, original format, Unicode, bounded length, separator/control sanitization and invalid extension rejection");
 }
}
