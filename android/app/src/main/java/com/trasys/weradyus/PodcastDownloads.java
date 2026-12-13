package com.trasys.weradyus;

import android.app.DownloadManager;
import android.content.*;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.*;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.*;
import androidx.media3.common.*;
import androidx.media3.session.MediaConstants;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

/** Persistent OS-managed downloads. Only validated, complete local files become playable. */
public final class PodcastDownloads {
 static final String PREFS="podcast_downloads",OFFLINE="offline_podcast",DELETE="com.trasys.weradyus.DELETE_PODCAST_DOWNLOAD";
 static final int QUEUED=0,READY=1,FAILED=2;
 private static PodcastDownloads instance;
 static synchronized PodcastDownloads get(Context context){if(instance==null)instance=new PodcastDownloads(context.getApplicationContext());return instance;}
 static final class Entry {String id,path,mime;long job,bytes;int status,bitrate;}
 private final Context context;private final PodcastStore store;private final DownloadManager manager;
 private final ExecutorService worker=Executors.newSingleThreadExecutor();private final ExecutorService artworkWorker=Executors.newSingleThreadExecutor();private final java.util.concurrent.atomic.AtomicBoolean refreshing=new java.util.concurrent.atomic.AtomicBoolean();
 private PodcastDownloads(Context context){this.context=context;store=new PodcastStore(context);manager=(DownloadManager)context.getSystemService(Context.DOWNLOAD_SERVICE);}
 private File root(){return context.getExternalFilesDir(Environment.DIRECTORY_PODCASTS);}
 private File safe(String path){try{File root=root();if(root==null||path==null)return null;File file=new File(path).getCanonicalFile();return file.getParentFile().equals(root.getCanonicalFile())?file:null;}catch(Exception failure){return null;}}
 Entry entry(String id){try(Cursor c=store.getReadableDatabase().rawQuery("SELECT id,job,path,status,bytes,mime,bitrate FROM downloads WHERE id=?",new String[]{id})){if(!c.moveToFirst())return null;Entry e=new Entry();e.id=c.getString(0);e.job=c.getLong(1);e.path=c.getString(2);e.status=c.getInt(3);e.bytes=c.getLong(4);e.mime=c.getString(5);e.bitrate=c.getInt(6);return e;}}
 List<Entry> entries(){List<Entry> rows=new ArrayList<>();try(Cursor c=store.getReadableDatabase().rawQuery("SELECT id FROM downloads ORDER BY created DESC",null)){while(c.moveToNext()){Entry e=entry(c.getString(0));if(e!=null)rows.add(e);}}return rows;}
 File readyFile(String id){Entry e=entry(id);return e!=null&&e.status==READY?DownloadedAudio.ready(root(),e.path,e.bytes):null;}
 String localArtwork(String id){try{File root=root();if(root==null)return "";File f=new File(root,DownloadedAudio.key(id)+".jpg");return f.isFile()?Uri.fromFile(f).toString():"";}catch(Exception failure){return "";}}
 boolean isLocalArtwork(Uri uri){return uri!=null&&"file".equals(uri.getScheme())&&safe(uri.getPath())!=null&&uri.getPath().endsWith(".jpg");}
 List<PodcastFeed.Episode> readyEpisodes(){List<PodcastFeed.Episode> rows=new ArrayList<>();for(Entry e:entries())if(readyFile(e.id)!=null){PodcastFeed.Episode episode=store.episode(e.id);if(episode!=null)rows.add(episode);}return rows;}
 MediaItem offlineItem(PodcastFeed.Episode episode){File file=readyFile(episode.id);if(file==null)return null;Entry saved=entry(episode.id);PodcastFeed show=store.feed(episode.feed);Bundle extras=new Bundle();extras.putBoolean(OFFLINE,true);extras.putLong(MediaConstants.EXTRAS_KEY_DOWNLOAD_STATUS,MediaConstants.EXTRAS_VALUE_STATUS_DOWNLOADED);MediaMetadata.Builder metadata=new MediaMetadata.Builder().setTitle(episode.title).setArtist(show==null?"Podcast":show.title).setAlbumTitle(show==null?"Podcast":show.title).setIsBrowsable(false).setIsPlayable(true).setMediaType(MediaMetadata.MEDIA_TYPE_PODCAST_EPISODE).setExtras(extras);String art=localArtwork(episode.id);if(!art.isEmpty()){try{File cover=safe(Uri.parse(art).getPath());if(cover!=null&&cover.length()<=512*1024)try(InputStream in=new FileInputStream(cover)){metadata.setArtworkData(CompatIo.readAll(in),MediaMetadata.PICTURE_TYPE_FRONT_COVER);}}catch(Exception optional){}}return new MediaItem.Builder().setMediaId(episode.id).setUri(Uri.fromFile(file)).setMimeType(saved.mime).setMediaMetadata(metadata.build()).build();}
 MediaItem preferredItem(PodcastFeed.Episode e,PodcastFeed show){MediaItem local=offlineItem(e);return local==null?PodcastPlayback.item(e,show):local;}
 static boolean isOffline(MediaItem item){return item!=null&&item.mediaMetadata.extras!=null&&item.mediaMetadata.extras.getBoolean(OFFLINE,false);}
 String format(String id){Entry e=entry(id);if(e==null||e.status!=READY)return "";String type="audio/mpeg".equals(e.mime)?"MP3":"audio/mp4".equals(e.mime)?"M4A":e.mime==null?"Audio":e.mime.replace("audio/","").toUpperCase(Locale.ROOT);return type+(e.bitrate>0?" · "+Math.round(e.bitrate/1000f)+" kbps":"")+" · "+String.format(Locale.ROOT,"%.1f MB",e.bytes/1048576.0);}
 synchronized void enqueue(PodcastFeed.Episode episode)throws Exception{
  DownloadedAudio.key(episode.id);Entry existing=entry(episode.id);if(existing!=null&&(existing.status==QUEUED||readyFile(episode.id)!=null))return;
  Uri source=Uri.parse(episode.url);if(!("http".equalsIgnoreCase(source.getScheme())||"https".equalsIgnoreCase(source.getScheme()))||source.getHost()==null||source.getUserInfo()!=null)throw new IOException("Invalid publisher URL");
  File dir=root();if(dir==null||(!dir.isDirectory()&&!dir.mkdirs())||dir.getUsableSpace()<32L*1024*1024)throw new IOException("Storage unavailable");
  if(existing!=null)delete(episode.id);
  String name=DownloadedAudio.key(episode.id)+".audio";File target=new File(dir,name);if(target.exists()&&!target.delete())throw new IOException("Cannot replace file");
  DownloadManager.Request request=new DownloadManager.Request(source).setTitle(episode.title).setDescription("WeRadyus · Podcast").setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED).setAllowedOverMetered(true).setDestinationInExternalFilesDir(context,Environment.DIRECTORY_PODCASTS,name);
  long job=manager.enqueue(request);try{ContentValues values=new ContentValues();values.put("id",episode.id);values.put("job",job);values.put("path",target.getAbsolutePath());values.put("status",QUEUED);values.put("created",System.currentTimeMillis());store.getWritableDatabase().insertWithOnConflict("downloads",null,values,SQLiteDatabase.CONFLICT_REPLACE);}catch(Exception failure){manager.remove(job);throw failure;}changed();
 }
 synchronized boolean delete(String id){Entry e=entry(id);if(e==null)return true;File file=safe(e.path);if(file==null&&e.status==READY)return false;if(e.status!=READY)manager.remove(e.job);if(file!=null&&file.exists()&&!file.delete())return false;File base=root();if(base!=null){for(DownloadedAudio.Format f:DownloadedAudio.Format.values()){File sibling=new File(base,DownloadedAudio.key(id)+"."+f.extension);if(sibling.exists()&&!sibling.delete())return false;}}manager.remove(e.job);File dir=root();if(dir!=null){try{new File(dir,DownloadedAudio.key(id)+".jpg").delete();new File(dir,DownloadedAudio.key(id)+".jpg.part").delete();}catch(Exception ignored){}}store.getWritableDatabase().delete("downloads","id=?",new String[]{id});changed();return true;}
 void reconcileAsync(Runnable done){if(!refreshing.compareAndSet(false,true)){if(done!=null)worker.execute(done);return;}worker.execute(()->{try{reconcile();}finally{refreshing.set(false);if(done!=null)done.run();}});}
 private synchronized void reconcile(){for(Entry e:entries()){
  if(e.status==READY){if(readyFile(e.id)==null)fail(e);continue;}if(e.status!=QUEUED)continue;
  try(Cursor c=manager.query(new DownloadManager.Query().setFilterById(e.job))){if(c==null||!c.moveToFirst()){fail(e);continue;}int status=c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));if(status==DownloadManager.STATUS_FAILED){fail(e);continue;}if(status!=DownloadManager.STATUS_SUCCESSFUL)continue;
   File file=safe(e.path);if(file==null)throw new IOException("Invalid file");if(!file.isFile()){for(DownloadedAudio.Format f:DownloadedAudio.Format.values()){File recovered=new File(file.getParentFile(),DownloadedAudio.key(e.id)+"."+f.extension);if(recovered.isFile()){file=recovered;break;}}}
   long expected=c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES));if(!file.isFile()||file.length()<4||expected>0&&file.length()!=expected)throw new IOException("Incomplete download");
   DownloadedAudio.Format format=DownloadedAudio.inspect(file);int bitrate=0;MediaMetadataRetriever metadata=new MediaMetadataRetriever();try{metadata.setDataSource(file.getAbsolutePath());if(!"yes".equals(metadata.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO)))throw new IOException("No audio track");if(format==DownloadedAudio.Format.M4A&&"yes".equals(metadata.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO)))throw new IOException("Video is not a podcast audio file");try{bitrate=Integer.parseInt(metadata.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE));}catch(Exception optional){}}finally{metadata.release();}
   File finalFile=new File(file.getParentFile(),DownloadedAudio.key(e.id)+"."+format.extension);if(!file.equals(finalFile)&&!file.renameTo(finalFile))throw new IOException("Cannot finalize audio");ContentValues v=new ContentValues();v.put("path",finalFile.getAbsolutePath());v.put("status",READY);v.put("bytes",finalFile.length());v.put("mime",format.mime);v.put("bitrate",bitrate);store.getWritableDatabase().update("downloads",v,"id=?",new String[]{e.id});changed();artworkWorker.execute(()->cacheCover(e.id));
  }catch(Exception failure){DiagLog.d(context,"PODCAST_DOWNLOAD","id="+e.id+" error="+failure);fail(e);}
 }}
 private void fail(Entry e){manager.remove(e.job);File file=safe(e.path);if(file!=null)file.delete();ContentValues v=new ContentValues();v.put("status",FAILED);store.getWritableDatabase().update("downloads",v,"id=?",new String[]{e.id});changed();}
 private void cacheCover(String id){try{PodcastFeed.Episode e=store.episode(id);if(e==null||e.image.isEmpty()||readyFile(id)==null)return;byte[] bytes=PodcastCatalog.bytes(e.image,4*1024*1024);BitmapFactory.Options options=new BitmapFactory.Options();options.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(bytes,0,bytes.length,options);int sample=1;while(options.outWidth/sample>512||options.outHeight/sample>512)sample*=2;options.inJustDecodeBounds=false;options.inSampleSize=sample;Bitmap bitmap=BitmapFactory.decodeByteArray(bytes,0,bytes.length,options);if(bitmap==null)return;synchronized(this){if(readyFile(id)==null)return;File cover=new File(root(),DownloadedAudio.key(id)+".jpg"),temporary=new File(root(),DownloadedAudio.key(id)+".jpg.part");try(OutputStream out=new FileOutputStream(temporary)){if(!bitmap.compress(Bitmap.CompressFormat.JPEG,90,out))throw new IOException("Artwork encode failed");}if(!temporary.renameTo(cover)){temporary.delete();return;}changed();}}catch(Exception optional){}}
 private void changed(){context.getSharedPreferences(PREFS,0).edit().putString("revision",UUID.randomUUID().toString()).apply();}
 public static final class Receiver extends BroadcastReceiver {public void onReceive(Context context,Intent intent){if(!DownloadManager.ACTION_DOWNLOAD_COMPLETE.equals(intent.getAction()))return;PendingResult pending=goAsync();PodcastDownloads.get(context).reconcileAsync(pending::finish);}}
}
