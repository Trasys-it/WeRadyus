import com.trasys.weradyus.PodcastFeed;import java.io.*;import java.nio.charset.StandardCharsets;
public class PodcastFeedTest {
 static PodcastFeed parse(String xml)throws Exception{return PodcastFeed.parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)),"https://publisher.example/feed.xml");}
 static void check(boolean value,String why){if(!value)throw new AssertionError(why);}
 public static void main(String[] args)throws Exception{
  String rss="<rss xmlns:itunes='http://www.itunes.com/dtds/podcast-1.0.dtd'><channel><title>Show</title><language>it</language><itunes:author>Author</itunes:author><image><url>/show.jpg</url><title>Wrong image title</title></image><item><title>Episode</title><guid>stable</guid><itunes:duration>1:02:03</itunes:duration><enclosure type='audio/mpeg' url='/ep.mp3'/></item><item><title>Duplicate</title><guid>stable</guid><enclosure type='audio/mpeg' url='/new-cdn.mp3'/></item><item><title>Video</title><enclosure type='video/mp4' url='/video.mp4'/></item></channel></rss>";
  PodcastFeed f=parse(rss);check(f.title.equals("Show"),"nested image must not overwrite show title");check(f.episodes.size()==1,"deduplicate GUID and exclude video");check(f.episodes.get(0).duration==3723,"duration conversion");check(f.episodes.get(0).url.equals("https://publisher.example/ep.mp3"),"relative enclosure");check(f.episodes.get(0).image.equals("https://publisher.example/show.jpg"),"artwork inheritance");
  check(parse(rss.replace("audio/mpeg","Audio/MPEG; charset=binary")).episodes.size()==1,"mixed case MIME with parameters");
  check(parse(rss.replace("audio/mpeg","")).episodes.size()==1,"blank audio MIME");
  check(parse(rss.replace("audio/mpeg","application/mp3")).episodes.size()==1,"audio extension fallback");
  String id=f.episodes.get(0).id;check(parse(rss.replace("/ep.mp3","/changed.mp3")).episodes.get(0).id.equals(id),"progress identity survives CDN URL change");
  PodcastFeed atom=parse("<feed xmlns='http://www.w3.org/2005/Atom'><title>Atom Show</title><entry><id>atom-1</id><title>Atom episode</title><link rel='enclosure' type='audio/ogg' href='https://cdn.example/one.ogg'/></entry></feed>");check(atom.episodes.size()==1,"Atom enclosure");
  check(PodcastFeed.http("https://publisher.example/","file:///etc/passwd").isEmpty(),"reject local file playback");check(PodcastFeed.seconds("bad")==0,"invalid duration");
  boolean blocked=false;try{parse("<!DOCTYPE rss [<!ENTITY x SYSTEM 'file:///etc/passwd'>]><rss><channel><title>&x;</title></channel></rss>");}catch(Exception e){blocked=true;}check(blocked,"reject external XML entities");
  blocked=false;try{PodcastFeed.parse(new ByteArrayInputStream("<!DOCTYPE rss [<!ENTITY x SYSTEM 'file:///etc/passwd'>]><rss/>".getBytes(StandardCharsets.UTF_16)),"https://example/feed.xml");}catch(Exception e){blocked=true;}check(blocked,"reject UTF-16 DTD");
  check(PodcastFeed.seconds("9223372036854775807:59")==0,"duration overflow");check(PodcastFeed.seconds("168:00:00")==604800,"maximum duration");check(PodcastFeed.seconds("168:00:01")==0,"overlong duration");check(PodcastFeed.seconds("-1:00")==0,"negative duration");
  System.out.println("PASS: RSS, Atom, artwork, GUID stability, deduplication, duration, HTTP URL validation and XXE rejection");
 }
}
