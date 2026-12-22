package local.mc;
import android.graphics.*;
import android.view.*;
import android.os.SystemClock;
final class Orbit extends View{
 final Main m;Sample s;
 Paint p=new Paint(7);float dp,r,ox,oy,drag,downX,downY;
 boolean dual,held;int finger=-1;
 Bitmap[] art=new Bitmap[2];
 String[][] labels=new String[2][4];
 int[] tint={0xffff89b1,0xff58eaff};
 Orbit(Main main){super(main);m=main;dp=getResources().getDisplayMetrics().density;setFocusable(true);setClickable(true);}
 void show(Sample next){
  boolean both=next.present[0]&&next.present[1];
  if(s==null||dual!=both||s.present[0]!=next.present[0]){held=false;drag=0;finger=-1;}
  dual=both;s=next;String desc="";
  for(int k=0;k<2;k++)if(s.present[k]){
   labels[k]=new String[]{k==0?"4G":"5G",s.band[k].isEmpty()?"":s.band[k],s.freq[k].isEmpty()?"بانتظار التردد":Readout.field(s,2,k),Double.isNaN(s.db[k])?"":Readout.field(s,1,k)};
   desc+=android.text.TextUtils.join(" ",labels[k])+" ";
  }
  setContentDescription(desc+" • عرض تفاصيل الإشارة");invalidate();
 }
 Bitmap texture(int k){
  Bitmap b=Bitmap.createBitmap(640,640,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);
  c.translate(320,320);Paint q=new Paint(3);boolean blue=k==1;
  int[] ring=blue?new int[]{0xff6635ff,0xff007aff,0xffafffff,0xff00e4ff,0xff3743ff,0xffefbbff,0xff176fff,0xffc4ffff,0xff189aff,0xffb171ff,0xff6635ff}:new int[]{0xffad37cd,0xffffe1c7,0xffff7860,0xffffbdf4,0xffb7289c,0xffff622e,0xffffedb5,0xfffc7cce,0xffa94fff,0xffffd0ea,0xffad37cd};
  q.setShader(new RadialGradient(0,0,320,new int[]{0,0,blue?0x680055ff:0x67ff407a,0},new float[]{0,.72f,.81f,1},Shader.TileMode.CLAMP));c.drawCircle(0,0,320,q);
  SweepGradient rim=new SweepGradient(0,0,ring,null);q.setShader(rim);c.drawCircle(0,0,255,q);
  q.setShader(new RadialGradient(-10,-6,267,new int[]{blue?0xff030e34:0xff220d29,blue?0xff05103a:0xff2e0c27,blue?0xe2002364:0xd951133e,0x25063484,0x00ffffff},new float[]{0,.60f,.80f,.94f,1},Shader.TileMode.CLAMP));c.drawCircle(0,0,254,q);
  q.setStyle(Paint.Style.STROKE);
  for(int i=0;i<30;i++){
   Path line=new Path();
   for(int j=0;j<=240;j++){
    double t=j*Math.PI/120,rad=248-(10+i*.79)*(1+Math.sin(t*3+i*.12+k))*.52-5*Math.cos(t*5+i*.19);
    float x=(float)(rad*Math.cos(t)),y=(float)(rad*Math.sin(t));
    if(j==0)line.moveTo(x,y);else line.lineTo(x,y);
   }
   q.setShader(rim);q.setAlpha(i%7==0?156:36);q.setStrokeWidth(i%7==0?2:4);c.drawPath(line,q);
  }
  q.setAlpha(255);q.setShader(null);q.setColor(0xaaffffff);q.setStrokeWidth(1.6f);c.drawCircle(0,0,253,q);
  q.setStyle(Paint.Style.FILL);
  for(int a:new int[]{blue?233:214,blue?304:262,blue?80:120}){
   c.save();c.rotate(a);c.translate(239,0);c.scale(.18f,1);
   q.setShader(new RadialGradient(0,0,85,0xfaffffff,0x00ffffff,Shader.TileMode.CLAMP));c.drawCircle(0,0,85,q);c.restore();
  }
  return b;
 }
 void label(Canvas c,String text,float y,float size,int color,boolean bold){
  p.setTypeface(bold?Typeface.DEFAULT_BOLD:Typeface.DEFAULT);p.setTextSize(size);
  if(p.measureText(text)>1.53f*r)p.setTextSize(size*1.53f*r/p.measureText(text));
  p.setTextAlign(Paint.Align.CENTER);p.setColor(color);c.drawText(text,0,y,p);
 }
 protected void onDraw(Canvas c){
  if(s==null)return;
  float w=getWidth(),h=getHeight();ox=w/2;oy=h/2;
  r=Math.min(w*(dual?.241f:.37f),h*(dual?.403f:.443f));
  float t=(SystemClock.uptimeMillis()%7200)/7200f*6.283185f;
  if(!held)drag*=.78f;
  float off=dual?r*(.95f+.16f*drag):0;
  for(int k=0;k<2;k++)if(s.present[k]){
   if(art[k]==null)art[k]=texture(k);
   float sign=k==0?-1:1;
   c.save();c.translate(ox+sign*off,oy-(dual?sign*r*.14f:0));
   float a=r*1.255f*(1-.10f*Math.max(0,drag));
   c.save();c.rotate((float)Math.sin(t+sign)*6);c.drawBitmap(art[k],null,new RectF(-a,-a,a,a),null);c.restore();
   if(held&&finger==k)c.scale(.94f,.94f);
   label(c,labels[k][0],-.105f*r,.54f*r,Color.WHITE,true);
   label(c,labels[k][1],.125f*r,.205f*r,tint[k],true);
   label(c,labels[k][2],.33f*r,.161f*r,Color.WHITE,false);
   label(c,labels[k][3],.543f*r,.175f*r,Color.WHITE,true);
   c.restore();
  }
  if(dual){
   c.save();c.translate(ox,oy);float u=r*.19f;
   p.setColor(0xff143786);c.drawCircle(0,0,u,p);p.setStyle(Paint.Style.STROKE);
   p.setColor(0xff9ffaff);p.setStrokeWidth(dp);c.drawCircle(0,0,u,p);
   p.setStrokeWidth(1.7f*dp);p.setColor(Color.WHITE);c.rotate(-45);
   for(int i:new int[]{-1,1}){float dx=i*(.28f+drag*.22f)*u;c.drawRoundRect(new RectF(dx-u*.37f,-u*.22f,dx+u*.37f,u*.22f),u*.22f,u*.22f,p);}
   p.setStyle(Paint.Style.FILL);c.restore();
  }
  if(isShown()&&m.foreground&&!m.paused)postInvalidateDelayed(50);else if(Math.abs(drag)>.01)postInvalidateDelayed(30);
 }
 public boolean performClick(){super.performClick();m.expand(!m.expanded);return true;}
 public boolean onTouchEvent(MotionEvent e){
  if(s==null||r==0)return false;
  float x=e.getX(),y=e.getY();
  switch(e.getActionMasked()){
   case 0:downX=x;downY=y;finger=dual?(x<ox?0:1):(s.present[1]?1:0);held=true;break;
   case 2:if(held&&Math.abs(x-downX)>Math.abs(y-downY)){
    getParent().requestDisallowInterceptTouchEvent(true);
    drag=Math.min(1,Math.max(-1,(x-downX)*(finger==0?-1:1)/(.65f*r)));invalidate();
   }break;
   case 1:
    if(held){
     if(dual&&drag>.68f){performHapticFeedback(1);m.chooseSolo();}
     else if(!dual&&Math.abs(x-downX)>.45f*r){performHapticFeedback(1);m.openRadio(4);}
     else if(Math.hypot(x-downX,y-downY)<12*dp){m.plot.filter=m.plot.filter==finger?-1:finger;m.plot.invalidate();m.chartTitle.setText(m.chartName());if(m.expanded)m.expand(false);performClick();}
    }
   case 3:held=false;getParent().requestDisallowInterceptTouchEvent(false);invalidate();break;
  }return true;
 }
}
