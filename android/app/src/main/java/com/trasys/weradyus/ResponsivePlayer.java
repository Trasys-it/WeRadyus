package com.trasys.weradyus;
import android.view.*;import android.widget.*;
/** Cover takes only the space left after text and controls. Scroll remains available for large fonts and landscape. */
final class ResponsivePlayer {
 static void bind(View viewport,LinearLayout card,ImageView cover){bind(viewport,card,cover,218);}
 static void bind(View viewport,LinearLayout card,ImageView cover,int maximumCoverDp){
  float density=card.getResources().getDisplayMetrics().density;
  Runnable fit=()->{
   if(card.getParent()==null||viewport.getWidth()==0||viewport.getHeight()==0)return;
   LinearLayout.LayoutParams outer=(LinearLayout.LayoutParams)card.getLayoutParams();
   int width=Math.max(1,viewport.getWidth()-outer.leftMargin-outer.rightMargin-card.getPaddingLeft()-card.getPaddingRight());
   int used=card.getPaddingTop()+card.getPaddingBottom()+outer.topMargin+outer.bottomMargin;
   for(int i=0;i<card.getChildCount();i++){View child=card.getChildAt(i);if(child==cover||child.getVisibility()==View.GONE)continue;
    LinearLayout.LayoutParams lp=(LinearLayout.LayoutParams)child.getLayoutParams();
    child.measure(View.MeasureSpec.makeMeasureSpec(Math.max(1,width-lp.leftMargin-lp.rightMargin),View.MeasureSpec.EXACTLY),lp.height>=0?View.MeasureSpec.makeMeasureSpec(lp.height,View.MeasureSpec.EXACTLY):View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));
    used+=child.getMeasuredHeight()+lp.topMargin+lp.bottomMargin;
   }
   LinearLayout.LayoutParams lp=(LinearLayout.LayoutParams)cover.getLayoutParams();
   int height=Math.max(Math.round(48*density),Math.min(Math.min(width,Math.round(maximumCoverDp*density)),viewport.getHeight()-used-lp.topMargin-lp.bottomMargin));
   if(lp.height!=height){lp.height=height;cover.setLayoutParams(lp);}
  };
  card.getViewTreeObserver().addOnGlobalLayoutListener(()->fit.run());
  viewport.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->fit.run());
  card.post(fit);
  View parent=(View)card.getParent();if(parent.getParent() instanceof ScrollView){ScrollView scroll=(ScrollView)parent.getParent();scroll.setFocusableInTouchMode(true);scroll.requestFocus();scroll.post(()->scroll.scrollTo(0,0));}
 }
}
