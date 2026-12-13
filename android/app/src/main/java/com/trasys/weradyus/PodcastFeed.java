package com.trasys.weradyus;

import java.io.*;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import javax.xml.parsers.SAXParserFactory;
import org.xml.sax.*;
import org.xml.sax.helpers.DefaultHandler;

/** RSS/Atom metadata only. Audio is streamed directly from the enclosure URL. */
public final class PodcastFeed {
 public static final class Episode {
  public String id="",feed="",title="",url="",image="",summary="",published="",guid="";
  public long duration;
 }
 public String url="",title="",author="",image="",home="",language="",category="";
 public final List<Episode> episodes=new ArrayList<>();
 public static String http(String base,String value){try{URI u=new URI(base).resolve(value.trim());String scheme=u.getScheme();return ("https".equalsIgnoreCase(scheme)||"http".equalsIgnoreCase(scheme))&&u.getHost()!=null?u.toString():"";}catch(Exception e){return "";}}
 public static String episodeId(String feed,String guid){try{byte[] h=MessageDigest.getInstance("SHA-256").digest((feed+"|"+guid).getBytes(StandardCharsets.UTF_8));StringBuilder s=new StringBuilder("pod:");for(byte b:h)s.append(String.format(Locale.ROOT,"%02x",b));return s.toString();}catch(Exception e){throw new IllegalStateException(e);}}
 public static boolean audioType(String type,String url){String t=type==null?"":type.trim().toLowerCase(Locale.ROOT).split(";",2)[0];String u=url==null?"":url.toLowerCase(Locale.ROOT).split("[?#]",2)[0];return t.isEmpty()||t.startsWith("audio/")||t.contains("mpegurl")||t.equals("application/octet-stream")||(!t.startsWith("video/")&&(u.endsWith(".mp3")||u.endsWith(".m4a")||u.endsWith(".aac")||u.endsWith(".ogg")||u.endsWith(".opus")||u.endsWith(".wav")));}
 public static long seconds(String text){try{String[] p=text.trim().split(":");long n=0;for(String x:p){long value=Long.parseLong(x);if(value<0||value>604800||n>(604800-value)/60)return 0;n=n*60+value;}return n<0||n>604800?0:n;}catch(Exception e){return 0;}}
 public static PodcastFeed parse(InputStream input,String feedUrl)throws Exception{
  ByteArrayOutputStream copy=new ByteArrayOutputStream();byte[] chunk=new byte[8192];int count;while((count=input.read(chunk))!=-1){if(copy.size()+count>32*1024*1024)throw new IOException("Feed too large");copy.write(chunk,0,count);}byte[] xml=copy.toByteArray();
  // Android Expat does not recognize every Xerces feature. Reject DTDs before parsing, including UTF-16/32 encoded markup.
  String markup=new String(xml,StandardCharsets.ISO_8859_1).replace("\u0000","").toUpperCase(Locale.ROOT);if(markup.contains("<!DOCTYPE"))throw new SAXException("DTD is not allowed");
  PodcastFeed f=new PodcastFeed();f.url=feedUrl;
  SAXParserFactory factory=SAXParserFactory.newInstance();factory.setNamespaceAware(true);
  try{factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);}catch(Exception unsupported){}
  try{factory.setFeature("http://xml.org/sax/features/external-general-entities",false);}catch(Exception unsupported){}
  try{factory.setFeature("http://xml.org/sax/features/external-parameter-entities",false);}catch(Exception unsupported){}
  XMLReader reader=factory.newSAXParser().getXMLReader();
  reader.setEntityResolver((publicId,systemId)->new InputSource(new StringReader("")));
  reader.setContentHandler(new DefaultHandler(){
   Episode e; int depth,entryDepth,imageDepth=-1;Deque<StringBuilder> texts=new ArrayDeque<>();
   String tag(String local,String q){return (local.isEmpty()?q.substring(q.indexOf(':')+1):local).toLowerCase(Locale.ROOT);}
   public void startElement(String ns,String local,String q,Attributes a){depth++;texts.push(new StringBuilder());String n=tag(local,q);
    if(n.equals("item")||n.equals("entry")){e=new Episode();e.feed=feedUrl;entryDepth=depth;}
    if(n.equals("image")){String u=a.getValue("href");if(u!=null){if(e==null)f.image=http(feedUrl,u);else e.image=http(feedUrl,u);}else imageDepth=depth;}
    if(n.equals("enclosure")&&e!=null){String u=a.getValue("url"),type=a.getValue("type");if(u!=null&&audioType(type,u))e.url=http(feedUrl,u);}
    if(n.equals("link")){String href=a.getValue("href"),rel=a.getValue("rel"),type=a.getValue("type");if(href!=null){if(e!=null&&"enclosure".equals(rel)&&audioType(type,href))e.url=http(feedUrl,href);else if(e==null&&(rel==null||"alternate".equals(rel)))f.home=http(feedUrl,href);}}
    if(n.equals("category")&&e==null&&f.category.isEmpty()){String c=a.getValue("text");if(c!=null)f.category=c;}
   }
   public void characters(char[] ch,int start,int length){if(!texts.isEmpty()&&texts.peek().length()<256000)texts.peek().append(ch,start,length);}
   public void endElement(String ns,String local,String q){String n=tag(local,q),v=texts.pop().toString().trim();if(!texts.isEmpty()&&texts.peek().length()<256000)texts.peek().append(v);
    if(e!=null){if(n.equals("title"))e.title=v;else if(n.equals("guid")||n.equals("id"))e.guid=v;else if(n.equals("description")||n.equals("summary")||n.equals("encoded"))e.summary=v;else if(n.equals("duration"))e.duration=seconds(v);else if(n.equals("pubdate")||n.equals("published"))e.published=v;
     if(depth==entryDepth&&(n.equals("item")||n.equals("entry"))){if(!e.url.isEmpty()){e.id=episodeId(feedUrl,e.guid.isEmpty()?e.url:e.guid);if(e.title.isEmpty())e.title=e.published.isEmpty()?"Podcast":e.published;f.episodes.add(e);}e=null;}
    }else if(imageDepth<0){if(n.equals("title"))f.title=v;else if(n.equals("author")||n.equals("managingeditor"))f.author=v;else if(n.equals("language"))f.language=v;else if(n.equals("link")&&!v.isEmpty())f.home=http(feedUrl,v);else if(n.equals("category")&&f.category.isEmpty())f.category=v;}
    if(n.equals("url")&&imageDepth>=0&&e==null)f.image=http(feedUrl,v);
    if(depth==imageDepth)imageDepth=-1;depth--;
   }
  });reader.parse(new InputSource(new ByteArrayInputStream(xml)));
  Set<String> ids=new HashSet<>();CompatCollections.removeIf(f.episodes,x->!ids.add(x.id));for(Episode e:f.episodes)if(e.image.isEmpty())e.image=f.image;
  if(f.title.isEmpty())f.title=new URI(feedUrl).getHost();return f;
 }
}
