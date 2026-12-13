package com.trasys.weradyus;

import java.net.URI;
import java.text.Normalizer;
import java.util.*;
import org.json.*;

/** Metadata index. Only HTTP(S) streams linked to active, unblocked channels are exposed. */
final class TvDirectory {
 static final class Stream {
  final String url,quality,referrer,userAgent,feed;final List<String> labels;
  Stream(JSONObject o){url=http(str(o,"url"));quality=str(o,"quality");referrer=http(str(o,"referrer"));userAgent=header(str(o,"user_agent"));feed=str(o,"feed");labels=strings(o.optJSONArray("labels"));}
 }
 static final class Channel {
  final String id,name,country,website,aliases;final List<String> categories;final List<Stream> streams;String logo="";
  Channel(JSONObject o,List<Stream> sources){id=str(o,"id");name=str(o,"name");country=str(o,"country").toUpperCase(Locale.ROOT);website=http(str(o,"website"));aliases=CompatCollections.join(" ",strings(o.optJSONArray("alt_names")));categories=strings(o.optJSONArray("categories"));streams=Collections.unmodifiableList(sources);}
 }
 private final Map<String,Channel> channels;
 TvDirectory(Map<String,Channel> channels){this.channels=Collections.unmodifiableMap(channels);}
 Channel get(String id){return channels.get(id);}
 int size(){return channels.size();}
 List<Channel> find(String country,String category,String query,Locale locale){String q=norm(query);List<Channel> rows=new ArrayList<>();for(Channel c:channels.values()){if(!country.isEmpty()&&!country.equals(c.country))continue;if(!category.isEmpty()&&!c.categories.contains(category))continue;String words=c.name+" "+c.aliases+" "+c.country+" "+new Locale("",c.country).getDisplayCountry(locale)+" "+CompatCollections.join(" ",c.categories);if(q.isEmpty()||norm(words).contains(q))rows.add(c);}java.text.Collator sort=java.text.Collator.getInstance(locale);Collections.sort(rows,(a,b)->sort.compare(a.name,b.name));return rows;}
 Map<String,Integer> countries(String continent){Map<String,Integer> count=new HashMap<>();for(Channel c:channels.values())if(continent.isEmpty()||Geography.continentOf(c.country).equals(continent))count.put(c.country,(count.containsKey(c.country)?count.get(c.country):0)+1);return count;}
 Set<String> categories(){Set<String> result=new TreeSet<>();for(Channel c:channels.values())result.addAll(c.categories);return result;}
 static String str(JSONObject o,String key){return o.isNull(key)?"":o.optString(key,"");}
 static List<String> strings(JSONArray values){List<String> result=new ArrayList<>();if(values!=null)for(int i=0;i<values.length();i++)if(!values.isNull(i))result.add(values.optString(i));return result;}
 static String header(String value){return value.indexOf('\r')<0&&value.indexOf('\n')<0?value:"";}
 static String http(String value){try{URI u=new URI(value.trim());String scheme=u.getScheme();return ("http".equalsIgnoreCase(scheme)||"https".equalsIgnoreCase(scheme))&&u.getHost()!=null&&u.getUserInfo()==null?u.toASCIIString():"";}catch(Exception invalid){return "";}}
 static String norm(String value){return Normalizer.normalize(value==null?"":value,Normalizer.Form.NFD).replaceAll("\\p{M}","").toLowerCase(Locale.ROOT).trim();}
 static final class Builder {
  private final Set<String> blocked=new HashSet<>();private final Map<String,List<Stream>> sources=new HashMap<>();private final Map<String,Channel> channels=new LinkedHashMap<>();
  void block(JSONArray list){for(int i=0;i<list.length();i++){JSONObject row=list.optJSONObject(i);if(row!=null)blocked.add(str(row,"channel"));}}
  void streams(JSONArray list){Map<String,Set<String>> seen=new HashMap<>();for(int i=0;i<list.length();i++){JSONObject row=list.optJSONObject(i);if(row==null)continue;String id=str(row,"channel");Stream stream=new Stream(row);if(id.isEmpty()||blocked.contains(id)||stream.url.isEmpty())continue;String path=stream.url.toLowerCase(Locale.ROOT).split("[?#]",2)[0];if(path.endsWith(".mpd"))continue;Set<String> urls=seen.get(id);if(urls==null){urls=new HashSet<>();seen.put(id,urls);}if(urls.add(stream.url+"|"+stream.referrer+"|"+stream.userAgent)){List<Stream> listForChannel=sources.get(id);if(listForChannel==null){listForChannel=new ArrayList<>();sources.put(id,listForChannel);}listForChannel.add(stream);}}}
  void channels(JSONArray list){Set<String> countries=new HashSet<>(Arrays.asList(Locale.getISOCountries()));for(int i=0;i<list.length();i++){JSONObject row=list.optJSONObject(i);if(row==null)continue;String id=str(row,"id");List<Stream> streams=sources.get(id);if(streams==null||streams.isEmpty()||blocked.contains(id)||row.optBoolean("is_nsfw",false)||!str(row,"closed").isEmpty())continue;String country=str(row,"country").toUpperCase(Locale.ROOT);if(!countries.contains(country)||str(row,"name").trim().isEmpty())continue;Collections.sort(streams,(a,b)->Integer.compare(score(b),score(a)));channels.put(id,new Channel(row,new ArrayList<>(streams)));}sources.clear();}
  private int score(Stream s){int score=s.url.startsWith("https:")?20:0;if(s.labels.contains("Geo-blocked"))score-=100;if(s.labels.contains("Not 24/7"))score-=10;if(s.quality.equals("1080p"))score+=5;else if(s.quality.equals("720p"))score+=4;return score;}
  void logos(JSONArray list){for(int i=0;i<list.length();i++){JSONObject row=list.optJSONObject(i);if(row==null)continue;Channel channel=channels.get(str(row,"channel"));if(channel==null||!channel.logo.isEmpty()||!row.optBoolean("in_use",false))continue;String format=str(row,"format").toUpperCase(Locale.ROOT);if(!Arrays.asList("PNG","JPEG","JPG","WEBP").contains(format))continue;channel.logo=http(str(row,"url"));}}
  TvDirectory build(){return new TvDirectory(new LinkedHashMap<>(channels));}
 }
}
