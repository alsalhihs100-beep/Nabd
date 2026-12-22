package local.mc;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.content.Context;
final class Glass extends Drawable{
 static final int SKY=0,PANE=1,KEY=2,CHOICE=3,CTA=4,NAV=5;
 final Paint p=new Paint(3);
 final int kind,col;
 final float dp,r;
 final RectF rect=new RectF();
 Shader body,shine,stroke;
 boolean pressed;
 int opacity=255;
 Glass(Context c,int type,int accent,int radius){
  dp=c.getResources().getDisplayMetrics().density;kind=type;col=accent&0xffffff;r=radius*dp;
 }
 public boolean isStateful(){return kind!=SKY;}
 protected boolean onStateChange(int[] states){
  boolean held=false;for(int s:states)if(s==android.R.attr.state_pressed)held=true;
  if(pressed==held)return false;pressed=held;invalidateSelf();return true;
 }
 protected void onBoundsChange(Rect b){
  float x=b.left,y=b.top,w=b.width(),h=b.height();if(w<1||h<1)return;
  rect.set(b);rect.inset(dp*.55f,dp*.55f);
  int[] colors;
  if(kind==SKY)colors=new int[]{0xff0c1330,0xff180c37,0xff040d28};
  else if(kind==CTA)colors=new int[]{0xff91edff,0xff72d8ff,0xff88baff};
  else if(kind==CHOICE)colors=new int[]{0xfff0faff,0xff000000|col,0xff000000|col};
  else if(kind==NAV)colors=new int[]{0xff232750,0xff121637,0xff1d1748};
  else if(kind==KEY)colors=new int[]{0x32ffffff,0x1bddeaff,0x151d2651};
  else colors=new int[]{0xff1b2b49,0xff15203a,0xff101b33};
  body=new LinearGradient(x,y,x+w*.63f,y+h,colors,null,Shader.TileMode.CLAMP);
  shine=new RadialGradient(x+w*.07f,y-h*.18f,Math.max(w*.85f,h),new int[]{(col==0?0x20ffffff:0x48000000|col),0x00ffffff},null,Shader.TileMode.CLAMP);
  stroke=new LinearGradient(x,y,x+w,y+h,new int[]{0x49ffffff,0x32e2edff,0x16b2cdff,0x55f5edff},new float[]{0,.33f,.68f,1},Shader.TileMode.CLAMP);
 }
 void glow(Canvas c,float x,float y,float radius,int color){
  p.setShader(new RadialGradient(x,y,radius,color,color&0xffffff,Shader.TileMode.CLAMP));c.drawCircle(x,y,radius,p);
 }
 public void draw(Canvas c){
  if(body==null)return;
  p.setStyle(Paint.Style.FILL);p.setColor(Color.WHITE);p.setAlpha(opacity);p.setShader(body);
  if(kind==SKY){
   Rect b=getBounds();float w=b.width(),h=b.height();c.save();c.translate(b.left,b.top);c.drawRect(0,0,w,h,p);
   glow(c,w*.46f,h*.26f,Math.max(1,w*.69f),0x554343a0);
   c.restore();return;
  }
  c.drawRoundRect(rect,r,r,p);
  if(kind==PANE||kind==NAV){p.setShader(shine);c.drawRoundRect(rect,r,r,p);}
  p.setShader(null);
  if(pressed){p.setColor(0x38ffffff);c.drawRoundRect(rect,r,r,p);}
  p.setColor(0xffffffff);p.setAlpha(opacity);p.setShader(stroke);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp*.9f);c.drawRoundRect(rect,r,r,p);
 }
 public void setAlpha(int a){opacity=a;invalidateSelf();}
 public void setColorFilter(ColorFilter f){p.setColorFilter(f);invalidateSelf();}
 public int getOpacity(){return PixelFormat.TRANSLUCENT;}
 static class Mark extends Drawable{
  final int id,clr;
  final Paint pen=new Paint(1);
  Mark(int i,int color,int size){id=i;clr=color;setBounds(0,0,size,size);}
  public void draw(Canvas c){
   Rect r=getBounds();c.save();c.translate(r.left,r.top);c.scale(r.width()/24f,r.height()/24f);
   pen.setColor(clr);pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(2);pen.setStrokeCap(Paint.Cap.ROUND);pen.setStrokeJoin(Paint.Join.ROUND);
   if(id==0){for(int i=0;i<4;i++)c.drawLine(4+5*i,19,4+5*i,16-i*4,pen);}
   if(id==1){Path path=new Path();path.moveTo(2,13);path.lineTo(6,13);path.lineTo(10,4);path.lineTo(14,20);path.lineTo(17,11);path.lineTo(22,11);c.drawPath(path,pen);}
   if(id==2){Path path=new Path();path.moveTo(12,22);path.cubicTo(8,17,4,13,4,10);path.cubicTo(4,-.5f,20,-.5f,20,10);path.cubicTo(20,13,16,17,12,22);c.drawPath(path,pen);c.drawCircle(12,10,2.7f,pen);}
   if(id==3){for(int i=0;i<3;i++){float x=i==1?16:8,y=5+7*i;c.drawLine(3,y,x-2.5f,y,pen);c.drawLine(x+2.5f,y,21,y,pen);c.drawCircle(x,y,2.4f,pen);}}
   if(id==4){c.drawLine(6,6,18,18,pen);c.drawLine(18,6,6,18,pen);}
   c.restore();
  }
  public void setAlpha(int a){pen.setAlpha(a);}
  public void setColorFilter(ColorFilter f){pen.setColorFilter(f);}
  public int getOpacity(){return PixelFormat.TRANSLUCENT;}
 }
}
