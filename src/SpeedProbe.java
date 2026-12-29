package local.mc;
import java.io.*;
import java.net.*;
import java.util.Locale;
final class SpeedProbe{
 static final int SIZE=10*1024*1024;
 android.net.Network wifi; long budget=2L*SIZE;
 static final String[] SERVERS={"https://fsn1-speed.hetzner.com/100MB.bin","https://bom.proof.ovh.net/files/10Mb.dat","https://speedtest.tele2.net/10MB.zip"};
 interface Observer{void update(double mbps,long bytes);}
 interface Status{void change(String s);}
 volatile boolean cancelled;
 volatile HttpURLConnection connection;
 volatile String host="";
 long spent;boolean series;
 static double rate(long bytes,long ns){return bytes*8000d/Math.max(1,ns);}
 static double ceiling(double base,int pct){return base*Math.max(0,Math.min(100,pct))/100d;}
 void cancel(){
  cancelled=true;
  final HttpURLConnection active=connection;
  if(active!=null)new Thread(()->{
   try{active.disconnect();}catch(RuntimeException ignored){}
  },"stop-speed-test").start();
 }
 static String error(Exception e){
  if(e instanceof UnknownHostException)return "تعذّر العثور على الخادم (DNS)";
  if(e instanceof SocketTimeoutException)return "انتهت مهلة الخادم";
  if(e instanceof javax.net.ssl.SSLException)return "فشل الاتصال الآمن";
  if(e instanceof ConnectException)return "تعذّر الاتصال بالخادم";
  if(e instanceof ProtocolException)return e.getMessage();
  if(e instanceof EOFException)return "توقّف التنزيل مبكرًا";
  return "انقطع التنزيل";
 }
 double measure(String[] servers,double cap,Observer observer,Status status)throws Exception{
  if(cap==0)return 0;
  StringBuilder log=new StringBuilder();spent=0;series=true;
  for(int i=0;i<servers.length&&!cancelled;i++){
   URL u=new URL(servers[i]);host=u.getHost();
   status.change("‎"+(i+1)+" / "+servers.length+"   •   "+host);
   try{return run(u,cap,observer);}
   catch(IOException e){
    if(cancelled)throw new InterruptedIOException();
    if(log.length()>0)log.append("\n");
    log.append(host+" • "+error(e));
    if(spent>=budget-65536)break;
   }
  }
  throw new ProtocolException(log.toString());
 }
 double run(URL url,double cap,Observer observer)throws Exception{
  if(cap==0)return 0;
  if(!series)spent=0;
  long total=0,start=0,checkpoint=0,previous=0,finish=0;
  byte[] buf=new byte[32768];
  for(int pass=0;pass<2&&!cancelled;pass++){
   long limit=Math.min(SIZE,budget-spent);
   if(limit<65536)break;
   HttpURLConnection h=connection=(HttpURLConnection)(wifi==null?url.openConnection():wifi.openConnection(url,Proxy.NO_PROXY));
   try{
    if(cancelled)throw new InterruptedIOException();
    h.setUseCaches(false);h.setInstanceFollowRedirects(false);
    h.setRequestProperty("Accept-Encoding","identity");h.setRequestProperty("Cache-Control","no-cache");
    h.setRequestProperty("Range","bytes=0-"+(limit-1));
    h.setConnectTimeout(4500);h.setReadTimeout(5000);
    int code=h.getResponseCode();
    if(code!=200&&code!=206)throw new ProtocolException("HTTP "+code);
    String mime=h.getContentType();
    if(mime!=null&&mime.toLowerCase(Locale.US).matches(".*(html|json|xml|text/).*"))throw new ProtocolException("وصلت صفحة بدل ملف القياس");
    int size=h.getContentLength();
    if(size>=0&&size<65536)throw new EOFException();
    try(InputStream in=h.getInputStream()){
     if(start==0)checkpoint=start=System.nanoTime();
     int part=0;
     while(!cancelled&&part<limit){
      long now=System.nanoTime();
      if(now-start>=10000000000L&&total>0)break;
      int chunk=cap>0?(int)Math.min(buf.length,Math.max(1,cap*6250)):buf.length;
      int got=in.read(buf,0,(int)Math.min(chunk,limit-part));
      if(got<0){if(part<65536||size>0&&part<size)throw new EOFException();break;}
      spent+=got;total+=got;part+=got;
      if(cap>0){
       long due=start+(long)(total*8000d/cap);
       while(!cancelled&&due-System.nanoTime()>1000000)Thread.sleep(Math.min(50,Math.max(1,(due-System.nanoTime())/1000000)));
      }
      finish=now=System.nanoTime();
      if(now-checkpoint>=140000000L){observer.update(rate(total-previous,now-checkpoint),total);previous=total;checkpoint=now;}
      if(size>0&&part==size)break;
     }
    }
   }catch(IOException e){if(cancelled||total<262144||finish<=start)throw e;break;}
   finally{h.disconnect();connection=null;}
   if(finish-start>2500000000L)break;
  }
  if(cancelled||total==0||finish<=start)throw new InterruptedIOException();
  return rate(total,finish-start);
 }
}
