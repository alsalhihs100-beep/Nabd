package local.mc;
final class SlideRule{
 static float progress(float x,int width,int height){
  return Math.max(0,Math.min(1,(x-height/2f)/Math.max(1,width-height)));
 }
 static boolean completed(float progress,float y,int height){
  return progress>=.9f&&y>=0&&y<height;
 }
}
