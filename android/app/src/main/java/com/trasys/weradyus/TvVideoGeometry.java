package com.trasys.weradyus;
/** Centered letterbox scales; the video is never stretched or cropped. */
final class TvVideoGeometry {
 static float[] fit(int width,int height,float aspect){if(width<=0||height<=0||aspect<=0||Float.isNaN(aspect)||Float.isInfinite(aspect))return new float[]{1,1};float box=(float)width/height;return aspect<box?new float[]{aspect/box,1}:new float[]{1,box/aspect};}
}
