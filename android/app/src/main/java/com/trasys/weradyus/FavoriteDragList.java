package com.trasys.weradyus;

import android.content.ClipData;
import android.os.SystemClock;
import android.view.*;
import android.widget.*;
import androidx.core.view.ViewCompat;

/** Native long-press drag with a floating row, live order preview and edge scrolling. */
final class FavoriteDragList {
 interface Callbacks {int size();void begin(int position);void move(int from,int to);void finish(boolean commit);}
 private final ListView list;private final Callbacks callbacks;
 private boolean active,scrollPosted;private int position=-1;private float dragY;private long suppressUntil;
 private final View.OnAttachStateChangeListener attachment=new View.OnAttachStateChangeListener(){public void onViewAttachedToWindow(View view){}public void onViewDetachedFromWindow(View view){cancel();}};
 FavoriteDragList(ListView list,Callbacks callbacks){
  this.list=list;this.callbacks=callbacks;list.addOnAttachStateChangeListener(attachment);
  list.setOnItemLongClickListener((parent,row,index,id)->{
   if(active||index<0||index>=callbacks.size()||callbacks.size()<2)return true;
   active=true;position=index;dragY=row.getTop()+row.getHeight()/2f;callbacks.begin(index);
   row.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
   boolean accepted=ViewCompat.startDragAndDrop(row,ClipData.newPlainText("WeRadyus favorite",""),new View.DragShadowBuilder(row),this,0);
   if(!accepted)finish(false);return true;
  });
  list.setOnDragListener((view,event)->{
   if(event.getLocalState()!=this)return false;
   switch(event.getAction()){
    case DragEvent.ACTION_DRAG_STARTED:return active;
    case DragEvent.ACTION_DRAG_LOCATION:if(active){dragY=event.getY();moveAtPointer();scheduleScroll();}return true;
    case DragEvent.ACTION_DROP:if(active){dragY=event.getY();moveAtPointer();finish(true);}return true;
    case DragEvent.ACTION_DRAG_EXITED:stopScroll();return true;
    case DragEvent.ACTION_DRAG_ENDED:if(active)finish(false);return true;
    default:return true;
   }
  });
 }
 boolean suppressClick(){return active||SystemClock.uptimeMillis()<suppressUntil;}
 private void moveAtPointer(){
  if(!active||list.getChildCount()==0)return;
  int first=list.getFirstVisiblePosition(),target=first;float closest=Float.MAX_VALUE;
  for(int i=0;i<list.getChildCount();i++){View row=list.getChildAt(i);float distance=Math.abs(dragY-(row.getTop()+row.getHeight()/2f));if(distance<closest){closest=distance;target=first+i;}}
  target=Math.max(0,Math.min(callbacks.size()-1,target));if(target!=position){int old=position;position=target;callbacks.move(old,target);}
 }
 private int scrollDelta(){float density=list.getResources().getDisplayMetrics().density;float edge=Math.min(64*density,list.getHeight()/4f);float top=list.getPaddingTop()+edge,bottom=list.getHeight()-list.getPaddingBottom()-edge;if(dragY<top&&list.canScrollVertically(-1))return -Math.max(1,Math.round(12*density*Math.min(1,(top-dragY)/edge)));if(dragY>bottom&&list.canScrollVertically(1))return Math.max(1,Math.round(12*density*Math.min(1,(dragY-bottom)/edge)));return 0;}
 private final Runnable autoScroll=new Runnable(){public void run(){scrollPosted=false;if(!active)return;int delta=scrollDelta();if(delta!=0){list.scrollListBy(delta);moveAtPointer();scheduleScroll();}}};
 private void scheduleScroll(){if(active&&!scrollPosted&&scrollDelta()!=0){scrollPosted=true;ViewCompat.postOnAnimation(list,autoScroll);}}
 private void stopScroll(){list.removeCallbacks(autoScroll);scrollPosted=false;}
 private void finish(boolean commit){if(!active)return;active=false;stopScroll();position=-1;suppressUntil=SystemClock.uptimeMillis()+250;callbacks.finish(commit);}
 void cancel(){finish(false);stopScroll();}
 void close(){cancel();list.setOnItemLongClickListener(null);list.setOnDragListener(null);list.removeOnAttachStateChangeListener(attachment);}
}
