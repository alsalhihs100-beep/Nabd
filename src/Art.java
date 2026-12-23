package local.mc;
import android.content.Context;
import android.view.View;
import android.graphics.*;
import android.os.SystemClock;
import java.util.List;
class Art extends View{
 static final int[] C={0xff984000,0xff734522};
 static final int DIM=0xff64594e,WHITE=0xff201a15;
 final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
 final float dp;
 Art(Context c){super(c);dp=getResources().getDisplayMetrics().density;}
 void stroke(int col,float width){p.setShader(null);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);p.setColor(col);}
 void text(Canvas c,String s,float x,float y,float size,int col){
  p.setShader(null);p.setStyle(Paint.Style.FILL);p.setColor(col);p.setTextAlign(Paint.Align.CENTER);
  p.setTextSize(size);p.setTypeface(Typeface.create("sans-serif-medium",0));c.drawText(s,x,y,p);
 }
 static class Pulse extends Art {
  Pulse(Context c){super(c);}
  protected void onDraw(Canvas c){
   float x=getWidth()/2f,y=getHeight()/2f,r=Math.min(x,y)*.96f;
   p.setStyle(Paint.Style.FILL);p.setShader(new RadialGradient(x,y,r,0x45787aff,0x00132536,Shader.TileMode.CLAMP));c.drawCircle(x,y,r,p);
   for(int i=1;i<=4;i++){stroke(0x28573cba,dp);c.drawCircle(x,y,r*i/4,p);}
   for(int i=0;i<64;i++){
    c.save();c.rotate(360f*i/64,x,y);stroke(i%4==0?0xff9446fa:0xff348dff,1.5f*dp);
    c.drawLine(x,y-r,x,y-r+(i%4==0?7:3)*dp,p);c.restore();
   }
   Path line=new Path();line.moveTo(x-r*1.35f,y);line.lineTo(x-r*.41f,y);line.lineTo(x-r*.22f,y-r*.41f);line.lineTo(x+r*.05f,y+r*.46f);line.lineTo(x+r*.29f,y-r*.2f);line.lineTo(x+r*.43f,y);line.lineTo(x+r*1.35f,y);
   stroke(0x222361db,10*dp);c.drawPath(line,p);stroke(C[0],3*dp);
   p.setShader(new LinearGradient(x-r,0,x+r,0,C[0],C[1],Shader.TileMode.CLAMP));c.drawPath(line,p);
  }
 }
 static class Meter extends Art{
  final int series;double value=Double.NaN;
  Meter(Context c,int i){super(c);series=i;}
  void show(double v){value=v;invalidate();}
  protected void onDraw(Canvas c){
   float w=getWidth()/18f,h=getHeight();int count=Double.isNaN(value)?0:Math.max(1,Math.min(18,(int)Math.round((value+140)*18/75)));
   for(int j=0;j<18;j++){
    p.setStyle(Paint.Style.FILL);p.setColor(j<count?C[series]:0x2848548f);
    c.drawRoundRect(new RectF(j*w+dp,0,(j+1)*w-dp,h),dp*1.4f,dp*1.4f,p);
   }
  }
 }
 static class Plot extends Art{
  final List<Sample> data;int span=24,filter=-1;
  interface Listener{void review(Sample s);}
  Listener listener;int selected=-1;
  public boolean onTouchEvent(android.view.MotionEvent e){
   int n=Math.min(span,data.size());int action=e.getActionMasked();
   if(action==android.view.MotionEvent.ACTION_UP||action==android.view.MotionEvent.ACTION_CANCEL){
    getParent().requestDisallowInterceptTouchEvent(false);selected=-1;invalidate();if(listener!=null)listener.review(null);return true;
   }
   if(n==0)return false;
   if(action==0||action==2){
    getParent().requestDisallowInterceptTouchEvent(true);
    selected=Readout.nearest((e.getX()-34*dp)/Math.max(1,getWidth()-42*dp),n);
    if(listener!=null)listener.review(data.get(data.size()-n+selected));invalidate();
   }return true;
  }
  Plot(Context c,List<Sample> s){super(c);data=s;setContentDescription("قوة الإشارة • الأحدث يمينًا");}
  protected void onDraw(Canvas c){
   int start=Math.max(0,data.size()-span),n=data.size()-start;
   float lo=-125,hi=-75;
   for(int k=start;k<data.size();k++)for(double a:data.get(k).db)if(!Double.isNaN(a)){lo=Math.min(lo,(float)Math.floor(a/10)*10);hi=Math.max(hi,(float)Math.ceil(a/10)*10);}
   float left=34*dp,right=getWidth()-8*dp,top=10*dp,bot=getHeight()-10*dp;
   for(int j=0;j<=4;j++){
    float y=top+(bot-top)*j/4;
    stroke(0x387778a9,dp);c.drawLine(left,y,right,y,p);text(c,""+Math.round(hi-(hi-lo)*j/4),14*dp,y+3*dp,10*dp,DIM);
   }
   if(selected>=0&&selected<n){
    float x=right-(n-1-selected)*(right-left)/Math.max(1,n-1);
    stroke(0xba37355e,1.3f*dp);c.drawLine(x,top,x,bot,p);
   }
   for(int i=0;i<2;i++){
    if(filter>=0&&filter!=i)continue;float last=-1,prev=0;
    for(int k=0;k<n;k++){
     double v=data.get(start+k).db[i];if(Double.isNaN(v)){last=-1;continue;}
     float x=right-(n-1-k)*(right-left)/Math.max(1,n-1),y=top+(bot-top)*(hi-(float)v)/(hi-lo);
     if(last>=0){
      Path a=new Path();a.moveTo(last,prev);a.lineTo(x,y);a.lineTo(x,bot);a.lineTo(last,bot);a.close();
      p.setStyle(Paint.Style.FILL);p.setShader(new LinearGradient(0,y,0,bot+1,0x35000000|(C[i]&0xffffff),0x00000000,Shader.TileMode.CLAMP));c.drawPath(a,p);
      stroke(C[i],2.1f*dp);c.drawLine(last,prev,x,y,p);
     }
     if(k==n-1){stroke(0x38000000|(C[i]&0xffffff),15*dp);c.drawPoint(x,y,p);}if(k==selected){stroke(WHITE,12*dp);c.drawPoint(x,y,p);}stroke(C[i],k==n-1||k==selected?7*dp:2*dp);c.drawPoint(x,y,p);last=x;prev=y;
    }
   }
  }
 }
}
