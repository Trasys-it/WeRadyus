package com.trasys.weradyus;
import java.io.*;import java.net.*;import java.nio.charset.StandardCharsets;import java.util.*;import org.json.*;
/** Catalogue is used only for discovery. Playback URLs always come from the publisher feed. */
public final class PodcastCatalog {
 private static final Map<String,List<PodcastFeed>> cache=new LinkedHashMap<>();private static long lastSearch;
 public static byte[] bytes(String url,int max)throws Exception{
  for(int redirect=0;redirect<8;redirect++){
   if(PodcastFeed.http(url,url).isEmpty())throw new IOException("Invalid HTTP URL");
   HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();c.setConnectTimeout(10000);c.setReadTimeout(15000);c.setInstanceFollowRedirects(false);c.setRequestProperty("User-Agent","WeRadyus/0.191");c.setRequestProperty("Accept-Encoding","gzip");
   try{int status=c.getResponseCode();if(status==301||status==302||status==303||status==307||status==308){String location=c.getHeaderField("Location");if(location==null)throw new IOException("Missing redirect location");url=PodcastFeed.http(url,location);continue;}if(status<200||status>=300)throw new IOException("HTTP "+status);
    InputStream response=c.getInputStream();if("gzip".equalsIgnoreCase(c.getContentEncoding()))response=new java.util.zip.GZIPInputStream(response);
    try(InputStream in=response;ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(out.size()+n>max)throw new IOException("Response too large");out.write(b,0,n);}return out.toByteArray();}
   }finally{c.disconnect();}
  }throw new IOException("Too many redirects");
 }

 public static synchronized List<PodcastFeed> search(String query,String country)throws Exception{String cacheKey=country+"|"+query;List<PodcastFeed> hit=cache.get(cacheKey);if(hit!=null)return new ArrayList<>(hit);long delay=3100-(System.currentTimeMillis()-lastSearch);if(delay>0)Thread.sleep(delay);lastSearch=System.currentTimeMillis();String u="https://itunes.apple.com/search?media=podcast&entity=podcast&limit=50&country="+URLEncoder.encode(country,"UTF-8")+"&term="+URLEncoder.encode(query,"UTF-8");JSONObject response=new JSONObject(new String(bytes(u,2*1024*1024),StandardCharsets.UTF_8));JSONArray rows=response.optJSONArray("results");List<PodcastFeed>a=new ArrayList<>();Set<String>seen=new HashSet<>();if(rows!=null)for(int i=0;i<rows.length();i++){JSONObject x=rows.getJSONObject(i);String url=PodcastFeed.http(x.optString("feedUrl"),x.optString("feedUrl"));if(url.isEmpty()||!seen.add(url))continue;PodcastFeed f=new PodcastFeed();f.url=url;f.title=x.optString("collectionName",x.optString("trackName"));f.author=x.optString("artistName");JSONArray genres=x.optJSONArray("genres");StringBuilder category=new StringBuilder();if(genres!=null)for(int j=0;j<genres.length();j++){String g=genres.optString(j);if(!g.equals("Podcasts")){if(category.length()>0)category.append(" · ");category.append(g);}}f.category=category.length()==0?x.optString("primaryGenreName"):category.toString();f.home=x.optString("collectionViewUrl");a.add(f);}if(cache.size()>=16)cache.remove(cache.keySet().iterator().next());cache.put(cacheKey,new ArrayList<>(a));return a;}
 public static PodcastFeed fetch(String url)throws Exception{return PodcastFeed.parse(new ByteArrayInputStream(bytes(url,32*1024*1024)),url);}
}
