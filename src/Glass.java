package local.mc;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.content.Context;
final class Glass extends Drawable{
 static final int SKY=0,PANE=1,KEY=2,CHOICE=3,CTA=4,NAV=5,AMBER=6;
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
  if(kind==SKY)colors=new int[]{0xfffcfaf8,0xfff7f4ef,0xffe8e1da};
  else if(kind==AMBER)colors=new int[]{0xffffed99,0xffffb118,0xffff8500};
  else if(kind==CTA)colors=new int[]{0xff302a26,0xff171311,0xff392c21};
  else if(kind==CHOICE)colors=new int[]{0xffa24100,0xff000000|col,0xff733300};
  else if(kind==NAV)colors=new int[]{0xfffcfaf8,0xfffaf7f3,0xffebe5df};
  else if(kind==KEY)colors=new int[]{0xffffffff,0xfffffdfa,0xffe9e2da};
  else colors=new int[]{0xffffffff,0xfffffdfa,0xfff8f5f2};
  body=new LinearGradient(x,y,x+w*.63f,y+h,colors,null,Shader.TileMode.CLAMP);
  shine=new RadialGradient(x+w*.07f,y-h*.18f,Math.max(w*.85f,h),new int[]{(col==0?0x20ffffff:0x10000000|col),0x00ffffff},null,Shader.TileMode.CLAMP);
  stroke=new LinearGradient(x,y,x+w,y+h,new int[]{0xffffffff,0xffe4dcd2,0xffffffff,0xffbfae9c},new float[]{0,.33f,.68f,1},Shader.TileMode.CLAMP);
 }
 void glow(Canvas c,float x,float y,float radius,int color){
  p.setShader(new RadialGradient(x,y,radius,color,color&0xffffff,Shader.TileMode.CLAMP));c.drawCircle(x,y,radius,p);
 }
 public void draw(Canvas c){
  if(body==null)return;
  p.setStyle(Paint.Style.FILL);p.setColor(Color.WHITE);p.setAlpha(opacity);p.setShader(body);
  if(kind==SKY){
   Rect b=getBounds();float w=b.width(),h=b.height();c.save();c.translate(b.left,b.top);c.drawRect(0,0,w,h,p);
   glow(c,w*.46f,h*.26f,Math.max(1,w*.69f),0x8affffff);
   c.restore();return;
  }
  c.drawRoundRect(rect,r,r,p);
  if(kind==KEY||kind==AMBER){
   p.setShader(null);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp*2);
   p.setColor(kind==KEY?0x40725c42:0x907a3700);c.drawRoundRect(rect,r,r,p);
   p.setColor(0xafffffff);p.setStrokeWidth(dp);
   c.drawLine(rect.left+r,rect.top+2*dp,rect.right-r,rect.top+2*dp,p);
  }
  if(kind==PANE||kind==NAV){p.setShader(shine);c.drawRoundRect(rect,r,r,p);}
  p.setShader(null);
  if(pressed){p.setColor(0x26883900);c.drawRoundRect(rect,r,r,p);}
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
