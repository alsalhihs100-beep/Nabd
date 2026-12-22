package local.mc;
import android.view.*;
import android.widget.*;
import android.graphics.*;
import android.net.*;
import java.util.Locale;
import java.util.concurrent.*;
import java.net.URL;
final class Speed{
 Main m;LinearLayout screen;
 TextView info,start,status,check; boolean checking;int ticket;
 Dial dial;double base=-1;SpeedProbe job;
 ExecutorService exec=Executors.newSingleThreadExecutor();
 Speed(Main context){
  m=context;screen=m.column();m.slot(m.root,screen,-2,0);screen.setVisibility(8);
  LinearLayout head=m.line(screen,4);
  m.flex(m.action(head,"رجوع",false,v->hide()),0);
  TextView title=m.title(head,"سرعة الشبكة");title.setLayoutParams(new LinearLayout.LayoutParams(0,-2,2));
  LinearLayout top=m.panel(screen);m.mid(top,"سرعة التنزيل   •   Wi-Fi",16,m.white);
  dial=new Dial();m.slot(top,dial,m.d(Math.min(230,Math.max(162,m.getResources().getConfiguration().screenHeightDp/4))),2);
  info=m.mid(top,"٣ خوادم  •  حتى 20 MiB من بيانات القياس",12,m.sub);
  start=m.action(top,"ابدأ القياس",true,v->{if(job!=null)cancel();else begin();});
  LinearLayout limit=m.panel(screen);
  m.title(limit,"حدّ التنزيل لجميع الأجهزة");
  status=m.mid(limit,"لم يفرض نبض أي حدّ على الشبكة",14,m.sub);
  check=m.action(limit,"فحص دعم الراوتر",false,v->inspect());
  m.mid(limit,"يقرأ أسماء الخيارات محليًا فقط، ولا يغيّر إعدادات الراوتر.",12,m.sub);
  refresh();
 }
 void resetCheck(){ticket++;checking=false;status.setText("لم يفرض نبض أي حدّ على الشبكة");refresh();}
 void inspect(){
  if(checking||job!=null)return;
  if(!m.active){status.setText("سجّل الدخول إلى الراوتر أولًا");return;}
  checking=true;int t=++ticket;Router router=m.router;
  status.setText("جارٍ قراءة قائمة الراوتر…");refresh();
  m.pool.execute(()->{
   String result=LimitMenu.read(router);
   m.runOnUiThread(()->{if(t!=ticket||m.dead||m.router!=router)return;
    checking=false;status.setText(result+"\nلم يُطبّق أي حدّ");refresh();});
  });
 }
 void show(){m.pages[3].setVisibility(8);screen.setVisibility(0);m.scroll.scrollTo(0,0);}
 void hide(){cancel();screen.setVisibility(8);if(m.page==3)m.pages[3].setVisibility(0);m.scroll.scrollTo(0,0);}
 void refresh(){
  check.setEnabled(!checking&&job==null);start.setEnabled(!checking);
  start.setText(job!=null?"إيقاف":base>0?"إعادة القياس":"ابدأ القياس");
 }
 void cancel(){if(job==null)return;job.cancel();job=null;dial.set(base);info.setText("توقّف القياس");refresh();}
 boolean wifi(){
  ConnectivityManager cm=(ConnectivityManager)m.getSystemService("connectivity");
  NetworkInfo n=cm.getActiveNetworkInfo();return n!=null&&n.isConnected()&&n.getType()==ConnectivityManager.TYPE_WIFI;
 }
 void begin(){
  if(job!=null)return;
  if(!wifi()){info.setText("اتصل بواي فاي الراوتر أولًا");return;}
  final double cap=-1;

  final SpeedProbe test=job=new SpeedProbe();dial.set(-1);info.setText("جارٍ الاتصال بخادم القياس…");refresh();
  exec.execute(()->{
   try{
    double avg=test.measure(SpeedProbe.SERVERS,cap,(n,bytes)->{
     if(!wifi()){test.cancel();return;}
     m.runOnUiThread(()->{if(job==test){dial.set(n);info.setText(String.format(Locale.US,"‎%.1f MiB   •   %s",bytes/1048576d,test.host));}});
    },status->m.runOnUiThread(()->{if(job==test)info.setText(status);}));
    if(test.cancelled||!wifi())throw new java.io.IOException();
    m.runOnUiThread(()->{if(job!=test)return;job=null;base=avg;dial.set(avg);info.setText("متوسط التنزيل   •   "+test.host);refresh();});
   }catch(Exception e){m.runOnUiThread(()->{if(job!=test)return;job=null;dial.set(-1);info.setText(test.cancelled||!wifi()?"انقطع اتصال واي فاي":SpeedProbe.error(e));refresh();});}
  });
 }
 final class Dial extends View{
  Paint p=new Paint(3);float shown=0,target=0;double speed=-1;
  Dial(){super(m);}
  void set(double n){speed=n;target=(float)Math.min(1,Math.log10(1+Math.max(0,n))/Math.log10(1001));setContentDescription(n<0?"بانتظار القياس":Sample.num(n)+" Mbps");invalidate();}
  protected void onDraw(Canvas c){
   float d=getResources().getDisplayMetrics().density,r=Math.min(getWidth()*.423f,getHeight()*.54f);
   c.save();c.translate(getWidth()/2,getHeight()*.603f);
   shown+=(target-shown)*.19f;if(Math.abs(target-shown)>.001)postInvalidateDelayed(16);
   RectF bounds=new RectF(-r,-r,r,r);p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);
   p.setColor(0xff283259);p.setStrokeWidth(9*d);c.drawArc(bounds,145,250,false,p);
   p.setShader(new LinearGradient(-r,0,r,0,new int[]{0xff56fbef,0xff328aff,0xffd68aff},null,Shader.TileMode.CLAMP));
   c.drawArc(bounds,145,250*shown,false,p);p.setShader(null);
   for(int i=0;i<=50;i++){c.save();c.rotate(145+i*5);p.setStrokeWidth(d);p.setColor(i<=shown*50?m.mint:0xff50658f);c.drawLine(r-10*d,0,r-(i%5==0?19:14)*d,0,p);c.restore();}
   c.save();c.rotate(145+250*shown);p.setColor(Color.WHITE);p.setStyle(Paint.Style.FILL);c.drawCircle(r,0,3*d,p);c.restore();
   p.setTextAlign(Paint.Align.CENTER);p.setTypeface(Typeface.DEFAULT_BOLD);p.setTextSize(.39f*r);
   String text=speed<0?"—":Sample.num(speed);if(p.measureText(text)>1.42*r)p.setTextSize(p.getTextSize()*1.42f*r/p.measureText(text));
   c.drawText(text,0,.04f*r,p);p.setTextSize(14*d);p.setColor(m.mint);c.drawText("Mbps",0,.31f*r,p);
   p.setColor(m.sub);p.setTextSize(11*d);c.drawText("0",-.68f*r,r*.67f,p);c.drawText("1000+",.68f*r,r*.67f,p);c.restore();
  }
 }
}
