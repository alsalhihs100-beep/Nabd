package local.mc;
import android.database.*;
import android.database.sqlite.*;
import android.content.*;
import android.widget.*;
import android.app.AlertDialog;
import java.util.*;
import java.io.*;
import java.net.*;
import java.util.concurrent.*;
class Directory{
 Atlas a; Main m; TextView status; SQLiteDatabase db;
 ExecutorService worker=Executors.newSingleThreadExecutor();
 boolean loading;int count,revision;
 Directory(Atlas view,LinearLayout host){
  a=view;m=a.m;status=m.mid(host,"",13,m.sub);
  count=m.prefs.getInt("records",0);label(); if(count==0)load(null,null);
  LinearLayout row=m.line(host,3);
  m.flex(m.action(row,"استيراد ملف",false,v->{if(!loading)m.startActivityForResult(new Intent("android.intent.action.OPEN_DOCUMENT").addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),82);}),0);
  m.flex(m.action(row,"تحديث السعودية",true,v->download()),5);
  m.mid(host,"https://opencellid.org  •  CC BY-SA 4.0\nالبنفسجي خلايا مسجّلة • البرتقالي تطابق تقديري",11,m.sub);
 }
 void label(){status.setText(count>0?"السعودية  •  "+count+" خلية  •  مطابقة تلقائية":"نزّل خلايا السعودية مرة واحدة أو استورد ملف 420.csv.gz");}
 void download(){
  if(loading)return;
  EditText k=new EditText(m);k.setInputType(129);k.setSaveEnabled(false);k.setHint("OpenCellID API key");
  new AlertDialog.Builder(m).setTitle("خلايا السعودية").setMessage("أدخل مفتاح OpenCellID للتنزيل. لا يُحفظ المفتاح. يستبدل الملف الجديد السجلات القديمة بعد نجاح الاستيراد.").setView(k).setPositiveButton("تنزيل",(d,w)->{
   String key=k.getText().toString().trim();k.setText("");if(!key.isEmpty())load(null,key);
  }).setNegativeButton("إلغاء",null).show();
 }
 void open(){
  if(db==null)db=m.openOrCreateDatabase("ksa.db",0,null);
  db.execSQL("CREATE TABLE IF NOT EXISTS sites(r INTEGER,n INTEGER,t INTEGER,c INTEGER,y INTEGER,x INTEGER)");
 }
 void load(android.net.Uri file,String key){
  if(loading)return;
  loading=true;status.setText("جارٍ تجهيز قاعدة الخلايا…");
  worker.execute(()->{
   HttpURLConnection h=null;
   try{
    InputStream in;
    if(file==null&&key==null){
     // AAPT can transparently unpack gzip assets during packaging.
     try{in=m.getAssets().open("420.csv");}
     catch(java.io.FileNotFoundException missing){in=m.getAssets().open("420.csv.gz");}
    }else if(file==null){
     h=(HttpURLConnection)new URL("https://opencellid.org/ocid/downloads?type=mcc&file=420.csv.gz&token="+URLEncoder.encode(key,"UTF-8")).openConnection();
     h.setInstanceFollowRedirects(false);h.setConnectTimeout(12000);h.setReadTimeout(45000);
     if(h.getResponseCode()!=200)throw new IOException();in=h.getInputStream();
    }else in=m.getContentResolver().openInputStream(file);
    int rows=0;
    try(InputStream stream=in;BufferedReader br=Cells.open(stream)){
     open();db.beginTransaction();
     try{
      db.execSQL("DELETE FROM sites");
      SQLiteStatement insert=db.compileStatement("INSERT INTO sites VALUES(?,?,?,?,?,?)");
      try{
       String s;long chars=0;
       while((s=br.readLine())!=null){
        if((chars+=s.length())>180000000||s.length()>8192||Thread.currentThread().isInterrupted())throw new IOException();
        long[] vals=Cells.row(s);if(vals==null)continue;
        for(int i=0;i<6;i++)insert.bindLong(i+1,vals[i]);insert.executeInsert();
        if(++rows%25000==0){int v=rows;m.runOnUiThread(()->status.setText("جارٍ الفهرسة  •  "+v));}
       }
      }finally{insert.close();}
      if(rows==0||(file==null&&key==null&&rows!=9150))throw new IOException();
      db.execSQL("CREATE INDEX IF NOT EXISTS ident ON sites(r,n,c,t)");
      db.execSQL("CREATE INDEX IF NOT EXISTS region ON sites(y,x)");
      db.setTransactionSuccessful();
     }finally{db.endTransaction();}
    }
    int n=rows;m.runOnUiThread(()->{loading=false;count=n;m.prefs.edit().putInt("records",n).putBoolean("bundled81",true).apply();label();a.dots=new double[0];a.area="";if(a.running)a.clear();if(a.running&&!m.busy&&!m.paused)m.poll();});
   }catch(Exception e){m.runOnUiThread(()->{loading=false;status.setText("تعذّر الاستيراد • تحقّق من المفتاح أو اختر ملف السعودية CSV أو GZ");});}
   finally{if(h!=null)h.disconnect();}
  });
 }
 void match(){
  if(count==0||loading||!"420".equals(a.mcc)||!a.mnc.matches("[0-9]{1,3}"))return;
  int token=a.serial;String[] ids=a.ids.clone(),areas=a.areas.clone();String net=a.mnc;
  worker.execute(()->{
   try{
    open();
    for(int i=0;i<2;i++){
     long id=Geo.number(ids[i],true,i==0?268435456L:68719476736L);if(id<0)continue;
     long t=Geo.number(areas[i],false,16777216L);
     String sql="SELECT DISTINCT t,y,x FROM sites WHERE r="+(4+i)+" AND n=? AND c=?"+(t<0?"":" AND t="+t)+" LIMIT 2";
     try(Cursor c=db.rawQuery(sql,new String[]{net,""+id})){
      if(c.getCount()!=1||!c.moveToFirst())continue;
      double[] point={c.getLong(1)/1e6,c.getLong(2)/1e6};String name=i==0?"4G":"5G";
      m.runOnUiThread(()->{if(a.running&&a.serial==token){a.tower=point;a.result=name;a.describe();a.invalidate();}});return;
     }
    }
    m.runOnUiThread(()->{if(a.running&&a.serial==token)a.found.setText("لم تتطابق الخلية مع سجل واحد في الملف");});
   }catch(Exception e){m.runOnUiThread(()->{if(a.serial==token)a.found.setText("تعذّرت قراءة قاعدة الخلايا");});}
  });
 }
 void around(double x,double y,int z){
  if(loading||count==0||z<11)return;
  int k=++revision;double lon=(x-.5)*360,lat=Geo.lat(y),r=1200.0/(1<<z);
  worker.execute(()->{
   if(k!=revision)return;
   try{
    open();
    String sql="SELECT DISTINCT y,x FROM sites WHERE y BETWEEN "+(long)((lat-r)*1e6)+" AND "+(long)((lat+r)*1e6)+" AND x BETWEEN "+(long)((lon-r)*1e6)+" AND "+(long)((lon+r)*1e6)+" LIMIT 2500";
    try(Cursor c=db.rawQuery(sql,null)){
     double[] pts=new double[c.getCount()*2];int i=0;
     while(c.moveToNext()){pts[i++]=c.getLong(0)/1e6;pts[i++]=c.getLong(1)/1e6;}
     m.runOnUiThread(()->{if(k==revision){a.dots=pts;a.invalidate();}});
    }
   }catch(Exception ignored){}
  });
 }
 void close(){worker.execute(()->{if(db!=null)db.close();});worker.shutdown();}
}
