package com.trasys.weradyus;
import android.content.Context;
import androidx.media3.common.*;
import java.net.*;
import java.util.*;

/** Online discovery and shared channel favorites, with a separate strict offline library. */
final class AutoPodcasts {
 final PodcastStore store;private final Context context;private final PodcastDownloads downloads;
 private final Map<String,Long> refreshed=new HashMap<>();
 AutoPodcasts(Context context){this.context=context;store=new PodcastStore(context);downloads=PodcastDownloads.get(context);}
 String tr(String it,String en,String es){String l=context.getSharedPreferences("webradio",0).getString("language","it");return l.equals("en")?en:l.equals("es")?es:it;}
 static boolean owns(String id){return id.equals("podcasts")||id.startsWith("pc|")||id.startsWith("pct|")||id.startsWith("pf|")||id.startsWith("pg|")||isEpisode(id);}
 static boolean isEpisode(String id){return id.startsWith("pod:")||id.startsWith("pcd|");}
 static String episodeId(String id){return id.startsWith("pcd|")?id.substring(4):id;}
 static String encoded(String value){try{return URLEncoder.encode(value,"UTF-8");}catch(Exception impossible){throw new IllegalArgumentException(impossible);}}
 static String decoded(String value){try{return URLDecoder.decode(value,"UTF-8");}catch(Exception invalid){return "";}}
 MediaItem folder(String id,String title){return new MediaItem.Builder().setMediaId(id).setMediaMetadata(new MediaMetadata.Builder().setTitle(title).setIsBrowsable(true).setIsPlayable(false).build()).build();}
 private List<MediaItem> menu(){return Arrays.asList(folder("pc|search",tr("Cerca podcast","Find podcasts","Buscar podcasts")),folder("pc|favorites",tr("Canali preferiti","Favorite channels","Canales favoritos")),folder("pc|history",tr("Ascoltati di recente","Recently played","Escuchados recientemente")),folder("pc|downloads",tr("Scaricati","Downloads","Descargados")));}
 private String market(){String code=context.getSharedPreferences("podcasts",0).getString("country","IT");return code.matches("[A-Za-z]{2}")?code.toUpperCase(Locale.ROOT):"IT";}
 private Locale locale(){return new Locale(context.getSharedPreferences("webradio",0).getString("language","it"));}
 private MediaItem channel(PodcastFeed feed){if(store.feed(feed.url)==null)store.save(feed);return folder("pf|"+encoded(feed.url),feed.title).buildUpon().setMediaMetadata(new MediaMetadata.Builder().setTitle(feed.title).setArtist(feed.author).setIsBrowsable(true).setIsPlayable(false).setMediaType(MediaMetadata.MEDIA_TYPE_PODCAST).build()).build();}
 private List<MediaItem> channels(List<PodcastFeed> feeds){List<MediaItem> rows=new ArrayList<>();for(PodcastFeed feed:feeds)rows.add(channel(feed));return rows;}
 List<MediaItem> children(String id)throws Exception{
  if(id.equals("podcasts"))return menu();
  if(id.equals("pc|downloads")){downloads.reconcileAsync(null);return offline();}
  if(id.equals("pc|favorites"))return channels(store.favorites());
  if(id.equals("pc|history")){List<MediaItem> rows=new ArrayList<>();for(PodcastFeed.Episode e:store.history())rows.add(downloads.preferredItem(e,store.feed(e.feed)));return rows;}
  if(id.equals("pc|search")){List<MediaItem> rows=new ArrayList<>();rows.add(folder("pg|"+market(),tr("Scopri podcast","Discover podcasts","Descubrir podcasts")));String[] codes={"EU","NA","SA","AS","AF","OC"};String[] names={tr("Europa","Europe","Europa"),tr("Nord America","North America","Norteamérica"),tr("Sud America","South America","Sudamérica"),"Asia",tr("Africa","Africa","África"),tr("Oceania","Oceania","Oceanía")};for(int i=0;i<codes.length;i++)rows.add(folder("pct|"+codes[i],names[i]));return rows;}
  if(id.startsWith("pct|")){List<String> codes=new ArrayList<>(Arrays.asList(Locale.getISOCountries()));java.text.Collator col=java.text.Collator.getInstance(locale());Collections.sort(codes,(a,b)->col.compare(new Locale("",a).getDisplayCountry(locale()),new Locale("",b).getDisplayCountry(locale())));List<MediaItem> rows=new ArrayList<>();for(String code:codes)if(Geography.continentOf(code).equals(id.substring(4)))rows.add(folder("pg|"+code,new Locale("",code).getDisplayCountry(locale())));return rows;}
  if(id.startsWith("pg|")&&id.substring(3).matches("[A-Z]{2}"))return channels(PodcastCatalog.search("podcast",id.substring(3)));
  if(id.startsWith("pf|")){String url=decoded(id.substring(3));if(store.feed(url)==null)throw new IllegalArgumentException("Unknown channel");List<PodcastFeed.Episode> episodes=store.episodes(url);Long checked; synchronized(refreshed){checked=refreshed.get(url);}if(episodes.isEmpty()||checked==null||System.currentTimeMillis()-checked>900000){try{PodcastFeed feed=PodcastCatalog.fetch(url);store.save(feed);episodes=store.episodes(url);synchronized(refreshed){refreshed.put(url,System.currentTimeMillis());}}catch(Exception unavailable){if(episodes.isEmpty())throw unavailable;}}List<MediaItem> rows=new ArrayList<>();for(PodcastFeed.Episode e:episodes)rows.add(downloads.preferredItem(e,store.feed(url)));return rows;}
  return new ArrayList<>();
 }
 private List<MediaItem> offline(){List<MediaItem> rows=new ArrayList<>();for(PodcastFeed.Episode e:downloads.readyEpisodes()){MediaItem item=downloads.offlineItem(e);if(item!=null)rows.add(item.buildUpon().setMediaId("pcd|"+e.id).build());}return rows;}
 List<MediaItem> search(String query)throws Exception{return channels(PodcastCatalog.search(query.trim().isEmpty()?"podcast":query.trim(),market()));}
 List<MediaItem> searchOffline(String query){String filter=query.toLowerCase(Locale.ROOT).trim();List<MediaItem> rows=offline();CompatCollections.removeIf(rows,item->!(String.valueOf(item.mediaMetadata.title)+" "+String.valueOf(item.mediaMetadata.artist)).toLowerCase(Locale.ROOT).contains(filter));return rows;}
 List<MediaItem> searchResult(String query)throws Exception{return search(query);}
 MediaItem get(String id){if(id.equals("podcasts"))return folder(id,"Podcast");for(MediaItem item:menu())if(item.mediaId.equals(id))return item;if(id.startsWith("pct|")){try{for(MediaItem item:children("pc|search"))if(item.mediaId.equals(id))return item;}catch(Exception ignored){}return null;}if(id.startsWith("pg|")&&id.substring(3).matches("[A-Z]{2}"))return folder(id,new Locale("",id.substring(3)).getDisplayCountry(locale()));if(id.startsWith("pf|")){PodcastFeed feed=store.feed(decoded(id.substring(3)));return feed==null?null:channel(feed);}PodcastFeed.Episode e=store.episode(episodeId(id));if(e==null)return null;MediaItem item=id.startsWith("pcd|")?downloads.offlineItem(e):downloads.preferredItem(e,store.feed(e.feed));return item==null?null:item.buildUpon().setMediaId(id).build();}
 List<MediaItem> queue(String id,boolean offlineOnly){PodcastFeed.Episode selected=store.episode(episodeId(id));if(selected==null)return new ArrayList<>();List<MediaItem> rows=new ArrayList<>();if(offlineOnly){for(PodcastFeed.Episode e:downloads.readyEpisodes()){MediaItem item=downloads.offlineItem(e);if(item!=null)rows.add(item);}}else{for(PodcastFeed.Episode e:store.episodes(selected.feed))rows.add(downloads.preferredItem(e,store.feed(e.feed)));if(rows.isEmpty())rows.add(downloads.preferredItem(selected,store.feed(selected.feed)));}return rows;}
 List<MediaItem> voiceQueue(String query,boolean offlineOnly)throws Exception{if(offlineOnly){List<MediaItem> found=searchOffline(query);return found.isEmpty()?new ArrayList<>():queue(found.get(0).mediaId,true);}List<MediaItem> shows=search(query);for(int i=0;i<Math.min(shows.size(),3);i++){List<MediaItem> episodes=children(shows.get(i).mediaId);if(!episodes.isEmpty())return queue(episodes.get(0).mediaId,false);}return new ArrayList<>();}
 void close(){store.close();}
}
