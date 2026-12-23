package local.mc;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.view.*;
import android.widget.*;
import android.graphics.*;
import android.net.*;
import android.text.*;
import java.util.*;
import java.util.concurrent.*;
import java.net.URL;
final class Speed{
 Main m;LinearLayout screen,appList,netControls;
 TextView info,start,status,addAppBtn,unblockAllBtn,netStatus,netCheckBtn,netDisableBtn;
 boolean netChecking,netApplying;int netTicket;
 RouterFilter.State netState;
 final LinkedHashSet<String> watchedApps=new LinkedHashSet<>();
 final LinkedHashSet<String> blockedApps=new LinkedHashSet<>();
 Dial dial;double base=-1;SpeedProbe job;
 ExecutorService exec=Executors.newSingleThreadExecutor();
 Speed(Main context){
  m=context;screen=m.column();m.slot(m.root,screen,-2,0);screen.setVisibility(8);
  loadSavedApps();
  AppBlockVpnService.listener=()->m.runOnUiThread(()->{if(!m.dead)syncFromVpn();});
  LinearLayout head=m.line(screen,4);
  m.flex(m.action(head,"رجوع",false,v->hide()),0);
  TextView title=m.title(head,"سرعة الشبكة");title.setLayoutParams(new LinearLayout.LayoutParams(0,-2,2));
  LinearLayout top=m.panel(screen);m.mid(top,"سرعة التنزيل   •   Wi-Fi",16,m.white);
  dial=new Dial();m.slot(top,dial,m.d(Math.min(230,Math.max(162,m.getResources().getConfiguration().screenHeightDp/4))),2);
  info=m.mid(top,"٣ خوادم  •  حتى 20 MiB من بيانات القياس",12,m.sub);
  start=m.action(top,"ابدأ القياس",true,v->{if(job!=null)cancel();else begin();});
  LinearLayout block=m.panel(screen);
  m.title(block,"تقييد التطبيقات (هذا الهاتف)");
  status=m.mid(block,"لم يُحجب أي تطبيق عن الإنترنت",14,m.sub);
  appList=m.column();m.slot(block,appList,-2,6);
  addAppBtn=m.action(block,"إضافة تطبيق",true,v->pickApp());
  unblockAllBtn=m.action(block,"فك الحجب عن الكل",false,v->unblockAll());
  m.mid(block,"يقطع الإنترنت عن التطبيقات المحجوبة على هذا الهاتف فقط عبر VPN محلي.",12,m.sub);
  LinearLayout net=m.panel(screen);
  m.title(net,"حجب شامل لكل الشبكة (الراوتر)");
  netStatus=m.mid(net,"افحص دعم الراوتر لحجب التطبيقات والمواقع على جميع الأجهزة.",14,m.sub);
  netControls=m.column();netControls.setVisibility(8);m.slot(net,netControls,-2,6);
  LinearLayout netRow=m.line(netControls,6);
  m.flex(m.action(netRow,"حجب تيك توك",true,v->applyNet("tiktok.com,tiktokv.com,byteoversea.com,musical.ly")),0);
  m.flex(m.action(netRow,"حجب يوتيوب",false,v->applyNet("youtube.com,youtu.be,googlevideo.com")),3);
  netDisableBtn=m.action(netControls,"إلغاء الحجب الشبكي",false,v->disableNet());
  netCheckBtn=m.action(net,"فحص دعم الراوتر للحجب الشبكي",false,v->inspectNet());
  renderApps();
  refresh();
 }
 void loadSavedApps(){
  Set<String> w=m.prefs.getStringSet("watched_apps",null);
  Set<String> b=m.prefs.getStringSet("blocked_apps",null);
  if(w!=null)watchedApps.addAll(w);
  if(b!=null){blockedApps.addAll(b);watchedApps.addAll(b);}
 }
 void saveApps(){
  m.prefs.edit()
   .putStringSet("watched_apps",new HashSet<>(watchedApps))
   .putStringSet("blocked_apps",new HashSet<>(blockedApps))
   .apply();
 }
 void syncFromVpn(){
  if(!AppBlockVpnService.running&&!AppBlockVpnService.lastError.isEmpty()){
   blockedApps.clear();saveApps();
   m.toast(AppBlockVpnService.lastError);
  }
  renderApps();refresh();
 }
 void resetCheck(){netTicket++;netChecking=false;netApplying=false;netState=null;netControls.setVisibility(8);netStatus.setText("افحص دعم الراوتر لحجب التطبيقات والمواقع على جميع الأجهزة.");renderApps();refresh();}
 void inspectNet(){
  if(netChecking||netApplying)return;
  if(!m.active){netStatus.setText("سجّل الدخول إلى الراوتر أولًا");return;}
  netChecking=true;int t=++netTicket;Router router=m.router;
  netStatus.setText("جارٍ فحص دعم الراوتر للحجب الشبكي…");netCheckBtn.setEnabled(false);
  m.pool.execute(()->{
   RouterFilter.State res=RouterFilter.read(router);
   m.runOnUiThread(()->{if(t!=netTicket||m.dead||m.router!=router)return;
    netChecking=false;netCheckBtn.setEnabled(true);netState=res;
    netControls.setVisibility(res.supported?0:8);
    netStatus.setText(res.supported?(res.enabled?"الحجب الشبكي مفعّل على الراوتر":"الراوتر يدعم الحجب الشبكي لجميع الأجهزة"):res.note);
   });
  });
 }
 void applyNet(String domains){
  if(netChecking||netApplying||netState==null||!netState.supported)return;
  netApplying=true;int t=++netTicket;Router router=m.router;RouterFilter.State before=netState;
  netStatus.setText("جارٍ تطبيق الحجب على الراوتر…");
  m.pool.execute(()->{
   String msg;
   try{msg=RouterFilter.applyDomains(router,before,true,domains);}
   catch(Exception e){msg=router.reason(e);}
   RouterFilter.State after=RouterFilter.read(router);
   final String finalMsg=msg;
   m.runOnUiThread(()->{if(t!=netTicket||m.dead||m.router!=router)return;
    netApplying=false;netState=after;netControls.setVisibility(after.supported?0:8);netStatus.setText(finalMsg);
   });
  });
 }
 void disableNet(){
  if(netChecking||netApplying||netState==null||!netState.supported)return;
  netApplying=true;int t=++netTicket;Router router=m.router;RouterFilter.State before=netState;
  netStatus.setText("جارٍ إلغاء الحجب الشبكي…");
  m.pool.execute(()->{
   String msg;
   try{msg=RouterFilter.applyDomains(router,before,false,"");}
   catch(Exception e){msg=router.reason(e);}
   RouterFilter.State after=RouterFilter.read(router);
   final String finalMsg=msg;
   m.runOnUiThread(()->{if(t!=netTicket||m.dead||m.router!=router)return;
    netApplying=false;netState=after;netControls.setVisibility(after.supported?0:8);netStatus.setText(finalMsg);
   });
  });
 }
 void renderApps(){
  appList.removeAllViews();
  PackageManager pm=m.getPackageManager();
  if(watchedApps.isEmpty()){
   TextView empty=m.mid(appList,"اضغط «إضافة تطبيق» لاختيار التطبيقات مثل تيك توك أو يوتيوب.",13,m.sub);
   empty.setPadding(0,m.d(4),0,m.d(4));
  }else{
   for(final String pkg:new ArrayList<>(watchedApps)){
    ApplicationInfo ai;
    try{ai=pm.getApplicationInfo(pkg,0);}
    catch(PackageManager.NameNotFoundException e){watchedApps.remove(pkg);blockedApps.remove(pkg);saveApps();continue;}
    final boolean blocked=blockedApps.contains(pkg);
    LinearLayout row=m.line(appList,6);
    row.setPadding(m.d(8),m.d(6),m.d(8),m.d(6));
    row.setBackground(m.glass(Glass.KEY,0,14));
    ImageView icon=new ImageView(m);
    icon.setImageDrawable(pm.getApplicationIcon(ai));
    LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(m.d(28),m.d(28));
    ip.rightMargin=m.d(8);
    row.addView(icon,ip);
    TextView name=m.txt(row,pm.getApplicationLabel(ai).toString(),15,m.white,Gravity.RIGHT);
    m.flex(name,4);
    TextView toggle=m.action(row,blocked?"فك الحجب":"حجب",blocked,v->toggleApp(pkg));
    LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(m.d(92),m.d(40));
    tp.leftMargin=m.d(6);
    toggle.setLayoutParams(tp);toggle.setMinHeight(m.d(40));toggle.setTextSize(13);
    TextView del=m.action(row,"×",false,v->removeApp(pkg));
    LinearLayout.LayoutParams dp=new LinearLayout.LayoutParams(m.d(38),m.d(40));
    del.setLayoutParams(dp);del.setMinHeight(m.d(40));del.setTextSize(16);
   }
  }
  if(!AppBlockVpnService.lastError.isEmpty()&&blockedApps.isEmpty()){
   status.setText(AppBlockVpnService.lastError);
   status.setTextColor(m.hot);
  }else if(blockedApps.isEmpty()){
   status.setText("لم يُحجب أي تطبيق عن الإنترنت");
   status.setTextColor(m.sub);
  }else if(AppBlockVpnService.running){
   status.setText("محجوب عن الإنترنت: "+blockedApps.size()+" تطبيق • نشط");
   status.setTextColor(m.mint);
  }else{
   status.setText("محدد للحجب: "+blockedApps.size()+" تطبيق (جارٍ التفعيل…)");
   status.setTextColor(m.sub);
  }
  unblockAllBtn.setVisibility(blockedApps.isEmpty()?8:0);
 }
 void toggleApp(String pkg){
  if(blockedApps.contains(pkg))blockedApps.remove(pkg);
  else blockedApps.add(pkg);
  saveApps();
  applyVpn();
  renderApps();refresh();
 }
 void removeApp(String pkg){
  boolean wasBlocked=blockedApps.remove(pkg);
  watchedApps.remove(pkg);
  saveApps();
  if(wasBlocked)applyVpn();
  renderApps();refresh();
 }
 void unblockAll(){
  if(blockedApps.isEmpty())return;
  blockedApps.clear();saveApps();
  applyVpn();
  renderApps();refresh();
 }
 void applyVpn(){
  if(blockedApps.isEmpty()){
   Intent stop=new Intent(m,AppBlockVpnService.class).setAction(AppBlockVpnService.ACTION_STOP);
   m.startService(stop);
   return;
  }
  Intent prep=VpnService.prepare(m);
  if(prep!=null){
   m.startActivityForResult(prep,902);
   return;
  }
  startVpnService();
 }
 void onVpnResult(boolean ok){
  if(ok&&!blockedApps.isEmpty()){
   startVpnService();
  }else if(!ok){
   blockedApps.clear();saveApps();
   m.toast("يلزم منح صلاحية الـ VPN لحجب التطبيقات");
  }
  renderApps();refresh();
 }
 void startVpnService(){
  Intent i=new Intent(m,AppBlockVpnService.class).setAction(AppBlockVpnService.ACTION_UPDATE);
  i.putStringArrayListExtra(AppBlockVpnService.EXTRA_APPS,new ArrayList<>(blockedApps));
  if(android.os.Build.VERSION.SDK_INT>=26)m.startForegroundService(i);
  else m.startService(i);
 }
 void pickApp(){
  final PackageManager pm=m.getPackageManager();
  Intent mainIntent=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
  List<ResolveInfo> resolved=pm.queryIntentActivities(mainIntent,0);
  final ArrayList<String> allPkgs=new ArrayList<>();
  final ArrayList<String> allNames=new ArrayList<>();
  HashSet<String> seen=new HashSet<>();
  seen.add(m.getPackageName());
  seen.addAll(watchedApps);
  ArrayList<ResolveInfo> sorted=new ArrayList<>(resolved);
  Collections.sort(sorted,(a,b)->a.loadLabel(pm).toString().compareToIgnoreCase(b.loadLabel(pm).toString()));
  for(ResolveInfo ri:sorted){
   String pkg=ri.activityInfo.packageName;
   if(seen.add(pkg)){
    allPkgs.add(pkg);
    allNames.add(ri.loadLabel(pm).toString());
   }
  }
  if(allPkgs.isEmpty()){m.toast("تمت إضافة جميع التطبيقات المتاحة");return;}
  LinearLayout box=m.column();box.setPadding(m.d(14),m.d(8),m.d(14),m.d(4));
  EditText search=new EditText(m);search.setHint("ابحث عن تطبيق (مثل TikTok)…");search.setSingleLine(true);
  box.addView(search);
  ListView lv=new ListView(m);
  final ArrayList<String> shownNames=new ArrayList<>(allNames);
  final ArrayList<String> shownPkgs=new ArrayList<>(allPkgs);
  final ArrayAdapter<String> adapter=new ArrayAdapter<>(m,android.R.layout.simple_list_item_1,shownNames);
  lv.setAdapter(adapter);
  box.addView(lv,new LinearLayout.LayoutParams(-1,m.d(320)));
  search.addTextChangedListener(new TextWatcher(){
   public void beforeTextChanged(CharSequence s,int st,int c,int a){}
   public void onTextChanged(CharSequence s,int st,int b,int c){
    String q=s.toString().trim().toLowerCase(Locale.US);
    shownNames.clear();shownPkgs.clear();
    for(int i=0;i<allNames.size();i++){
     if(q.isEmpty()||allNames.get(i).toLowerCase(Locale.US).contains(q)||allPkgs.get(i).toLowerCase(Locale.US).contains(q)){
      shownNames.add(allNames.get(i));shownPkgs.add(allPkgs.get(i));
     }
    }
    adapter.notifyDataSetChanged();
   }
   public void afterTextChanged(Editable s){}
  });
  final AlertDialog dlg=new AlertDialog.Builder(m).setTitle("اختر تطبيقاً").setView(box).setNegativeButton("إغلاق",null).create();
  lv.setOnItemClickListener((p,v,pos,id)->{
   String pkg=shownPkgs.get(pos);
   watchedApps.add(pkg);saveApps();
   dlg.dismiss();
   renderApps();refresh();
  });
  dlg.show();
 }
 void show(){m.highlight(1);m.pages[3].setVisibility(8);screen.setVisibility(0);m.scroll.scrollTo(0,0);renderApps();refresh();}
 void hide(){m.highlight(3);cancel();screen.setVisibility(8);if(m.page==3)m.pages[3].setVisibility(0);m.scroll.scrollTo(0,0);}
 void refresh(){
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
   p.setColor(0xffe1dff6);p.setStrokeWidth(9*d);c.drawArc(bounds,145,250,false,p);
   p.setShader(new LinearGradient(-r,0,r,0,new int[]{0xff7330de,0xff4284ff,0xff1d5fe5},null,Shader.TileMode.CLAMP));
   c.drawArc(bounds,145,250*shown,false,p);p.setShader(null);
   for(int i=0;i<=50;i++){c.save();c.rotate(145+i*5);p.setStrokeWidth(d);p.setColor(i<=shown*50?m.mint:0xff747393);c.drawLine(r-10*d,0,r-(i%5==0?19:14)*d,0,p);c.restore();}
   c.save();c.rotate(145+250*shown);p.setColor(Color.WHITE);p.setStyle(Paint.Style.FILL);c.drawCircle(r,0,3*d,p);c.restore();
   p.setTextAlign(Paint.Align.CENTER);p.setTypeface(Typeface.DEFAULT_BOLD);p.setTextSize(.39f*r);
   String text=speed<0?"—":Sample.num(speed);if(p.measureText(text)>1.42*r)p.setTextSize(p.getTextSize()*1.42f*r/p.measureText(text));
   p.setColor(m.white);c.drawText(text,0,.04f*r,p);p.setTextSize(14*d);p.setColor(m.mint);c.drawText("Mbps",0,.31f*r,p);
   p.setColor(m.sub);p.setTextSize(11*d);c.drawText("0",-.68f*r,r*.67f,p);c.drawText("1000+",.68f*r,r*.67f,p);c.restore();
  }
 }
}
