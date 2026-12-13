"""Run the actual AutoPodcasts class with in-memory Android/storage/catalogue adapters.
Tests browse/queue routing, not Android Auto rendering or real network/device I/O.
Usage: python3 tests/AutoPodcastsContractTest.py /absolute/path/to/javac /absolute/path/to/java
"""
from pathlib import Path
import subprocess,sys,tempfile
root=Path(__file__).resolve().parents[1]
fixtures={
'android/content/Context.java':'''package android.content; public class Context {public Pref getSharedPreferences(String n,int m){return new Pref();}public static class Pref{public String getString(String k,String d){return d;}}}''',
'androidx/media3/common/MediaMetadata.java':'''package androidx.media3.common; public class MediaMetadata {public static final int MEDIA_TYPE_PODCAST=1;public CharSequence title,artist;public boolean browsable,playable;public static class Builder{private final MediaMetadata m=new MediaMetadata();public Builder setTitle(CharSequence v){m.title=v;return this;}public Builder setArtist(CharSequence v){m.artist=v;return this;}public Builder setIsBrowsable(boolean v){m.browsable=v;return this;}public Builder setIsPlayable(boolean v){m.playable=v;return this;}public Builder setMediaType(int t){return this;}public MediaMetadata build(){return m;}}}''',
'androidx/media3/common/MediaItem.java':'''package androidx.media3.common; public class MediaItem{public String mediaId;public MediaMetadata mediaMetadata;public boolean local;public Builder buildUpon(){return new Builder().setMediaId(mediaId).setMediaMetadata(mediaMetadata).local(local);}public static class Builder{private final MediaItem m=new MediaItem();public Builder setMediaId(String s){m.mediaId=s;return this;}public Builder setMediaMetadata(MediaMetadata d){m.mediaMetadata=d;return this;}public Builder local(boolean v){m.local=v;return this;}public MediaItem build(){return m;}}}''',
'com/trasys/weradyus/PodcastStore.java':'''package com.trasys.weradyus;import java.util.*;import android.content.Context;class PodcastStore{static final Map<String,PodcastFeed> feeds=new LinkedHashMap<>();static final List<PodcastFeed> favorites=new ArrayList<>();static final List<PodcastFeed.Episode> history=new ArrayList<>();PodcastStore(Context c){}void save(PodcastFeed f){feeds.put(f.url,f);}PodcastFeed feed(String u){return feeds.get(u);}List<PodcastFeed> favorites(){return new ArrayList<>(favorites);}List<PodcastFeed.Episode> history(){return new ArrayList<>(history);}List<PodcastFeed.Episode> episodes(String u){PodcastFeed f=feeds.get(u);return f==null?new ArrayList<>():new ArrayList<>(f.episodes);}PodcastFeed.Episode episode(String id){for(PodcastFeed f:feeds.values())for(PodcastFeed.Episode e:f.episodes)if(e.id.equals(id))return e;return null;}void close(){}}''',
'com/trasys/weradyus/PodcastCatalog.java':'''package com.trasys.weradyus;import java.util.*;class PodcastCatalog{static int searches,fetches;static boolean fail;static List<PodcastFeed> results=new ArrayList<>();static PodcastFeed fetched;static List<PodcastFeed> search(String q,String c)throws Exception{searches++;if(fail)throw new Exception("offline");return results;}static PodcastFeed fetch(String u)throws Exception{fetches++;if(fail)throw new Exception("offline");return fetched;}}''',
'com/trasys/weradyus/PodcastPlayback.java':'''package com.trasys.weradyus;import androidx.media3.common.*;class PodcastPlayback{static MediaItem item(PodcastFeed.Episode e,PodcastFeed f){return new MediaItem.Builder().setMediaId(e.id).setMediaMetadata(new MediaMetadata.Builder().setTitle(e.title).setArtist(f.title).setIsPlayable(true).setIsBrowsable(false).build()).build();}}''',
'com/trasys/weradyus/PodcastDownloads.java':'''package com.trasys.weradyus;import java.util.*;import android.content.Context;import androidx.media3.common.*;class PodcastDownloads{static final PodcastDownloads instance=new PodcastDownloads();static final List<PodcastFeed.Episode> ready=new ArrayList<>();static PodcastDownloads get(Context c){return instance;}void reconcileAsync(Runnable r){}List<PodcastFeed.Episode> readyEpisodes(){return new ArrayList<>(ready);}MediaItem offlineItem(PodcastFeed.Episode e){return ready.contains(e)?PodcastPlayback.item(e,PodcastStore.feeds.get(e.feed)).buildUpon().local(true).build():null;}MediaItem preferredItem(PodcastFeed.Episode e,PodcastFeed f){MediaItem m=offlineItem(e);return m==null?PodcastPlayback.item(e,f):m;}}''',
'com/trasys/weradyus/AutoPodcastsContractTest.java':'''package com.trasys.weradyus;import java.util.*;import androidx.media3.common.*;
public class AutoPodcastsContractTest {
 static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
 static PodcastFeed show(String url,String title){PodcastFeed f=new PodcastFeed();f.url=url;f.title=title;return f;}
 static PodcastFeed.Episode episode(PodcastFeed f,String title){PodcastFeed.Episode e=new PodcastFeed.Episode();e.feed=f.url;e.title=title;e.url=f.url+"/audio.mp3";e.id=PodcastFeed.episodeId(f.url,title);f.episodes.add(e);return e;}
 public static void main(String[] args)throws Exception{
  AutoPodcasts auto=new AutoPodcasts(new android.content.Context());
  List<MediaItem> menu=auto.children("podcasts");check(menu.size()==4,"root menu survives empty downloads");for(String id:Arrays.asList("pc|search","pc|favorites","pc|history","pc|downloads"))check(auto.get(id)!=null,"resolvable menu "+id);
  check(auto.children("pc|downloads").isEmpty(),"downloads initially empty");check(auto.children("pc|search").size()==7,"discovery and continents");check(!auto.children("pct|EU").isEmpty(),"countries");check(auto.get("pct|EU")!=null&&auto.get("pg|IT")!=null,"resolvable discovery folders");
  PodcastFeed f=show("https://example.test/a?feed=1&mode=rss","Channel A");PodcastFeed.Episode a=episode(f,"Episode A"),b=episode(f,"Episode B");auto.store.save(f);PodcastStore.favorites.add(f);
  List<MediaItem> favorites=auto.children("pc|favorites");check(favorites.size()==1,"favorite channel visible without a download");check(!favorites.get(0).mediaMetadata.playable&&favorites.get(0).mediaMetadata.browsable,"favorite opens episodes");
  PodcastCatalog.fetched=f;check(auto.children(favorites.get(0).mediaId).size()==2,"favorite RSS episodes");check(PodcastCatalog.fetches==1,"fetch saved feed");check(auto.get(favorites.get(0).mediaId)!=null,"feed ID roundtrip with escaped URL");
  List<MediaItem> queue=auto.queue(a.id,false);check(queue.size()==2&&!queue.get(0).local,"streaming queue restored");
  PodcastDownloads.ready.add(a);List<MediaItem> offline=auto.children("pc|downloads");String offlineId=offline.get(0).mediaId;check(offlineId.equals("pcd|"+a.id)&&offline.get(0).local,"offline alias and local audio");check(auto.get(offlineId).local,"offline item resolves locally");check(auto.queue(a.id,true).size()==1,"offline queue excludes remote episodes");
  int before=PodcastCatalog.searches;check(auto.searchOffline("Episode A").size()==1&&auto.searchOffline("missing").isEmpty(),"offline query filters downloads");check(PodcastCatalog.searches==before,"offline search makes no catalogue request");
  PodcastDownloads.ready.clear();check(auto.get(offlineId)==null&&auto.queue(a.id,true).isEmpty(),"deleted offline item cannot stream");check(auto.get(a.id)!=null&&!auto.get(a.id).local,"explicit online item still streams");
  PodcastCatalog.results=Arrays.asList(f);check(auto.search("Channel A").size()==1&&PodcastCatalog.searches==before+1,"online catalogue search");check(auto.voiceQueue("Channel A",false).size()==2,"voice search resolves playable episodes");check(auto.voiceQueue("Channel A",true).isEmpty(),"offline voice search has no online fallback");
  PodcastCatalog.fail=true;check(auto.children(favorites.get(0).mediaId).size()==2,"stored channel episodes remain usable offline");PodcastStore.favorites.clear();check(auto.children("pc|favorites").isEmpty(),"favorite removal reflected");check(auto.children("podcasts").size()==4,"empty lists keep menu");
  System.out.println("PASS: Auto podcast discovery/search/favorites, streaming queues, strict offline aliases/deletion, voice resolution and empty menu (host adapters)");
 }
}'''
}
with tempfile.TemporaryDirectory() as temp:
    temp=Path(temp);sources=[]
    for name,text in fixtures.items():
        p=temp/name;p.parent.mkdir(parents=True,exist_ok=True);p.write_text(text);sources.append(str(p))
    sources += [str(root/'app/src/main/java/com/trasys/weradyus'/name) for name in ['AutoPodcasts.java','PodcastFeed.java','Geography.java','CompatCollections.java']]
    subprocess.run([sys.argv[1],'-d',str(temp/'classes'),*sources],check=True)
    subprocess.run([sys.argv[2],'-cp',str(temp/'classes'),'com.trasys.weradyus.AutoPodcastsContractTest'],check=True)
