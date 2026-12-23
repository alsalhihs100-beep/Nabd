package local.mc;
import android.location.*;
import android.view.*;
import android.widget.*;
import android.graphics.*;
import android.app.AlertDialog;
import android.os.*;
import java.util.*;
import java.util.concurrent.*;
import java.io.*;
import java.net.*;
import org.json.JSONObject;
final class Atlas extends View implements LocationListener{
 Directory directory;double[] dots=new double[0];String area="";
 Main m;LocationManager lm;Location phone;double[] tower;
 TextView gps,cell,found;boolean follow=true,running;
 String identity="",mcc="",mnc="",result="";
 String[] ids={"",""},areas={"",""};
 double x=.625,y=Geo.y(24);int z=5,serial;float dp,px,py;
 ExecutorService io=Executors.newFixedThreadPool(3);
 android.util.LruCache<String,Bitmap> tiles=new android.util.LruCache<>(42);
 Set<String> pending=new HashSet<>();
 HashMap<String,Long> retry=new HashMap<>();
 Paint p=new Paint(3);
 Atlas(Main a,LinearLayout host){
  super(a);m=a;dp=getResources().getDisplayMetrics().density;lm=(LocationManager)a.getSystemService("location");
  box=m.panel(host);box.setPadding(m.d(7),m.d(6),m.d(7),m.d(6));
  gps=m.mid(box,"موقع الجوال",14,m.mint);
  m.slot(box,this,m.d(Math.max(216,Math.min(470,getResources().getConfiguration().screenHeightDp-400))),3);
  m.mid(box,"© OpenStreetMap contributors  •  ODbL",11,m.sub);
  LinearLayout row=m.line(box,3);
  m.flex(m.action(row,"−",false,v->zoom(-1)),0);m.flex(m.action(row,"+",false,v->zoom(1)),4);
  m.flex(m.action(row,"موقعي",false,v->{follow=true;if(phone!=null)center(phone.getLatitude(),phone.getLongitude(),16);else start(true);}),4);
  m.flex(m.action(row,"الخلية",false,v->{if(tower!=null){follow=false;center(tower[0],tower[1],16);}else lookup();}),4);
  cell=m.mid(host,"",13,m.sub);found=m.mid(host,"",14,m.violet);
  directory=new Directory(this,host);
  m.action(host,"بحث يدوي عبر OpenCellID",false,v->lookup());
  setContentDescription("خريطة قابلة للسحب • الأزرق للجوال والبرتقالي للخلية المقدّرة");
 }
 LinearLayout box;boolean compact;
 void mount(boolean small){
  if(small&&!compact&&phone!=null){follow=true;center(phone.getLatitude(),phone.getLongitude(),16);}
  compact=small;LinearLayout target=small?m.mapHost:box;
  if(getParent()!=target){
   ((ViewGroup)getParent()).removeView(this);
   int h=getResources().getConfiguration().screenHeightDp;
   int size=small?Math.max(145,Math.min(350,(int)(h*.31))):Math.max(216,Math.min(470,h-400));
   target.addView(this,small?0:1,new LinearLayout.LayoutParams(-1,m.d(size)));
  }
  invalidate();
 }
 void center(double a,double b,int zoom){x=.5+b/360;y=Geo.y(a);z=zoom;invalidate();}
 void zoom(int n){z=Math.min(19,Math.max(3,z+n));invalidate();}
 void start(boolean ask){
  if(!m.visible||(m.page!=2&&m.page!=0))return;
  if(!running){running=true;clear();cell.setText(m.paused?"استأنف تحديث الشبكة":"قراءة هوية الخلية…");if(!compact&&!m.busy&&!m.paused&&m.foreground)m.poll();}
  invalidate();
  boolean fine=m.checkCallingOrSelfPermission("android.permission.ACCESS_FINE_LOCATION")==0;
  if(!fine&&m.checkCallingOrSelfPermission("android.permission.ACCESS_COARSE_LOCATION")!=0){
   gps.setText("اضغط موقعي للسماح بتحديد موقع الجوال");
   if(ask)try{android.app.Activity.class.getMethod("requestPermissions",String[].class,int.class).invoke(m,new String[]{"android.permission.ACCESS_FINE_LOCATION","android.permission.ACCESS_COARSE_LOCATION"},71);}catch(Exception e){gps.setText("فعّل إذن الموقع من إعدادات التطبيق");}
   return;
  }
  boolean ok=false;
  for(String s:new String[]{"network","gps"})try{
   if((fine||s.equals("network"))&&lm.isProviderEnabled(s)){lm.requestLocationUpdates(s,2500,0,this);ok=true;}
  }catch(Exception ignored){}
  if(phone==null)gps.setText(ok?"جارٍ تحديد موقع الجوال…":"فعّل خدمات الموقع والدقة العالية");
 }
 void clear(){serial++;identity="";tower=null;result="";cell.setText("هوية الخلية غير متاحة");found.setText("لا يوجد موقع مؤكّد للبرج");invalidate();}
 void stop(){removeCallbacks(expire);running=false;try{lm.removeUpdates(this);}catch(Exception e){}phone=null;clear();}
 void reset(){stop();follow=true;center(24,45,5);}
 void close(){stop();directory.close();io.shutdownNow();}
 public void onProviderEnabled(String s){if(running)start(false);}
 public void onProviderDisabled(String s){phone=null;gps.setText("بانتظار موقع جديد");invalidate();}
 public void onStatusChanged(String s,int t,Bundle b){}
 public void onLocationChanged(Location l){
  if(!running||!l.hasAccuracy()||System.currentTimeMillis()-l.getTime()>30000L)return;
  if(phone!=null&&l.getAccuracy()>phone.getAccuracy()&&l.getTime()-phone.getTime()<15000L)return;
  boolean first=phone==null;phone=l;
  gps.setText("● الجوال   "+String.format(Locale.US,"‎%.5f, %.5f",l.getLatitude(),l.getLongitude())+"   ±"+(int)Math.ceil(l.getAccuracy())+" م");
  if(follow)center(l.getLatitude(),l.getLongitude(),first?(l.getAccuracy()>500?12:16):z);
  describe();invalidate();removeCallbacks(expire);postDelayed(expire,30000);
 }
 Runnable expire=()->{if(running){phone=null;gps.setText("بانتظار موقع جديد");describe();invalidate();}};
 void describe(){
  if(tower==null)return;
  String t="تقدير "+result+" • OpenCellID";
  if(phone!=null){float[] dist=new float[1];Location.distanceBetween(phone.getLatitude(),phone.getLongitude(),tower[0],tower[1],dist);t+=" • نحو "+Math.round(dist[0])+" م من الجوال";}
  found.setText(t);
 }
 void read(JSONObject j,Sample s){
  if(!running)return;
  mcc=Sample.val(j,"rmcc");mnc=Sample.val(j,"rmnc");
  ids[0]=s.present[0]&&!s.inferred?Sample.val(j,"cell_id"):"";ids[1]=s.present[1]&&!s.inferred?Sample.val(j,"nr5g_cell_id"):"";
  areas[0]=Sample.val(j,"lte_tac");if(areas[0].isEmpty())areas[0]=Sample.val(j,"tac");areas[1]=Sample.val(j,"nr5g_tac");
  String key=mcc+"/"+mnc+Arrays.toString(ids)+Arrays.toString(areas)+Arrays.toString(s.pci)+s.mode;
  if(!key.equals(identity)){clear();identity=key;directory.match();}
  cell.setText((ids[0].isEmpty()&&ids[1].isEmpty())?"الراوتر لم يرسل معرّف خلية صالحًا":"‎"+(ids[0].isEmpty()?"":"4G · "+ids[0])+(ids[1].isEmpty()?"":"    5G · "+ids[1]));
 }
 void lookup(){
  if(identity.isEmpty()||ids[0].isEmpty()&&ids[1].isEmpty()){m.toast("يلزم معرّف الخلية الكامل من الراوتر");return;}
  if(!ids[0].isEmpty()&&!ids[1].isEmpty())new AlertDialog.Builder(m).setItems(new String[]{"4G LTE","5G NR"},(d,i)->query(i)).show();else query(ids[0].isEmpty()?1:0);
 }
 EditText input(LinearLayout b,String label,String val){EditText e=new EditText(m);e.setHint(label);e.setText(val);e.setSingleLine();e.setTextColor(m.white);e.setHintTextColor(m.sub);m.slot(b,e,-2,0);return e;}
 void query(int i){
  String raw=ids[i],radio=i==0?"LTE":"NR";int token=serial;
  if(raw.isEmpty())return;
  LinearLayout b=m.column();b.setPadding(m.d(16),0,m.d(16),0);b.setBackgroundColor(0xfff9faff);
  m.mid(b,"إرسال هوية الخلية فقط مع مفتاحك إلى OpenCellID. النتيجة تقديرية. تحقّق من صيغة الأرقام.",13,m.white);
  EditText net=input(b,"MCC/MNC",mcc+"/"+mnc),area=input(b,"TAC",areas[i]);
  CheckBox hex=new CheckBox(m);hex.setText("TAC بنظام 16");hex.setTextColor(m.white);b.addView(hex);
  CheckBox base=new CheckBox(m);base.setText(radio+"  "+raw+"  بنظام 16");base.setTextColor(m.white);base.setChecked(true);b.addView(base);
  EditText secret=input(b,"مفتاح OpenCellID","");secret.setInputType(129);secret.setSaveEnabled(false);
  ScrollView sc=new ScrollView(m);sc.addView(b);
  AlertDialog dialog=new AlertDialog.Builder(m).setView(sc).setPositiveButton("بحث",null).setNegativeButton("رجوع",null).show();
  dialog.getButton(-1).setOnClickListener(v->{
   if(token!=serial){dialog.dismiss();m.toast("تغيّرت الخلية، أعد البحث");return;}
   String pl=net.getText().toString().trim(),key=secret.getText().toString().trim();
   long id=Geo.number(raw,base.isChecked(),i==0?268435456L:68719476736L),ac=Geo.number(area.getText().toString().trim(),hex.isChecked(),i==0?65535:16777215);
   if(!pl.matches("[0-9]{3}/[0-9]{1,3}")||id<0||ac<0||key.isEmpty()){m.toast("تحقق من رمز الشبكة والمنطقة والمفتاح ومعرّف الخلية");return;}
   int c=Integer.parseInt(pl.substring(0,3)),n=Integer.parseInt(pl.substring(4));
   secret.setText("");dialog.dismiss();tower=null;invalidate();found.setText("جارٍ مطابقة الخلية…");int request=++serial;
   io.execute(()->{
    try{
     byte[] data=fetch("https://opencellid.org/cell/get?format=json&radio="+radio+"&mcc="+c+"&mnc="+n+"&lac="+ac+"&cellid="+id+"&key="+URLEncoder.encode(key,"UTF-8"));
     double[] point=Geo.match(new JSONObject(new String(data,"UTF-8")),radio,c,n,ac,id);
     post(()->{if(request==serial&&running){tower=point;result=radio;follow=false;center(point[0],point[1],15);describe();}});
    }catch(Exception ex){post(()->{if(request==serial)found.setText("تعذّر التحقق من الخلية أو المفتاح");});}
   });
  });
 }
 byte[] fetch(String url)throws Exception{
  HttpURLConnection h=(HttpURLConnection)new URL(url).openConnection();h.setInstanceFollowRedirects(false);h.setConnectTimeout(6000);h.setReadTimeout(8000);h.setRequestProperty("User-Agent","NabdMC801A/8.0 (Android app.mc801a.signalmonitor)");
  try{if(h.getResponseCode()!=200)throw new IOException();try(InputStream in=h.getInputStream()){ByteArrayOutputStream b=new ByteArrayOutputStream();byte[] a=new byte[8192];int n;while((n=in.read(a))>0){if(b.size()+n>900000)throw new IOException();b.write(a,0,n);}return b.toByteArray();}}finally{h.disconnect();}
 }
 void tile(String name){
  if(pending.size()>=6||pending.contains(name)||retry.containsKey(name)&&retry.get(name)>System.currentTimeMillis())return;
  pending.add(name);
  io.execute(()->{
   Bitmap bitmap=null;
   try{
    File dir=new File(m.getCacheDir(),"osm");dir.mkdirs();File f=new File(dir,name.replace('/','_'));
    if(f.exists()&&System.currentTimeMillis()-f.lastModified()<604800000L)bitmap=BitmapFactory.decodeFile(f.getPath());
    if(bitmap==null){
     byte[] data=fetch("https://tile.openstreetmap.org/"+name+".png");
     bitmap=BitmapFactory.decodeByteArray(data,0,data.length);
     if(bitmap!=null)try(FileOutputStream out=new FileOutputStream(f)){out.write(data);}
     File[] files=dir.listFiles();if(files!=null&&files.length>380){Arrays.sort(files,(a,b)->Long.compare(a.lastModified(),b.lastModified()));for(int k=0;k<files.length-340;k++)files[k].delete();}
    }
   }catch(Exception e){}
   Bitmap done=bitmap;
   post(()->{pending.remove(name);if(done!=null)tiles.put(name,done);else{retry.put(name,System.currentTimeMillis()+60000);postInvalidateDelayed(61000);}invalidate();});
  });
 }
 float side(){return dp*256;}
 public boolean onTouchEvent(MotionEvent e){
  float a=e.getX(),b=e.getY();int t=e.getActionMasked();
  if(compact){
   if(t==0){px=a;py=b;}
   if(t==1&&Math.hypot(px-a,py-b)<12*dp)post(()->{if(m.visible&&m.page==0&&!m.writing&&m.opened==null)m.go(2);});
   return true;
  }
  if(t==0)getParent().requestDisallowInterceptTouchEvent(true);
  if(t==2){double w=side()*(1<<z);x=(x+(px-a)/w+1)%1;y=Math.min(1,Math.max(0,y+(py-b)/w));follow=false;invalidate();}
  if(t==1||t==3)getParent().requestDisallowInterceptTouchEvent(false);
  px=a;py=b;return true;
 }
 void pin(Canvas c,double lat,double lon,int color,float accuracy){
  double w=side()*(1<<z),dx=.5+lon/360-x;
  float a=(float)((dx-Math.rint(dx))*w+getWidth()/2),b=(float)((Geo.y(lat)-y)*w+getHeight()/2);
  if(accuracy>0){p.setColor(0x351581ff);c.drawCircle(a,b,(float)(accuracy*w/(40075017*Math.cos(Math.toRadians(lat)))),p);}
  if(color==0xffef6800){
   c.save();c.translate(a,b);c.scale(dp,dp);
   p.setColor(0x4aff9000);c.drawCircle(0,0,21,p);p.setColor(Color.WHITE);c.drawCircle(0,0,15,p);
   p.setColor(color);c.drawCircle(0,0,14,p);p.setColor(Color.WHITE);p.setStrokeWidth(1.7f);p.setStyle(Paint.Style.STROKE);
   c.drawLine(0,-4,-4,8,p);c.drawLine(0,-4,4,8,p);c.drawLine(-3,4,3,4,p);
   for(int i=5;i<10;i+=4){RectF arc=new RectF(-i,-i-3,i,i-3);c.drawArc(arc,-35,70,false,p);c.drawArc(arc,145,70,false,p);}
   p.setStyle(Paint.Style.FILL);c.drawCircle(0,-3,2,p);c.restore();return;
  }
  p.setColor(0x482174ff);c.drawCircle(a,b,24*dp,p);
  p.setColor(Color.WHITE);c.drawCircle(a,b,10*dp,p);p.setColor(color);c.drawCircle(a,b,7*dp,p);
 }
 final Paint night=new Paint(3);
 { night.setColorFilter(new ColorMatrixColorFilter(new float[]{-.42f,-.16f,-.18f,0,200, -.20f,-.47f,-.08f,0,208, -.12f,-.25f,-.35f,0,224,0,0,0,1,0})); }
 void caption(Canvas c,String text,float cx,float y,int col,float size){
  p.setTextAlign(Paint.Align.CENTER);p.setTextSize(size*dp);
  float w=p.measureText(text)/2+8*dp;
  cx=Math.min(getWidth()-w,Math.max(w,cx));p.setColor(0xe40b112e);
  c.drawRoundRect(new RectF(cx-w,y-(size+3)*dp,cx+w,y+6*dp),11*dp,11*dp,p);
  p.setColor(col);c.drawText(text,cx,y,p);
 }
 protected void onDraw(Canvas c){
  c.drawColor(0xff1c3044);if(!running)return;
  if(compact&&phone!=null&&tower!=null&&follow){
   double dx=Math.abs(phone.getLongitude()-tower[1])/360,dy=Math.abs(Geo.y(phone.getLatitude())-Geo.y(tower[0]));
   x=.5+(phone.getLongitude()+tower[1])/720;y=(Geo.y(phone.getLatitude())+Geo.y(tower[0]))/2;
   z=16;while(z>3&&(dx*side()*(1<<z)>getWidth()*.7||dy*side()*(1<<z)>getHeight()*.45))z--;
  }
  int n=1<<z;float s=side();double left=x*n-getWidth()/2.0/s,top=y*n-getHeight()/2.0/s;
  boolean any=false;
  for(int i=(int)Math.floor(left);i<left+getWidth()/s;i++)for(int j=Math.max(0,(int)Math.floor(top));j<top+getHeight()/s&&j<n;j++){
   String key=z+"/"+((i+n)%n)+"/"+j;Bitmap bm=tiles.get(key);
   if(bm==null){tile(key);continue;}
   float a=(float)((i-left)*s),b=(float)((j-top)*s);c.drawBitmap(bm,null,new RectF(a,b,a+s+.5f,b+s+.5f),night);any=true;
  }
  if(!any){p.setColor(Color.WHITE);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(14*dp);c.drawText(retry.isEmpty()?"تحميل الخريطة…":"تعذّر تحميل الخريطة • تحقق من الإنترنت",getWidth()/2,32*dp,p);}
  if(z>=11&&directory.count>0){
   String region=z+":"+(int)(x*n)+":"+(int)(y*n);
   if(!region.equals(area)&&!directory.loading){area=region;directory.around(x,y,z);}
   for(int i=0;i<dots.length;i+=2){
    float u=(float)((.5+dots[i+1]/360-x)*n*s+getWidth()/2),v=(float)((Geo.y(dots[i])-y)*n*s+getHeight()/2);
    if(u<0||v<0||u>getWidth()||v>getHeight())continue;
    p.setColor(Color.WHITE);c.drawCircle(u,v,4*dp,p);p.setColor(0xff753de0);c.drawCircle(u,v,3*dp,p);
   }
  }
  if(tower!=null&&phone!=null){
   float ax=(float)((.5+phone.getLongitude()/360-x)*s*n+getWidth()/2),ay=(float)((Geo.y(phone.getLatitude())-y)*s*n+getHeight()/2);
   float bx=(float)((.5+tower[1]/360-x)*s*n+getWidth()/2),by=(float)((Geo.y(tower[0])-y)*s*n+getHeight()/2);
   p.setColor(0xff6defff);
   for(int i=1;i<50;i++){float t=i/50f;c.drawCircle(ax+(bx-ax)*t,ay+(by-ay)*t-60*dp*t*(1-t),1.55f*dp,p);}
   if(bx>0&&bx<getWidth()&&by>0&&by<getHeight())caption(c,"تقديري",bx,by>42*dp?by-24*dp:by+34*dp,0xffffbe78,12);
  }
  if(phone!=null)pin(c,phone.getLatitude(),phone.getLongitude(),0xff126bef,phone.getAccuracy());
  if(tower!=null)pin(c,tower[0],tower[1],0xffef6800,0);
  if(compact){
   String msg=phone==null?"اضغط لتحديد موقعك":tower==null?"موقع الجوال  •  موقع البرج غير مؤكّد":"موقع الخلية تقديري";
   caption(c,msg,getWidth()/2,getHeight()-28*dp,0xffceefff,12);
   caption(c,"© OpenStreetMap contributors",getWidth()/2,getHeight()-6*dp,0xffd3d9ff,10);
  }
 }
}
