package local.mc;
import android.graphics.*;
import android.view.*;
import android.widget.TextView;

final class SwipeApply extends TextView{
 final Main m;
 boolean dragging,slide;
 float progress;
 final Paint p=new Paint(3);
 SwipeApply(Main m,Runnable onConfirm){
  super(m);this.m=m;
  setGravity(Gravity.CENTER);setTextSize(16);setTypeface(Typeface.DEFAULT_BOLD);
  setTextColor(Color.WHITE);setBackground(m.glass(Glass.CTA,0,28));
  setFocusable(true);setOnClickListener(v->{performHapticFeedback(1);onConfirm.run();});
 }
 void bind(boolean canSlide,String label){
  slide=canSlide;reset();setText(label);setPadding(0,0,slide?m.d(42):0,0);
 }
 void reset(){dragging=false;progress=0;invalidate();}
 @Override public boolean onTouchEvent(MotionEvent e){
  if(!isEnabled())return false;
  if(!slide)return super.onTouchEvent(e);
  int a=e.getActionMasked();float h=getHeight();
  if(a==MotionEvent.ACTION_DOWN){
   dragging=e.getX()>=getWidth()-h;
   if(dragging)getParent().requestDisallowInterceptTouchEvent(true);
   return dragging;
  }
  if(!dragging)return false;
  progress=SlideRule.progress(getWidth()-e.getX(),getWidth(),getHeight());
  if(a==MotionEvent.ACTION_UP||a==MotionEvent.ACTION_CANCEL||a==MotionEvent.ACTION_POINTER_DOWN){
   boolean commit=a==MotionEvent.ACTION_UP&&SlideRule.completed(progress,e.getY(),getHeight());
   getParent().requestDisallowInterceptTouchEvent(false);reset();
   if(commit)performClick();
  }
  invalidate();return true;
 }
 protected void onDraw(Canvas c){
  if(!dragging)super.onDraw(c);
  if(!slide)return;
  float y=getHeight()/2f,x=getWidth()-y-progress*(getWidth()-2*y);
  p.setStyle(Paint.Style.FILL);
  p.setShader(new LinearGradient(0,4,0,getHeight(),new int[]{0xffffe887,0xffff8d00,0xffe86c00},null,Shader.TileMode.CLAMP));
  float r=y-m.d(4);
  c.drawRoundRect(x-r,y-r,x+r,y+r,m.d(13),m.d(13),p);
  p.setShader(null);p.setColor(0xff713100);p.setStrokeWidth(m.d(2));
  for(int j=-1;j<=1;j++)c.drawLine(x+j*m.d(5),y-m.d(9),x+j*m.d(5),y+m.d(9),p);
  if(!dragging){p.setColor(0xffffb52c);for(int j=0;j<2;j++){
   float a=m.d(18+j*8);c.drawLine(a,y,a+m.d(6),y-m.d(7),p);c.drawLine(a,y,a+m.d(6),y+m.d(7),p);
  }}
 }
}
