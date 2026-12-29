package local.mc;
import android.app.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.content.*;
import java.util.ArrayList;

import org.json.JSONArray;
import java.util.concurrent.*;
import org.json.JSONObject;

public class Main extends Activity{
 final int mint=Art.C[0],violet=Art.C[1],white=Art.WHITE,sub=Art.DIM,ink=0xffffffff,card=0xff111e32,edge=0xff23334a,hot=0xffa32d21;
 final Handler timer=new Handler();
 final ExecutorService pool=Executors.newSingleThreadExecutor();
 final ArrayList<Sample> samples=new ArrayList<>();
 final ArrayList<String> events=new ArrayList<>();
 final String[] tabs={"الشبكة","السرعة","الموقع","الأدوات"};
 final TextView[] buttons=new TextView[4];
 final LinearLayout[] pages=new LinearLayout[4];
 Router router=new Router();
 Sample last;
 boolean visible,busy,foreground,dead,active,paused;
 int page,delay=5,epoch;
 ScrollView scroll;
 LinearLayout root,loginPage,nav,head,duo,details,stats,log,places;
 TextView status,enter,guest,mode,live,note,pause,interval,span,marker,measure,session,plotLabel;
 EditText pw;CheckBox reveal;
 Art.Plot plot;

 int d(int i){return Math.round(i*getResources().getDisplayMetrics().density);}
 GradientDrawable shape(int a,int b,int radius){
  GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{a,b});g.setCornerRadius(d(radius));return g;
 }
 void slot(LinearLayout l,View v,int h,int gap){
  LinearLayout.LayoutParams a=new LinearLayout.LayoutParams(-1,h);
  a.topMargin=d(gap);l.addView(v,a);
 }
 LinearLayout line(LinearLayout l,int gap){LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER_VERTICAL);slot(l,r,-2,gap);return r;}
 LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
 void flex(View v,int gap){
  LinearLayout.LayoutParams a=new LinearLayout.LayoutParams(0,-2,1);a.leftMargin=d(gap);v.setLayoutParams(a);
 }
 Glass glass(int type,int color,int radius){return new Glass(this,type,color,radius);}
 LinearLayout panel(LinearLayout parent){
  LinearLayout l=column();slot(parent,l,-2,12);l.setPadding(d(14),d(12),d(14),d(12));l.setBackground(glass(Glass.PANE,0,23));return l;
 }
 TextView txt(LinearLayout l,String s,int size,int color,int gravity){
  TextView v=new TextView(this);v.setText(s);v.setTextColor(color);v.setTextSize(size);v.setGravity(gravity|Gravity.CENTER_VERTICAL);
  v.setPadding(0,d(3),0,d(3));if(size>=17)v.setTypeface(Typeface.DEFAULT_BOLD);
  slot(l,v,-2,0);return v;
 }
 TextView mid(LinearLayout l,String s,int size,int c){return txt(l,s,size,c,Gravity.CENTER);}
 TextView title(LinearLayout l,String s){return txt(l,s,18,white,Gravity.RIGHT);}
 TextView action(LinearLayout l,String s,boolean bright,View.OnClickListener fn){
  TextView v=mid(l,s,15,bright?ink:white);v.setTypeface(Typeface.DEFAULT_BOLD);v.setMinHeight(d(48));v.setFocusable(true);
  v.setBackground(glass(bright?Glass.CTA:Glass.KEY,0,16));
  v.setOnClickListener(z->{z.performHapticFeedback(1);fn.onClick(z);});
  ((LinearLayout.LayoutParams)v.getLayoutParams()).topMargin=d(9);return v;
 }
 void info(LinearLayout l,String key,String value,int color){
  if(value==null||value.trim().isEmpty())return;
  LinearLayout a=line(l,4);flex(txt(a,"‎"+value,15,color,Gravity.LEFT),0);flex(txt(a,key,14,sub,Gravity.RIGHT),4);
 }
 void explain(String t,String s){new AlertDialog.Builder(this).setTitle(t).setMessage(s).setPositiveButton("حسنًا",null).show();}
 void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
 protected void onCreate(Bundle state){
  super.onCreate(state);
  prefs=getSharedPreferences("local31",MODE_PRIVATE);
  delay=prefs.getInt("delay",5);alerts=prefs.getBoolean("alerts",true);
  LinearLayout shell=column();shell.setBackground(glass(Glass.SKY,0,0));setContentView(shell);
  head=line(shell,0);head.setPadding(d(18),d(8),d(18),d(4));
  live=txt(head,"MC801A   /   18.2",13,mint,Gravity.LEFT);flex(live,0);
  txt(head,"نبض",25,white,Gravity.RIGHT).setLayoutParams(new LinearLayout.LayoutParams(-2,-2));
  live.setPadding(d(9),d(5),d(9),d(5));live.setBackground(glass(Glass.PANE,0xffb05000,18));
  scroll=new ScrollView(this);shell.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));root=column();root.setPadding(d(12),0,d(12),d(6));scroll.addView(root);
  footerHost=column();slot(shell,footerHost,-2,0);footerHost.setVisibility(8);footerHost.setPadding(d(12),d(4),d(12),d(6));
  nav=line(shell,0);nav.setPadding(d(8),d(7),d(8),d(9));nav.setBackground(glass(Glass.NAV,0,22));
  LinearLayout.LayoutParams navPos=(LinearLayout.LayoutParams)nav.getLayoutParams();navPos.setMargins(d(11),d(4),d(11),d(8));
  amber=new AmberHome(this,new AmberHome.Host(){
   public void menu(){if(!writing)homeMenu();}
   public void details(){if(!writing){if(last==null)poll();else go(1);}}
   public void smart(){smartPrompt(false);}
   public void thorough(){smartPrompt(true);}
   public void apply(Plan plan){if(!writing&&active&&foreground)readSettings(-1,plan);}
  });
  shell.addView(amber,new LinearLayout.LayoutParams(-1,0,1));amber.setVisibility(8);
  loginPage=column();slot(root,loginPage,-2,0);buildLogin();
  for(int i=0;i<4;i++){pages[i]=column();slot(root,pages[i],-2,0);pages[i].setVisibility(8);}
  for(int i=3;i>=0;i--){int k=i;buttons[i]=action(nav,tabs[i],false,v->{if(k==1){go(3);speed.show();}else go(k);});flex(buttons[i],2);buttons[i].setTextSize(12);buttons[i].setMinHeight(d(54));buttons[i].setCompoundDrawablePadding(d(3));}
  nav.setVisibility(8);
  LinearLayout home=pages[0];
  buildBoard(home);
  stats=panel(pages[1]);details=panel(pages[1]);log=panel(pages[1]);
  atlas=new Atlas(this,pages[2]);
  LinearLayout ctrl=panel(pages[3]);title(ctrl,"الشبكة");action(ctrl,"تحليل الإشارة",false,v->go(1));
  speed=new Speed(this);action(ctrl,"سرعة الشبكة",true,v->speed.show());
  interval=action(ctrl,"",false,v->chooseInterval());
  span=action(ctrl,"الرسم  ·  24 قراءة",false,v->cycleSpan());
  plot.span=prefs.getInt("span",24);span.setText("الرسم  ·  "+plot.span+" قراءة");interval.setText("فاصل قراءة الإشارة  ·  "+delay+" ث");
  Switch sw=new Switch(this);sw.setText("تنبيهات داخل التطبيق");sw.setTextColor(white);sw.setChecked(alerts);sw.setOnCheckedChangeListener((v,on)->{alerts=on;prefs.edit().putBoolean("alerts",on).apply();});slot(ctrl,sw,d(52),8);
  LinearLayout utilities=panel(pages[3]);title(utilities,"أدوات الشبكة");
  action(utilities,"نسخ ملخص القراءة",false,v->copy());

  action(utilities,"مسح سجل الإشارة",false,v->{samples.clear();events.clear();plot.invalidate();plotLabel.setText("RSRP   •   dBm");renderStats();});
  action(utilities,"دليل الإشارة",false,v->explain("قوة الإشارة","RSRP • dBm\nممتازة   ≥ −80\nجيدة   ≥ −90\nمتوسطة   ≥ −100\nضعيفة   < −100\n\nتقدير للقوة فقط. الأقرب إلى الصفر أقوى.\nالتردد الاسمي يصف النطاق، وتردد القناة محسوب من رقمها."));
  if(bio!=null){forgetTools=action(utilities,"إلغاء الدخول بالبصمة",false,v->removeBio());bioRefresh();}
  session=action(pages[3],"إنهاء الجلسة المحلية",false,v->reset());session.setTextColor(hot);
 }
 BioLogin bio;
 CheckBox remember;
 TextView unlock,forgetBio,forgetTools;
 void bioRefresh(){
  if(bio==null)return;
  boolean has=bio.saved(),enabled=!busy&&!bio.running();
  remember.setVisibility(has?8:0);remember.setEnabled(enabled);
  unlock.setVisibility(has?0:8);unlock.setEnabled(enabled);
  forgetBio.setVisibility(has?0:8);forgetBio.setEnabled(enabled);
  if(forgetTools!=null)forgetTools.setVisibility(has?0:8);
  enter.setEnabled(enabled);guest.setEnabled(enabled);pw.setEnabled(enabled);reveal.setEnabled(enabled);
 }
 void removeBio(){
  new AlertDialog.Builder(this).setTitle("حذف الدخول بالبصمة؟").setMessage("ستحتاج كلمة مرور الراوتر في المرة القادمة.").setPositiveButton("حذف",(d,i)->bio.forget()).setNegativeButton("إلغاء",null).show();
 }
 void buildLogin(){
  slot(loginPage,new Art.Pulse(this),d(82),12);
  mid(loginPage,"دخول الراوتر",30,white);mid(loginPage,"ZTE MC801A   ·   192.168.0.1",14,mint);
  LinearLayout l=panel(loginPage);
  pw=new EditText(this);pw.setSaveEnabled(false);pw.setSingleLine(true);pw.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);pw.setTextColor(white);pw.setHintTextColor(sub);pw.setHint("كلمة مرور الإدارة");pw.setTextSize(16);pw.setPadding(d(12),0,d(12),0);pw.setBackground(glass(Glass.KEY,0,16));pw.setGravity(Gravity.CENTER_VERTICAL|Gravity.RIGHT);
  slot(l,pw,d(54),9);pw.setImeOptions(6);pw.setOnEditorActionListener((v,id,e)->{if(id!=6)return false;login();return true;});
  reveal=new CheckBox(this);reveal.setText("إظهار كلمة المرور");reveal.setTextSize(14);reveal.setTextColor(sub);reveal.setSaveEnabled(false);
  reveal.setOnCheckedChangeListener((v,on)->{int pos=pw.getSelectionStart();pw.setTransformationMethod(on?null:android.text.method.PasswordTransformationMethod.getInstance());pw.setSelection(Math.max(0,Math.min(pos,pw.length())));});slot(l,reveal,d(46),0);
  if(Build.VERSION.SDK_INT>=28){
   bio=new BioLogin(this);remember=new CheckBox(this);remember.setSaveEnabled(false);
   remember.setText("حفظ مشفّر للدخول بالبصمة");remember.setTextColor(sub);slot(l,remember,d(46),0);
   unlock=action(l,"دخول بالبصمة",true,v->bio.prompt(null));
   forgetBio=action(l,"إلغاء الدخول بالبصمة",false,v->removeBio());
  }
  enter=action(l,"دخول",true,v->login());guest=action(l,"عرض فقط",false,v->{if(!busy){active=false;dashboard();}});
  bioRefresh();status=mid(l,"",14,hot);mid(loginPage,"HTTP غير مشفّر • استخدم شبكة موثوقة",12,sub);
 }
 Speed speed;
 void highlight(int index){
  for(int i=0;i<4;i++){
   buttons[i].setTextColor(i==index?ink:sub);
   buttons[i].setBackground(glass(i==index?Glass.CTA:Glass.KEY,i==index?mint:0,26));
   buttons[i].setCompoundDrawables(null,new Glass.Mark(i,i==index?ink:sub,d(21)),null,null);
  }
 }
 AmberHome amber;
 void front(boolean show){
  amber.paused=paused;amber.setVisibility(show?0:8);head.setVisibility(show?8:0);scroll.setVisibility(show?8:0);
  nav.setVisibility(!show&&visible&&opened==null?0:8);
 }
 void homeMenu(){
  amber.choose=i->{
   if(writing)return;
   switch(i){
    case 0:openRadio();break;
    case 1:front(false);expand(true);break;
    case 2:go(3);speed.show();break;
    case 3:go(2);break;
    case 4:go(3);break;
    case 5:if(paused)toggle();else poll();break;
   }
  };
  amber.menu(true);
 }
 void go(int index){
  if(amber.menuVisible||amber.picker!=0)amber.menu(false);
  if(speed.screen.getVisibility()==0)speed.hide();
  if(opened!=null)opened.dismiss();
  page=index;if(index==0)expand(false);else nav.setVisibility(0);
  for(int i=0;i<4;i++)pages[i].setVisibility(i==index?0:8);
  front(index==0&&visible);highlight(index==1?3:index);
  if(index==1)renderStats();if(index==2){atlas.mount(false);atlas.start(true);}else atlas.stop();
  pages[index].setAlpha(.38f);pages[index].animate().alpha(1).setDuration(180).start();scroll.scrollTo(0,0);
 }
 public void onBackPressed(){if(amber.picker!=0){amber.openPicker(0);return;}if(amber.menuVisible){amber.menu(false);return;}if(speed.screen.getVisibility()==0){go(0);return;}if(opened!=null){opened.dismiss();return;}if(visible&&(page!=0||expanded))go(0);else super.onBackPressed();}
 void lock(boolean b){busy=b;enter.setEnabled(!b);guest.setEnabled(!b);pw.setEnabled(!b);reveal.setEnabled(!b);bioRefresh();}
 void stop(){timer.removeCallbacksAndMessages(null);}
 void dashboard(){
  pw.setText("");reveal.setChecked(false);status.setText("");visible=true;paused=false;pause.setText("إيقاف");session.setText(active?"إنهاء الجلسة المحلية":"العودة للدخول");
  change.setVisibility(active?0:8);loginPage.setVisibility(8);nav.setVisibility(0);go(0);clearScreen("جارٍ الاتصال…");poll();
 }
 void reset(){
  if(bio!=null){bio.cancel();remember.setChecked(false);}
  speed.hide();speed.resetCheck();speed.base=-1;speed.dial.set(-1);speed.refresh();
  if(writing){toast("انتظر اكتمال الطلب");return;}if(opened!=null)opened.dismiss();epoch++;stop();lock(false);atlas.reset();visible=false;active=false;Router old=router;router=new Router();pool.execute(()->old.clear());
  requested="";savedMode="";fastUntil=0;samples.clear();events.clear();last=null;clearScreen("…");
  nav.setVisibility(8);for(LinearLayout l:pages)l.setVisibility(8);
  front(false);amber.observed.reset();amber.clear();amber.update(null,"",false);loginPage.setVisibility(0);scroll.scrollTo(0,0);live.setText("MC801A   /   18.2");
 }
 LinearLayout monitor,editHost,footerHost,summary;
 TextView lead,insight,chartTitle;
 TextView[][] cells=new TextView[7][2];
 LinearLayout[] lines=new LinearLayout[7];
 TextView[] quality=new TextView[2];
 Art.Meter[] bars=new Art.Meter[2];
 int focus=-1;
 Sample historic;
 Editor opened;
 TextView cell(LinearLayout row,String s,int size,int color,boolean center){
  TextView t=mid(row,s,size,color);
  if(center)t.setLayoutParams(new LinearLayout.LayoutParams(d(66),-2));else flex(t,0);
  t.setPadding(0,d(2),0,d(2));return t;
 }
 boolean expanded;
 LinearLayout signals,extra,shortcut;
 TextView carriers; BandDeck keys;TextView more,gesture;
 LinearLayout mapHost;
 void buildHero(){
  mapHost=column();slot(monitor,mapHost,-2,4);mapHost.setVisibility(View.GONE);
  signals=column();slot(summary,signals,-2,0);
  keys=new BandDeck(this);

  slot(signals,keys,-2,0);
  LinearLayout strip=line(signals,10);
  int[] presets={3,4,5};
  String[] labels={"4G","دمج","5G SA"};
  for(int j=0;j<3;j++){
   final int target=presets[j];
   TextView key=action(strip,labels[j],false,v->openRadio(target));
   flex(key,j==0?0:6);
  }
  shortcut=strip;
  carriers=mid(signals,"",14,mint);carriers.setVisibility(8);
  gesture=mid(signals,"",13,sub);gesture.setMinimumHeight(d(32));
  gesture.setOnClickListener(v->expand(!expanded));
 }
 void toggleRadio(int index){
  if(!active){expand(!expanded);return;}
  if(historic!=null||last==null||paused||last.inferred){toast("حدّث القراءة المباشرة أولًا");return;}
  int target=RadioSwitch.target(last.present[0],last.present[1],index);
  if(target<0){toast("اختر شبكة بديلة قبل فصل آخر جيل");openRadio();return;}
  openRadio(target);
 }
 void chooseSolo(){
  if(!active){toast("سجّل الدخول أولًا");return;}
  new AlertDialog.Builder(this).setTitle("أي جيل تبي تحتفظ فيه؟").setItems(new String[]{"‎5G فقط  ·  يتطلب شبكة مستقلة","‎4G فقط"},(dlg,i)->openRadio(i==0?5:3)).setNegativeButton("رجوع",null).show();
 }
 void drawHero(Sample s){
  signals.setVisibility(0);keys.show(s);
  shortcut.setVisibility(opened==null&&active&&historic==null?0:8);
  int selected=s.inferred?-1:s.present[0]?(s.present[1]?1:0):"5G SA".equals(s.mode)?2:-1;
  for(int j=0;j<3;j++){
   TextView t=(TextView)shortcut.getChildAt(j);
   t.setTextColor(j==selected?ink:white);t.setSelected(j==selected);
   t.setBackground(glass(j==selected?Glass.CHOICE:Glass.KEY,j==2?violet:mint,16));
  }
  boolean missing=s.present[0]&&s.freq[0].isEmpty()||s.present[1]&&s.freq[1].isEmpty();
  String msg=s.secondary.isEmpty()?"":"ترددات إضافية  ‎"+s.secondary;
  if(missing)msg+=(msg.isEmpty()?"":"\n")+(active?"التردد ناقص من الراوتر • اضغط للتفاصيل":"سجّل الدخول لقراءة الترددات");
  carriers.setText(msg);carriers.setVisibility(msg.isEmpty()?8:0);
  carriers.setOnClickListener(v->go(1));
  gesture.setText(!active?"قراءة فقط":s.inferred?"اتصال تقديري":historic!=null?"قراءة سابقة":"");
  gesture.setVisibility(gesture.length()==0?8:0);
  if(plot.filter>=0&&!s.present[plot.filter])plot.filter=-1;
  if(historic==null)chartTitle.setText(chartName());
 }
 String chartName(){return plot.filter<0?"قوة الإشارة":plot.filter==0?"إشارة الرابع":"إشارة الخامس";}
 void expand(boolean on){
  expanded=on;extra.setVisibility(on?0:8);
  more.setText(on?"أقل  −":"التفاصيل  +");
  nav.setVisibility(visible&&opened==null?0:8);
  if(on)scroll.post(()->scroll.smoothScrollTo(0,extra.getTop()+monitor.getTop()-d(45)));
  else scroll.scrollTo(0,0);
 }
 void heroMessage(String title,String text){
  signals.setVisibility(8);plot.filter=-1;more.setVisibility(8);
 }
 void buildBoard(LinearLayout home){
  summary=panel(home);summary.setBackground(null);summary.setPadding(d(12),d(3),d(12),d(3));((LinearLayout.LayoutParams)summary.getLayoutParams()).topMargin=0;
  LinearLayout top=line(summary,0);
  mode=mid(summary,"…",26,white);mode.setTypeface(Typeface.DEFAULT_BOLD);mode.setMaxLines(2);
  lead=mid(top,"الاتصال الحالي",13,mint);
  note=mid(summary,"",13,sub);note.setVisibility(8);
  editHost=column();slot(home,editHost,-2,0);editHost.setVisibility(8);
  monitor=column();slot(home,monitor,-2,0);
  buildHero();extra=column();
  legacy=panel(monitor);legacy.setVisibility(8);legacyTech=mid(legacy,"",24,mint);legacyBand=mid(legacy,"",16,white);
  duo=panel(extra);duo.setPadding(d(8),d(6),d(8),d(6));duo.setBackground(glass(Glass.PANE,0xff8984ee,24));
  LinearLayout headers=line(duo,0);
  cell(headers,"● 4G",18,mint,false);cell(headers,"مقارنة",12,sub,true);cell(headers,"● 5G",18,violet,false);
  for(int j=0;j<7;j++){
   if(j==2){
    LinearLayout bar=line(duo,3);
    for(int i=0;i<2;i++){
     if(i==1)bar.addView(new View(this),d(66),d(9));
     bars[i]=new Art.Meter(this,i);bar.addView(bars[i],new LinearLayout.LayoutParams(0,d(8),1));
    }
    LinearLayout q=line(duo,2);quality[0]=cell(q,"",13,mint,false);cell(q,"التقييم",12,sub,true);quality[1]=cell(q,"",13,violet,false);
   }
   final int id=j;LinearLayout row=lines[j]=line(duo,1);row.setMinimumHeight(d(j==1?34:29));
   cells[j][0]=cell(row,"",j==0?18:j==1?16:13,j==0?mint:white,false);
   cell(row,Readout.names[j],13,sub,true);
   cells[j][1]=cell(row,"",j==0?18:j==1?16:13,j==0?violet:white,false);
   row.setOnClickListener(v->explainRow(id));
  }
  insight=mid(duo,"",12,sub);explainRow(-1);
  timeline=panel(extra);timeline.setPadding(d(8),d(5),d(8),d(5));
  LinearLayout legend=line(timeline,0);plotLabel=txt(legend,"",12,mint,Gravity.LEFT);flex(plotLabel,0);
  chartTitle=txt(legend,"قوة الإشارة",15,white,Gravity.RIGHT);chartTitle.setLayoutParams(new LinearLayout.LayoutParams(-2,-2));
  legend.setMinimumHeight(d(40));legend.setOnClickListener(v->cycleSpan());
  plot=new Art.Plot(this,samples);slot(timeline,plot,d(getResources().getConfiguration().screenHeightDp<730?91:124),2);
  plot.listener=s->{
   historic=s;
   if(last==null||duo.getVisibility()!=0)return;
   drawHero(s==null?last:s);updateBoard(s==null?last:s);
   if(s==null){mode.setText(latestTitle);lead.setText(last.inferred?"تقديري":"الاتصال الحالي");chartTitle.setText(chartName());plotLabel.setText("اسحب لقراءة السجل");}
   else{mode.setText("‎"+s.mode);lead.setText("سجل  "+s.stamp());chartTitle.setText("‎"+s.stamp());plotLabel.setText("ارفع إصبعك للعودة");}
  };
  change=action(monitor,"تعديل الشبكة",true,v->openRadio());
  change.setTextColor(ink);change.setTextSize(17);change.setMinHeight(d(52));
  change.setBackground(glass(Glass.CTA,0,26));
  change.setPadding(0,0,0,0);
  LinearLayout actions=line(monitor,8);
  pause=action(actions,"إيقاف",false,v->toggle());flex(pause,0);pause.setTextSize(13);
  flex(action(actions,"تحديث",false,v->{if(!busy&&!writing)poll();}),5);
  more=action(actions,"التفاصيل  +",false,v->expand(!expanded));flex(more,5);more.setTextSize(13);
  extra.removeView(timeline);extra.addView(timeline,0);slot(monitor,extra,-2,0);extra.setVisibility(8);

 }
 String latestTitle="";
 void explainRow(int index){
  focus=index==focus?-1:index;
  for(int j=0;j<7;j++)lines[j].setBackground(j==focus?glass(Glass.PANE,0xff39d6fa,9):j%2==0?shape(0x0fffffff,0x0affffff,8):null);
  insight.setText(focus<0?"اضغط أي صف لمعرفة معناه":Readout.hints[focus]);
  insight.setTextColor(focus<0?sub:mint);
 }
 void updateBoard(Sample s){
  for(int i=0;i<2;i++){
   double v=s.db[i];bars[i].show(v);
   quality[i].setText(Double.isNaN(v)?"—":Radio.quality(v));
   quality[i].setTextColor(Double.isNaN(v)?sub:v>=-90?mint:v>=-100?0xff894008:hot);
   for(int j=0;j<7;j++){
    String text=Readout.field(s,j,i);cells[j][i].setText("‎"+text);
    cells[j][i].setAlpha(text.equals("—")?.5f:1f);
   }
  }
  for(int j=4;j<7;j++)lines[j].setVisibility(Readout.field(s,j,0).equals("—")&&Readout.field(s,j,1).equals("—")?8:0);
  if(focus>=0&&lines[focus].getVisibility()==8)explainRow(-1);
 }
 void clearScreen(String msg){
  amber.update(null,msg,active);
  heroMessage(msg,"");historic=null;plot.selected=-1;lead.setText("");timeline.setVisibility(8);legacy.setVisibility(8);mode.setText(msg);note.setVisibility(8);duo.setVisibility(8);last=null;plotLabel.setText(samples.isEmpty()?"RSRP   •   dBm":"سجل سابق");
 }
 void render(Sample s){
  String priorOperator=amber.observed.operator;
  amber.paused=paused;amber.update(s,"",active);
  if(opened!=null&&!priorOperator.equals(s.operator)){opened.dismiss();toast("تغيّرت الشبكة");}
  String change=Survey.change(last,s);
  if(alerts&&!change.isEmpty()&&foreground)toast(change);
  if(last==null||!last.mode.equals(s.mode)||!java.util.Arrays.equals(last.band,s.band)){
   if(events.size()==10)events.remove(0);events.add(s.stamp()+"   "+s.mode+"   "+s.band[1]+"  "+s.band[0]);
  }
  savedMode=s.configured;
  ScreenState state=new ScreenState(requested,savedMode,s);
  if(state.verified){fastUntil=0;requested="";}
  last=s;latestTitle="‎"+state.title;mode.setText(latestTitle);lead.setText(s.inferred?"تقديري":"الاتصال الحالي");note.setText(state.description);note.setVisibility(state.description.isEmpty()?8:0);
  legacy.setVisibility(state.legacy?0:8);timeline.setVisibility(state.cards?0:8);
  if(state.legacy){
   legacyTech.setText("‎"+s.gen+"   ·   "+s.raw);legacyBand.setText(s.legacyBand.isEmpty()?"لم يرسل الراوتر رقم النطاق":s.legacyBand);
  }
  if(!state.cards){
   heroMessage(state.title,state.legacy?s.raw+"  "+s.legacyBand:state.description);
   historic=null;plot.selected=-1;duo.setVisibility(8);samples.clear();plot.invalidate();live.setText(state.legacy?"●  "+s.gen:"●  "+s.stamp());if(page==1)renderStats();
   return;
  }
  if(historic==null)drawHero(s);more.setVisibility(0);duo.setVisibility(s.present[0]||s.present[1]?0:8);
  if(historic==null)updateBoard(s);else{mode.setText("‎"+historic.mode);lead.setText("سجل  "+historic.stamp());}
  if(samples.size()>=120)samples.remove(0);samples.add(s);
  if(historic!=null){int pos=samples.indexOf(historic)-Math.max(0,samples.size()-plot.span);plot.selected=pos;if(pos<0)plot.listener.review(null);}
  plot.invalidate();if(historic==null){chartTitle.setText(chartName());plotLabel.setText(samples.size()>1?"اسحب لقراءة السجل":"قراءة واحدة");}
  if(page==1)renderStats();
  live.setText(paused?"متوقف":s.inferred?"●  تقديري":"MC801A   •   متصل");
 }
 void renderStats(){
  stats.removeAllViews();details.removeAllViews();log.removeAllViews();
  title(stats,"آخر "+Math.min(samples.size(),plot.span)+" قراءة");
  for(int i=1;i>=0;i--){
   double[] v=Sample.stats(samples,i,plot.span);if(v[3]==0)continue;
   info(stats,i==1?"متوسط 5G":"متوسط 4G",Sample.num(v[1])+" dBm",Art.C[i]);
   info(stats,"الأضعف / الأقوى",Sample.num(v[0])+"  /  "+Sample.num(v[2]),sub);
  }
  title(details,"تفاصيل الإشارة");
  if(last!=null){
   info(details,"الشبكة",last.raw,white);
   if(!savedMode.isEmpty())info(details,"إعداد الراوتر",Bands.label(0,savedMode),mint);
   if(last.gen.equals("2G")||last.gen.equals("3G"))info(details,"النطاق",last.legacyBand,white);
   for(int i=1;i>=0;i--)if(last.present[i]){
    info(details,i==1?"5G":"4G",last.band[i],Art.C[i]);
    info(details,"التردد",last.freq[i],white);
    info(details,"RSRP",Double.isNaN(last.db[i])?"":Sample.num(last.db[i])+" dBm",white);
    info(details,i==1?"SINR":"SNR",last.snr[i],white);info(details,"PCI",last.pci[i],white);
    info(details,i==1?"NR-ARFCN":"EARFCN",last.ch[i],white);
    if(i==0){info(details,"RSRQ",last.rsrq,white);info(details,"تجميع LTE",last.ca,white);}
   }
   info(details,"ترددات إضافية",last.secondary,mint);
   action(details,"بيانات التردد من الراوتر",false,v->{if(last!=null)explain("قراءة القنوات",last.diagnostic);});
  }else mid(details,"لا توجد قراءة حديثة",14,sub);
  title(log,"تغيّر الشبكة والنطاق");
  for(int j=events.size()-1;j>=0;j--)txt(log,"‎"+events.get(j),13,sub,Gravity.LEFT);
 }
 TextView change,legacyTech,legacyBand;LinearLayout timeline,legacy;
 String requested="",savedMode="";
 long fastUntil;
 void switching(String target){atlas.clear();amber.verified="";
  epoch++;lock(false);requested=target;savedMode="";paused=false;pause.setText("إيقاف");
  samples.clear();plot.invalidate();go(0);clearScreen("جارٍ التحقق من الشبكة…");
  heroMessage(target.isEmpty()?"تحديث":Bands.label(0,target),"بانتظار الراوتر");live.setText("جارٍ التطبيق");note.setText("بانتظار تأكيد الراوتر");note.setVisibility(0);renderStats();
 }
 void afterChange(){
  fastUntil=SystemClock.elapsedRealtime()+25000;finishRadio();if(foreground)poll();
 }

 Smart smart;
 AlertDialog scanDialog;
 void smartPrompt(boolean full){
  if(!active){toast("سجّل الدخول أولًا");return;}
  if(writing||!foreground||!visible||page!=0)return;
  if(!full&&prefs.getBoolean("smartConsent18",false)){startSmart(null,null,false);return;}
  new AlertDialog.Builder(this).setTitle("الدمج الذكي")
   .setMessage((full?"فحص شامل لكل نطاق مدرج، وقد يستغرق عدة دقائق.":"فحص سريع للمجموعة والنطاقات المرصودة. اضغط مطولًا على الدمج الذكي للفحص الشامل.")+"\nيقارن سرعة التنزيل عبر واي فاي الراوتر ويعتمد الأسرع بعد إعادة القياس. قد تنقطع الخدمة مؤقتًا عن الأجهزة لعدة دقائق.\n\nكل فحص ينزّل حتى 200 MiB من بيانات الاختبار. أبقِ التطبيق مفتوحًا. الضغطات التالية تبدأ الفحص مباشرة.")
   .setNegativeButton("إلغاء",null).setPositiveButton("بدء الفحص",(d,i)->{
    prefs.edit().putBoolean("smartConsent18",true).apply();startSmart(null,null,full);
   }).show();
 }
 void startSmart(Plan selection,Bands.State expected,boolean full){
  if(writing||!active||dead||!foreground||!visible||page!=0)return;
  android.net.ConnectivityManager cm=(android.net.ConnectivityManager)getSystemService(CONNECTIVITY_SERVICE);
  android.net.Network wifi=cm.getActiveNetwork();
  android.net.NetworkCapabilities caps=wifi==null?null:cm.getNetworkCapabilities(wifi);
  if(caps==null||!caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI)||!caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_NOT_VPN)){
   toast("اتصل بواي فاي الراوتر مباشرة وأوقف VPN أولًا");return;
  }
  String title=selection==null?"الدمج الذكي":"دمج الترددات";
  AlertDialog dialog=scanDialog=new AlertDialog.Builder(this).setTitle(title)
   .setMessage("قراءة الإعداد الحالي…").setCancelable(false).setNegativeButton("إيقاف واسترجاع",null).show();
  dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
  Router r=router;
  Smart task=smart=new Smart(r,msg->runOnUiThread(()->{
   if(!dead&&dialog.isShowing())dialog.setMessage(msg);
  }),p->{
   SharedPreferences.Editor edit=prefs.edit();
   for(int k=0;k<3;k++)edit.putString("mix"+k,p.want[k]);
   if(!edit.commit())throw new IllegalStateException();
  });
  for(int n:AmberHome.catalog[2])task.lte.add(n);
  for(int n:AmberHome.catalog[3])task.nr.add(n);
  task.lte.addAll(amber.observed.values(true));task.nr.addAll(amber.observed.values(false));
  task.fullScan=full;
  task.operator=amber.observed.operator;
  task.probe.wifi=wifi;
  dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener(v->{
   v.setEnabled(false);dialog.setMessage("جارٍ الإيقاف…");task.cancel();
  });
  writing=true;stop();amber.reading=true;amber.refresh();speed.cancel();
  pool.execute(()->{
   r.wifi=wifi;
   String report;
   try{report=task.run(selection,expected);}finally{r.wifi=null;}
   runOnUiThread(()->{
    if(dead)return;
    smart=null;scanDialog=null;dialog.dismiss();amber.verified="";requested="";savedMode="";
    if(task.result!=null){amber.clear();amber.record(task.result);savedMode=task.result.want[0];}
    afterChange();
    if(foreground)explain(title,report);else prefs.edit().putString("smartReport",report).apply();
   });
  });
 }
 boolean writing;
 void openRadio(){openRadio(-1);}
 void openRadio(final int preset){readSettings(preset,null);}
 void readSettings(final int preset,final Plan quick){
  if(!active){toast("سجّل الدخول أولًا");return;}
  if(writing||!visible||opened!=null)return;
  
  final int id=epoch;final Router r=router;writing=true;amber.reading=true;amber.refresh();stop();change.setText("جارٍ الفتح…");
  pool.execute(()->{
   Bands.State state=null;
   try{state=Bands.read(r);}catch(Exception e){}
   final Bands.State s=state;
   runOnUiThread(()->{
    if(dead||id!=epoch)return;
    finishRadio();
    if(!foreground)return;
    if(s==null){explain("تعذّرت القراءة","تحقق من اتصال الراوتر وجلسة الدخول.");return;}
    if(visible&&page==0&&quick!=null){
     if("Only_5G".equals(quick.want[0])&&!quick.want[2].isEmpty()){
      Plan anchored=quick.anchored(s.lte);
      if(!s.lte.isEmpty()&&anchored.reason(s).isEmpty()){
       new AlertDialog.Builder(Main.this).setTitle("كيف تريد تشغيل 5G؟")
        .setMessage("مع 4G يحافظ على ترددات 4G المحفوظة ويجرّب ترددات 5G المختارة. اختر 5G فقط إذا كانت الشبكة تدعم الاتصال المستقل.")
        .setPositiveButton("مع 4G • NSA",(d,i)->new Editor(s).confirm(anchored,false,true))
        .setNeutralButton("5G فقط • SA",(d,i)->new Editor(s).confirm(quick,false,true))
        .setNegativeButton("إلغاء",null).show();
       return;
      }
     }
     String issue=quick.reason(s);
     if(!issue.isEmpty()){explain("تعذّر التطبيق",issue);return;}
     if(quick.matches(s)&&!quick.codes().contains(" + ")){matched(quick);return;}
     new Editor(s).confirm(quick,false,true);return;
    }
    if(visible&&page==0){front(false);menu(s);if(preset>=0&&opened!=null)opened.select(preset);}
   });
  });
 }
 void matched(Plan p){
  if(!Legacy.isLegacy(p.want[0])){amber.record(p);toast("الإعداد محفوظ");if(!paused)poll();return;}
  String gen=ScreenState.generation(p.want[0]);
  toast(last!=null&&!paused&&!last.inferred&&gen.equals(last.gen)?"متصل بـ "+gen:"الإعداد محفوظ، الاتصال غير مؤكّد");
  poll();
 }
 void menu(Bands.State s){new Editor(s).show();}
 void finishRadio(){writing=false;amber.reading=false;amber.refresh();change.setText("تعديل الشبكة");schedule();}
 final class Editor{
  Bands.State state;boolean reading;
  void dismiss(){
   if(opened!=this)return;
   opened=null;editHost.setVisibility(8);editHost.removeAllViews();footerHost.setVisibility(8);footerHost.removeAllViews();
   monitor.setVisibility(0);keys.setEnabled(true);shortcut.setVisibility(active&&historic==null?0:8);expand(false);front(true);
  }
  final java.util.TreeSet<Integer> lte=new java.util.TreeSet<>(),nr=new java.util.TreeSet<>();
  final java.util.LinkedHashMap<TextView,Integer> lc=new java.util.LinkedHashMap<>(),nc=new java.util.LinkedHashMap<>();
  final TextView[] gen=new TextView[7];
  LinearLayout lp,np,body;
  TextView preview,hint,tip;SwipeApply apply;int index;
  boolean expandedL,expandedN;
  Editor(Bands.State s){state=s;index=Math.max(0,java.util.Arrays.asList(Bands.modes).indexOf(s.value(0)));}
  String shortName(int i){if(i<0||i>6)return "غير معروف";return new String[]{"تلقائي","2G","3G","4G","4G + 5G","5G SA","3G + 4G"}[i];}
  TextView chip(LinearLayout r,String name,View.OnClickListener f){
   TextView b=action(r,name,false,f);b.setMinHeight(d(48));b.setTextSize(14);flex(b,r.getChildCount()==1?0:6);return b;
  }
  void paint(TextView v,boolean on,int color){
   v.setBackground(glass(on?Glass.CHOICE:Glass.KEY,color,15));
   if(lc.containsKey(v)||nc.containsKey(v)){
    v.setBackground(glass(on?Glass.AMBER:Glass.KEY,0,17));
    v.setTextColor(white);
   }else v.setTextColor(on?ink:white);
   v.setSelected(on);
  }
  LinearLayout pane(LinearLayout parent,int accent){
   LinearLayout l=panel(parent);l.setBackground(glass(Glass.PANE,accent,23));
   l.setPadding(d(11),d(8),d(11),d(11));return l;
  }
  TextView small(LinearLayout parent,String label,int c,View.OnClickListener listener){
   TextView v=mid(parent,label,13,c);v.setLayoutParams(new LinearLayout.LayoutParams(-2,d(48)));
   v.setPadding(d(8),0,d(8),0);v.setOnClickListener(listener);v.setFocusable(true);return v;
  }
  void show(){
   opened=this;shortcut.setVisibility(8);keys.setEnabled(false);summary.setVisibility(0);monitor.setVisibility(8);nav.setVisibility(8);editHost.removeAllViews();editHost.setVisibility(0);body=editHost;
   LinearLayout group=pane(body,0);
   LinearLayout h=line(group,0);
   small(h,"رجوع",mint,v->dismiss());
   small(h,"تحديث",mint,v->reload());
   flex(txt(h,"اختيار جديد",17,white,Gravity.RIGHT),0);
   LinearLayout a=line(group,0);
   for(int i:new int[]{1,2,3,0,5,4}){
    if(i==5)a=line(group,6);
    int j=i;gen[i]=chip(a,i==4?"دمج":shortName(i),v->{if(index!=j)select(j);});
    if(i==4)((LinearLayout.LayoutParams)gen[i].getLayoutParams()).weight=1.35f;
   }
   tip=mid(group,"",12,sub);
   lp=column();np=column();slot(group,lp,-2,0);slot(group,np,-2,0);
   grid(1);grid(2);
   LinearLayout links=line(body,9);
   chip(links,"استرجاع السابق",v->restore());
   chip(links,"الإعداد الحالي",v->{lte.clear();nr.clear();int j=java.util.Arrays.asList(Bands.modes).indexOf(state.value(0));select(Math.max(0,j));});
   footerHost.removeAllViews();footerHost.setVisibility(0);LinearLayout bottom=column();slot(footerHost,bottom,-2,0);
   bottom.setPadding(d(10),d(8),d(10),d(8));bottom.setBackground(glass(Glass.NAV,0xffb89271,23));
   LinearLayout foot=line(bottom,0);apply=new SwipeApply(Main.this,()->attempt());
   slot(bottom,apply,d(54),6);
   LinearLayout recap=column();foot.addView(recap);flex(recap,8);
   small(foot,"مسح",mint,v->{lte.clear();nr.clear();refresh();});
   preview=mid(recap,"",17,0xffffba42);
   preview.setBackground(shape(0xff1f1712,0xffb4a599,14));
   preview.setTypeface(Typeface.MONOSPACE,Typeface.BOLD);
   preview.setMinHeight(d(46));preview.setTextDirection(View.TEXT_DIRECTION_LTR);
   hint=mid(recap,"",12,sub);
   refresh();scroll.scrollTo(0,0);
  }
  void grid(int k){
   boolean l=k==1;LinearLayout parent=l?lp:np;parent.removeAllViews();
   java.util.LinkedHashMap<TextView,Integer> map=l?lc:nc;map.clear();
   java.util.TreeSet<Integer> set=l?lte:nr;
   java.util.LinkedHashSet<Integer> choices=new java.util.LinkedHashSet<>();
   choices.addAll(amber.observed.values(l));
   LinearLayout h=line(parent,0);boolean expanded=l?expandedL:expandedN;
   int cols=3;
   if(choices.size()>cols)small(h,expanded?"أقل":"المزيد",mint,v->{if(l)expandedL=!expandedL;else expandedN=!expandedN;grid(k);refresh();});
   flex(txt(h,l?"4G":"5G",16,white,Gravity.RIGHT),0);
   LinearLayout r=null;int count=0;
   for(int x:choices){
    if(!expanded&&count>=cols&&!set.contains(x))continue;
    if(count%cols==0)r=line(parent,count==0?0:7);
    String[] split=Network.show(""+x,l?"B":"n").split("   ·   ");
    String main=split[0],detail=split.length>1?split[1]:"";
    TextView t=chip(r,"",v->{if(!set.remove(x))set.add(x);refresh();});
    android.text.SpannableString text=new android.text.SpannableString("‎"+main+(detail.isEmpty()?"":"\n"+detail));
    if(!detail.isEmpty()){
     int st=text.length()-detail.length();text.setSpan(new android.text.style.RelativeSizeSpan(.75f),st,text.length(),33);
    }
    t.setTextSize(19);t.setText(text);t.setMinHeight(d(65));t.setContentDescription(main+" "+detail);map.put(t,x);count++;
   }
   while(count%cols!=0){View pad=new View(Main.this);r.addView(pad);flex(pad,6);count++;}
  }
  void select(int j){
   index=j;lte.clear();nr.clear();expandedL=false;expandedN=false;grid(1);grid(2);refresh();
  }
  Plan plan(){
   if(index==0&&("4G_AND_5G".equals(state.value(0))||"AUTO".equals(state.value(0))))return new Plan(state.value(0),"","");
   return Plan.choice(index,lte,nr);
  }
  void refresh(){
   for(int j=0;j<gen.length;j++)if(gen[j]!=null)paint(gen[j],index==j,j==5?violet:mint);
   for(TextView t:lc.keySet())paint(t,lte.contains(lc.get(t)),mint);
   for(TextView t:nc.keySet())paint(t,nr.contains(nc.get(t)),violet);
   lp.setVisibility(index==3||index==4?0:8);np.setVisibility(index==4||index==5?0:8);
   tip.setText(index==1?"يتطلب دعم GSM • قد ينقطع الإنترنت":index==2?"يتطلب تغطية 3G":index==0?"يبقي قفل النطاقات":index==4?"اختر من الجيلين":index==5?"يتطلب تغطية مستقلة":index==6?"الجيل الثالث والرابع":"اختر نطاقًا أو أكثر");
   tip.setVisibility(index==0||index==5?0:8);
   Plan p=plan();
   StringBuilder codes=new StringBuilder();
   for(int b:lte){if(codes.length()>0)codes.append(" + ");codes.append("B").append(b);}
   for(int b:nr){if(codes.length()>0)codes.append(" + ");codes.append("n").append(b);}
   String text=codes.length()==0?shortName(index):codes.toString();
   preview.setTextSize(text.length()>17?14:19);preview.setMaxLines(4);preview.setEllipsize(android.text.TextUtils.TruncateAt.END);preview.setText(index==0?text:"‎"+text);
   String issue=p.reason(state);
   String desc=lte.isEmpty()&&nr.isEmpty()?"دون تغيير النطاقات":index==4&&(lte.isEmpty()||nr.isEmpty())?"يبقى الجيل الآخر كما هو":"اختيارك";
   boolean same=p.matches(state);
   hint.setText(!issue.isEmpty()?issue:same?"مطابق للإعداد الحالي":desc);hint.setTextColor(issue.isEmpty()?sub:hot);
   boolean blocked=!issue.isEmpty();
   hint.setVisibility(!reading&&issue.isEmpty()&&!same&&desc.equals("اختيارك")?8:0);
   apply.setEnabled(!reading&&(blocked||!same));apply.setAlpha(apply.isEnabled()?1f:.58f);
   apply.bind(!reading&&!blocked&&!same,reading?"قراءة…":blocked?(p.readable(state)==null?"إعادة القراءة":"الخيارات"):same?"مطبّق":"اسحب للتطبيق");
   if(reading)hint.setText("جارٍ قراءة الإعدادات…");
   preview.animate().cancel();preview.setAlpha(.55f);preview.animate().alpha(1).setDuration(175).start();
  }
  void reload(){
   if(reading||writing||opened!=this)return;
   reading=true;refresh();final Router r=router;int sessionId=epoch;
   pool.execute(()->{
    Bands.State next=null;
    try{next=Bands.read(r);}catch(Exception ignored){}
    final Bands.State result=next;
    runOnUiThread(()->{
     if(dead||opened!=this||sessionId!=epoch)return;
     reading=false;
     if(result!=null){state=result;grid(1);grid(2);}
     refresh();
     toast(result==null?"تعذّر الاتصال بالراوتر":plan().reason(state).isEmpty()?"تم تحديث الإعدادات":plan().reason(state));
    });
   });
  }
  void attempt(){
   if(reading||writing)return;
   Plan full=plan();String issue=full.reason(state);
   if(issue.isEmpty()){confirm(full,false);return;}
   Plan partial=full.readable(state);
   if(partial==null){reload();return;}
   String msg=issue+"\n";
   for(int k=1;k<=2;k++)if(!full.want[k].isEmpty()&&partial.want[k].isEmpty())msg+="لن يتغير قفل "+Bands.labels[k]+"\n";
   msg+="المتاح الآن: "+shortName(index)+"\n"+partial.preview()+"\nيمكنك إعادة القراءة للاحتفاظ بطلب الدمج الكامل.";
   new AlertDialog.Builder(Main.this).setTitle("تعذّر تطبيق الاختيار كاملًا").setMessage(msg).setNegativeButton("إلغاء",null).setNeutralButton("إعادة القراءة",(d,i)->reload()).setPositiveButton("مراجعة المتاح",(d,i)->confirm(partial,false)).show();
  }
  void restore(){
   if(reading)return;
   String m=prefs.getString("mix0","");
   if(m.isEmpty()){dismiss();restoreRadio(state);return;}
   confirm(new Plan(m,prefs.getString("mix1",""),prefs.getString("mix2","")),true);
  }
  void confirm(Plan p,boolean revert){confirm(p,revert,false);}
  void confirm(Plan p,boolean revert,boolean quick){
   String selectedOperator=amber.observed.operator;
   String issue=p.reason(state);if(!issue.isEmpty()){toast(issue);return;}
   if(p.matches(state)&&!p.keepLTE&&!p.codes().contains(" + ")){matched(p);return;}
   String description=Bands.label(0,p.want[0]);
   for(int k=1;k<3;k++)if(!p.want[k].isEmpty())description+="\n‎"+Bands.label(k,p.want[k]);
   final boolean trial=Legacy.isLegacy(p.want[0])&&p.want[1].isEmpty()&&p.want[2].isEmpty();
   if(trial)description+="\nقد ينقطع الاتصال. أبقِ التطبيق مفتوحًا لمحاولة الاسترجاع عند الفشل.";
   if(p.want[0].equals("Only_5G"))description+="\nيتطلب 5G مستقلًا (SA). قد تفقد الخدمة عند فصل 4G.";
   if(p.want[0].equals("Only_GSM"))description+="\nحماية 2G أضعف.";
   final boolean adaptive=!revert&&(p.codes().contains(" + ")||("Only_5G".equals(p.want[0])&&!p.want[2].isEmpty()));
   if(p.keepLTE)description+="\nيبقى قفل 4G الحالي. إذا لم يتأكد اتصال 5G سنحاول استرجاع الإعداد السابق.";
   else if(adaptive&&!"Only_5G".equals(p.want[0]))description+="\nإذا فشل الدمج، ستُجرّب الترددات المختارة تدريجيًا وقد يبقى 4G وحده.";
   if(p.want[0].equals("LTE_AND_5G"))description+="\nالدمج الفعلي يعتمد على الشبكة.";
   new AlertDialog.Builder(Main.this).setTitle(revert?"استرجاع الإعداد":"تأكيد التغيير").setMessage(trial?description:description+"\nقد ينقطع الإنترنت.").setNegativeButton("إلغاء",null).setPositiveButton("تأكيد",(d,i)->{
    if(!foreground||dead||!active||writing||!visible||page!=0||(quick?opened!=null:opened!=this))return;
    if(!selectedOperator.equals(amber.observed.operator)){toast("تغيّرت الشبكة");return;}
    if(adaptive){if(!quick)dismiss();startSmart(p,state,false);return;}
    if(!quick)dismiss();amber.clear();amber.reading=true;writing=true;stop();switching(p.want[0]);change.setText("جارٍ التطبيق والتحقق…");
    Router r=router;int id=epoch;
    pool.execute(()->{
     String msg;
     try{
      Runnable save=()->{
       Plan prev=p.prior(state);SharedPreferences.Editor editor=prefs.edit();
       for(int j=0;j<3;j++)editor.putString("mix"+j,prev.want[j]);
       if(!editor.commit())throw new IllegalStateException();
      };
      msg=trial?Legacy.run(r,p.want[0],state,save):p.execute(r,state,save);
     }catch(Exception ex){msg="لم يتأكد التغيير. تحقّق من الاتصال والإعدادات.";}
     Bands.State finalState=null;
     try{finalState=Bands.read(r);}catch(Exception ignored){}
     boolean confirmed=finalState!=null&&p.matches(finalState);
     String m=finalState==null?"":finalState.value(0);
     if(!trial&&!p.codes().isEmpty()){
      if(confirmed)msg="حُفظت النطاقات المسموحة\n‎"+p.codes()+"\nالنشط يظهر في الشاشة السوداء";
      else if(msg.startsWith("تم التحقق"))msg="تعذّر تأكيد جميع النطاقات";
     }
     final String saved=m,report=msg;
     runOnUiThread(()->{if(dead||id!=epoch)return;savedMode=saved;if(confirmed)amber.record(p);requested=p.want[0].equals(saved)?saved:"";afterChange();if(foreground)explain("تعديل الشبكة",report);});
    });
   }).show();
  }
 }
 void restoreRadio(Bands.State s){
  ArrayList<String> names=new ArrayList<>();ArrayList<Integer> indices=new ArrayList<>();
  for(int i=0;i<3;i++){
   String saved=prefs.getString("prior"+i,"");if(saved.isEmpty()||!saved.equals(Bands.norm(i,saved))||saved.equals(s.value(i)))continue;
   names.add(Bands.labels[i]+"  ·  "+Bands.label(i,saved));indices.add(i);
  }
  if(names.isEmpty()){toast("لا يوجد تغيير محفوظ لاسترجاعه");return;}
  new AlertDialog.Builder(this).setTitle("استرجاع إعداد").setItems(names.toArray(new String[0]),(d,i)->{
   int k=indices.get(i);confirmRadio(s,k,prefs.getString("prior"+k,""),true);
  }).setNegativeButton("إلغاء",null).show();
 }
 void confirmRadio(Bands.State s,int k,String target,boolean restore){
  if(!s.allowed(k).isEmpty()){explain("تعذّر التغيير",s.allowed(k));return;}
  if(target.equals(s.value(k))){if(k==0){switching(target);savedMode=target;afterChange();}toast("هذا الإعداد مستخدم بالفعل");return;}
  String warning="قد ينقطع الإنترنت إذا لم تتوفر تغطية. ابقَ متصلًا بواي فاي الراوتر للاسترجاع.";
  if(k==0)warning+="\nتغيير الجيل لا يلغي تثبيت النطاقات.";
  if("Only_5G".equals(target))warning+="\nيتطلب تغطية 5G مستقلة.";
  if("Only_GSM".equals(target))warning+="\nحماية 2G أضعف.";
  new AlertDialog.Builder(this).setTitle(restore?"استرجاع":"تأكيد التغيير").setMessage(Bands.label(k,target)+"\n\n"+warning).setNegativeButton("إلغاء",null).setPositiveButton("تطبيق",(dlg,i)->{
   if(writing||!active||!foreground||!visible)return;
   writing=true;stop();switching(k==0?target:s.value(0));change.setText("جارٍ التطبيق والتحقق…");
   Router r=router;int id=epoch;
   pool.execute(()->{
    String message;
    try{
     message=Bands.apply(r,s,k,target,()->{
      if(!restore){
       String key="prior"+k;
       String prev=prefs.getString(key,"");
       if(k==0||prev.isEmpty()||prev.equals(s.value(k))){
        if(!prefs.edit().putString(key,s.value(k)).commit())throw new IllegalStateException();
       }
      }
     });
     if(!restore&&k==0&&message.startsWith("تم التحقق"))prefs.edit().remove("exclusiveKind").apply();
    }catch(Exception ex){message="تعذّر تأكيد النتيجة. اتصل بواي فاي الراوتر وتحقق من الإعداد قبل تكرار الطلب.";}
    final String msg=message;String actual="";try{actual=Bands.read(r).value(0);}catch(Exception ignored){}final String confirmed=actual;
    runOnUiThread(()->{if(dead||id!=epoch)return;savedMode=confirmed;afterChange();if(foreground){if(k==0&&target.equals(confirmed))toast("حُفظ الإعداد • جارٍ فحص الاتصال");else explain(Bands.labels[k],msg);}});
   });
  }).show();
 }
 void login(){
  if(busy||bio!=null&&bio.running())return;stop();
  String pass=pw.getText().toString();if(pass.isEmpty()){pw.setError("أدخل كلمة المرور");return;}
  if(!pass.equals(pass.trim())||pass.matches(".*[٠-٩۰-۹].*")){
   reveal.setChecked(false);
   new android.app.AlertDialog.Builder(this).setTitle("راجع كلمة المرور").setMessage("فيها أرقام عربية أو مسافات على الأطراف. تبي ترسلها كما كتبتها؟").setPositiveButton("إرسال كما هي",(d,i)->submit(pass)).setNegativeButton("تعديل",null).show();return;
  }
  submit(pass);
 }
 void submit(String pass){submit(pass,bio!=null&&!bio.saved()&&remember.isChecked());}
 void submit(String pass,boolean save){
  if(busy)return;
  ((android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(pw.getWindowToken(),0);reveal.setChecked(false);lock(true);status.setText("جارٍ التحقق من الراوتر…");
  Router candidate=new Router();
  pool.execute(()->{
   try{boolean ok=candidate.login(pass);
    runOnUiThread(()->{if(dead)return;lock(false);
     if(!ok){status.setText(candidate.note);pw.requestFocus();return;}
     pw.setText("");status.setText("");
     router=candidate;active=true;dashboard();
     if(bio!=null)remember.setChecked(false);
     if(save&&foreground&&bio!=null)bio.prompt(pass);
    });
   }catch(Exception e){
    final String reason=candidate.reason(e);
    runOnUiThread(()->{if(dead)return;lock(false);status.setText(reason);});
   }
  });
 }
 final ArrayList<Sample> batch=new ArrayList<>();
 Atlas atlas;
 protected void onActivityResult(int code,int result,Intent data){
  super.onActivityResult(code,result,data);
  if(code==82&&result==RESULT_OK&&data!=null&&data.getData()!=null&&"content".equals(data.getData().getScheme()))atlas.directory.load(data.getData(),"");
  if(code==902)speed.onVpnResult(result==RESULT_OK);
 }
SharedPreferences prefs;boolean alerts;
 public void onRequestPermissionsResult(int code,String[] names,int[] results){
  if(code==71&&(page==2)&&visible)atlas.start(false);
 }
 void cycleSpan(){
  plot.span=plot.span==24?60:plot.span==60?120:24;prefs.edit().putInt("span",plot.span).apply();plot.invalidate();
  span.setText("الرسم  ·  "+plot.span+" قراءة");plotLabel.setText("RSRP   •   dBm     /     "+Math.min(samples.size(),plot.span)+" من "+plot.span);
  if(page==1)renderStats();
 }
 void chooseInterval(){
  int[] times={3,5,10,30};
  new AlertDialog.Builder(this).setTitle("فاصل التحديث").setItems(new String[]{"٣ ثوانٍ","٥ ثوانٍ","١٠ ثوانٍ","٣٠ ثانية"},(dlg,i)->{
   delay=times[i];prefs.edit().putInt("delay",delay).apply();interval.setText("فاصل قراءة الإشارة  ·  "+delay+" ث");if(!busy)schedule();
  }).show();
 }
 void copy(){
  if(last==null){toast("لا توجد قراءة حديثة");return;}
  android.content.ClipboardManager cm=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
  cm.setPrimaryClip(ClipData.newPlainText("MC801A",last.summary()));toast("نُسخ الملخص");
 }
 void toggle(){
  paused=!paused;pause.setText(paused?"استئناف":"إيقاف");
  if(paused){atlas.clear();stop();live.setText("متوقف");}
  else if(!busy)poll();
 }
 void schedule(){stop();if(!writing&&visible&&!paused&&foreground&&!dead)timer.postDelayed(()->poll(),SystemClock.elapsedRealtime()<fastUntil?2000:delay*1000);}
 void poll(){
  if(writing||busy||!visible||!foreground||dead)return;
  stop();lock(true);int token=epoch;Router r=router;
  if(last==null)live.setText("جارٍ التحديث");
  pool.execute(()->{
   try{
    JSONObject data=r.read();
    Sample sample=new Sample(data);
    if(sample.raw.isEmpty()&&!sample.present[0]&&!sample.present[1]&&sample.note.trim().isEmpty())throw new java.net.ProtocolException();
    runOnUiThread(()->{if(dead||token!=epoch)return;lock(false);
     if(!foreground)return;
     if(data.length()==0||(!sample.present[0]&&!sample.present[1]&&sample.raw.isEmpty()))problem("لا توجد قياسات");
     else {render(sample);if(page==2)atlas.read(data,sample);}schedule();
    });
   }catch(Exception e){
    runOnUiThread(()->{if(dead||token!=epoch)return;lock(false);problem("تعذّر الاتصال");schedule();});
   }
  });
 }
 void problem(String s){atlas.clear();String info=savedMode.isEmpty()?requested:savedMode;clearScreen(s);heroMessage(s,info.isEmpty()?"":Bands.label(0,info));live.setText("غير متصل");renderStats();note.setVisibility(0);note.setText(s+" • "+(active?"تحقق من شبكة الراوتر":"جرّب تسجيل الدخول"));}
 protected void onResume(){super.onResume();foreground=true;if(prefs!=null&&prefs.contains("smartReport")){explain("نتيجة الفحص",prefs.getString("smartReport",""));prefs.edit().remove("smartReport").apply();}if(visible&&(page==2))atlas.start(false);if(visible&&!paused&&!busy)poll();}
 protected void onPause(){if(smart!=null)smart.cancel();speed.cancel();atlas.stop();foreground=false;reveal.setChecked(false);stop();super.onPause();}
 protected void onStop(){if(bio!=null)bio.cancel();super.onStop();}
 protected void onDestroy(){dead=true;speed.exec.shutdownNow();atlas.close();if(scanDialog!=null)scanDialog.dismiss();if(smart!=null){smart.cancel();pool.execute(router::clear);pool.shutdown();}else{pool.shutdownNow();router.clear();}super.onDestroy();}
}
