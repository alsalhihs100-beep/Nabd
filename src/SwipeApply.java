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
  slide=canSlide;reset();setText(label);setPadding(slide?m.d(42):0,0,0,0);
 }
 void reset(){dragging=false;progress=0;invalidate();}
 @Override public boolean onTouchEvent(MotionEvent e){
  if(!isEnabled())return false;
  if(!slide)return super.onTouchEvent(e);
  int a=e.getActionMasked();float h=getHeight();
  if(a==MotionEvent.ACTION_DOWN){
   dragging=e.getX()<=h;
   if(dragging)getParent().requestDisallowInterceptTouchEvent(true);
   return dragging;
  }
  if(!dragging)return false;
  progress=SlideRule.progress(e.getX(),getWidth(),getHeight());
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
  float y=getHeight()/2f,x=y+progress*(getWidth()-2*y);
  p.setStyle(Paint.Style.FILL);p.setColor(Color.WHITE);c.drawCircle(x,y,y-m.d(5),p);
  p.setColor(0xff813bda);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(m.d(2));p.setStrokeCap(Paint.Cap.ROUND);
  int a=m.d(7);c.drawLine(x-a,y,x+a,y,p);c.drawLine(x,y-a,x+a,y,p);c.drawLine(x,y+a,x+a,y,p);
 }
}
