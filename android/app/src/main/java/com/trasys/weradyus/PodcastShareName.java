package com.trasys.weradyus;
import java.util.Locale;

/** A readable export display name; the original validated audio file is never copied/renamed. */
final class PodcastShareName {
 static String name(String show,String episode,String extension){
  String ext=extension==null?"":extension.toLowerCase(Locale.ROOT);boolean supported=false;for(DownloadedAudio.Format format:DownloadedAudio.Format.values())if(format.extension.equals(ext))supported=true;if(!supported)throw new IllegalArgumentException("Unsupported audio extension");
  String author=clean(show),title=clean(episode);String base=title.isEmpty()?author:author.isEmpty()||author.equalsIgnoreCase(title)?title:author+" - "+title;
  if(base.isEmpty())base="Podcast";int count=base.codePointCount(0,base.length());if(count>120)base=base.substring(0,base.offsetByCodePoints(0,120)).trim();return base+"."+ext;
 }
 private static String clean(String text){return text==null?"":text.replaceAll("[\\p{Cc}\\p{Cf}\\\\/:*?\"<>|]"," ").replaceAll("\\s+"," ").replaceAll("^[. ]+|[. ]+$","");}
}
