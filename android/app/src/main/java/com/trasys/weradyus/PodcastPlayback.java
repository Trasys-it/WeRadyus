package com.trasys.weradyus;
import android.app.PendingIntent;import android.content.*;import android.os.*;import android.net.Uri;
import androidx.media3.common.*;import androidx.media3.exoplayer.*;import androidx.media3.session.*;
import java.util.*;

final class PodcastPlayback {
 static final String SEEK_BACK="com.trasys.weradyus.PODCAST_BACK_10",SEEK_FORWARD="com.trasys.weradyus.PODCAST_FORWARD_10";
 static final String EXPECTED_EPISODE="episode",RESULT_TAPS="taps",RESULT_POSITION="position";
 static final long SEEK_MS=10000;
 static SessionCommand seekCommand(boolean forward){return new SessionCommand(forward?SEEK_FORWARD:SEEK_BACK,Bundle.EMPTY);}
 private final PodcastSeekSteps seekSteps=new PodcastSeekSteps();private boolean applyingStep;
 private final Context context;
 ExoPlayer player;private PodcastStore store;private Handler timer;private String active="";private SharedPreferences mode;
 private final SharedPreferences.OnSharedPreferenceChangeListener modeListener=(p,k)->{if(k.equals("audio_mode")&&!p.getString(k,"radio").equals("podcast")&&player!=null){seekSteps.reset();save(false);player.pause();}};
 private final Runnable checkpoint=new Runnable(){public void run(){if(player!=null&&player.getPlayWhenReady()&&player.getPlaybackState()!=Player.STATE_IDLE)save(player.getPlaybackState()==Player.STATE_ENDED);timer.postDelayed(this,5000);}};
 public static MediaItem item(PodcastFeed.Episode e,PodcastFeed f){MediaMetadata.Builder m=new MediaMetadata.Builder().setTitle(e.title).setArtist(f==null?"Podcast":f.title).setAlbumTitle(f==null?"Podcast":f.title).setIsBrowsable(false).setIsPlayable(true).setMediaType(MediaMetadata.MEDIA_TYPE_PODCAST_EPISODE);if(!e.image.isEmpty())m.setArtworkUri(Uri.parse(e.image));return new MediaItem.Builder().setMediaId(e.id).setUri(e.url).setMediaMetadata(m.build()).build();}
 PodcastPlayback(Context owner){context=owner.getApplicationContext();store=new PodcastStore(context);mode=context.getSharedPreferences("webradio",Context.MODE_PRIVATE);timer=new Handler(Looper.getMainLooper());DefaultLoadControl load=new DefaultLoadControl.Builder().setBufferDurationsMs(300000,600000,1000,2000).setPrioritizeTimeOverSizeThresholds(true).build();player=new ExoPlayer.Builder(context).setLoadControl(load).setSeekBackIncrementMs(SEEK_MS).setSeekForwardIncrementMs(SEEK_MS).build();player.setAudioAttributes(new AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_SPEECH).build(),true);player.setHandleAudioBecomingNoisy(true);player.setRepeatMode(Player.REPEAT_MODE_OFF);
 player.addListener(new Player.Listener(){
  public void onPlayWhenReadyChanged(boolean ready,int reason){if(ready)mode.edit().putString("audio_mode","podcast").apply();}
  public void onMediaItemTransition(MediaItem item,int reason){seekSteps.reset();active=item==null?"":item.mediaId;if(item!=null){context.getSharedPreferences("podcasts",Context.MODE_PRIVATE).edit().putString("last_episode",active).apply();if(reason==Player.MEDIA_ITEM_TRANSITION_REASON_AUTO||reason==Player.MEDIA_ITEM_TRANSITION_REASON_SEEK){long at=store.resume(active);if(at>0)player.seekTo(at);}}}
  public void onPositionDiscontinuity(Player.PositionInfo oldPos,Player.PositionInfo newPos,int reason){if(!applyingStep)seekSteps.reset();if(oldPos.mediaItem!=null&&!oldPos.mediaItem.mediaId.equals(newPos.mediaItem==null?"":newPos.mediaItem.mediaId))store.progress(oldPos.mediaItem.mediaId,oldPos.positionMs,0,reason==Player.DISCONTINUITY_REASON_AUTO_TRANSITION);else save(false);}
  public void onIsPlayingChanged(boolean playing){if(playing&&!mode.getString("audio_mode","radio").equals("podcast"))player.pause();save(player.getPlaybackState()==Player.STATE_ENDED);}
  public void onPlaybackStateChanged(int state){if(state==Player.STATE_ENDED)save(true);}
  public void onPlayerError(PlaybackException e){save(false);DiagLog.d(context,"PODCAST","error="+e.errorCode+" episode="+active);}
 });
 mode.registerOnSharedPreferenceChangeListener(modeListener);
 String last=context.getSharedPreferences("podcasts",Context.MODE_PRIVATE).getString("last_episode","");PodcastFeed.Episode e=store.episode(last);if(e!=null){List<PodcastFeed.Episode> episodes=PodcastDownloads.get(context).readyFile(last)!=null?PodcastDownloads.get(context).readyEpisodes():store.episodes(e.feed);List<MediaItem> q=new ArrayList<>();int at=-1;for(PodcastFeed.Episode x:episodes){if(x.id.equals(e.id))at=q.size();q.add(PodcastDownloads.get(context).preferredItem(x,store.feed(x.feed)));}if(at<0){q.add(0,PodcastDownloads.get(context).preferredItem(e,store.feed(e.feed)));at=0;}if(!q.isEmpty())player.setMediaItems(q,at,store.resume(last));}timer.postDelayed(checkpoint,5000);
 }
 boolean canSeek(){return player!=null&&player.getCurrentMediaItem()!=null&&player.getCurrentMediaItem().mediaId.startsWith("pod:")&&player.isCurrentMediaItemSeekable()&&player.isCommandAvailable(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM);}
 SessionResult seekTen(boolean forward,String expected){
  if(!canSeek())return new SessionResult(SessionResult.RESULT_ERROR_NOT_SUPPORTED);
  String id=player.getCurrentMediaItem().mediaId;if(expected!=null&&!expected.isEmpty()&&!id.equals(expected))return new SessionResult(SessionResult.RESULT_ERROR_INVALID_STATE);
  long target=seekSteps.add(id,player.getCurrentPosition(),player.getDuration(),forward?SEEK_MS:-SEEK_MS,SystemClock.elapsedRealtime());
  int taps=seekSteps.count();applyingStep=true;try{player.seekTo(target);}finally{applyingStep=false;}
  Bundle result=new Bundle();result.putString(EXPECTED_EPISODE,id);result.putInt(RESULT_TAPS,taps);result.putLong(RESULT_POSITION,target);return new SessionResult(SessionResult.RESULT_SUCCESS,result);
 }
 private void save(boolean completed){if(player==null||active.isEmpty())return;long duration=player.getDuration();store.progress(active,player.getCurrentPosition(),duration==C.TIME_UNSET?0:duration,completed||player.getPlaybackState()==Player.STATE_ENDED);}
 void release(){timer.removeCallbacksAndMessages(null);mode.unregisterOnSharedPreferenceChangeListener(modeListener);save(player.getPlaybackState()==Player.STATE_ENDED);player.release();store.close();}
}
