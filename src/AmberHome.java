package local.mc;

import android.content.Context;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import java.util.TreeSet;

/** Coordinates use a 400 x 740 portrait grid. No measured text children. */
final class AmberHome extends FrameLayout {
 interface Host {void menu();void details();void apply(Plan p);default void smart(){}default void thorough(){}}
 final Host host;
 final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
 final TreeSet<Integer> lte=new TreeSet<>(),nr=new TreeSet<>();
 final Observed observed=new Observed();
 boolean cleared;
 String verified="",verifiedMode="";
 void record(Plan p){verified=p.codes();verifiedMode=p.want[0];invalidate();}
 static final int black=0xff17120f, amber=0xffff9a00;
 final View[] buttons=new View[4];
 final View slide,details;
 Sample sample;
 boolean active,reading,drag,paused;
 String message="…";
 float progress;
 final Typeface heavy=Typeface.create("sans-serif-black",Typeface.NORMAL);
 final Typeface italic=Typeface.create("sans-serif-black",Typeface.ITALIC);
 AmberHome(Context context,Host host){
  super(context);this.host=host;setWillNotDraw(false);setLayoutDirection(LAYOUT_DIRECTION_LTR);
  hit("الإعدادات",8,5,72,51,host::menu);
  details=hit("تفاصيل الإشارة",6,65,388,269,host::details);
  hit("مسح",20,370,79,86,()->{cleared=true;clear();});
  hit("الدمج الذكي",89,2,172,51,host::smart).setOnLongClickListener(v->{host.thorough();return true;});

  for(int i=0;i<4;i++){
   final int g=i+2;
   buttons[i]=hit("ترددات "+g+"G",20+i%2*182,462+i/2*89,177,84,()->openPicker(g));
  }
  slide=hit("اسحب للتطبيق",20,649,360,74,this::submit);
  slide.setOnTouchListener((v,e)->{
   float h=v.getHeight(),w=v.getWidth(),x=e.getX();
   switch(e.getActionMasked()){
    case MotionEvent.ACTION_DOWN:
     drag=x>=w-h&&ready();
     if(drag)v.getParent().requestDisallowInterceptTouchEvent(true);
     return true;
    case MotionEvent.ACTION_MOVE:
    case MotionEvent.ACTION_UP:
     if(!drag)return true;
     progress=SlideRule.progress(w-x,(int)w,(int)h);invalidate();
     if(e.getActionMasked()==MotionEvent.ACTION_UP){
      boolean ok=SlideRule.completed(progress,e.getY(),(int)h);
      cancelDrag();if(ok)v.performClick();
     }
     return true;
    default:cancelDrag();return true;
   }
  });
  clear();installMenu();installPicker();
 }
 void cancelDrag(){drag=false;progress=0;requestDisallowInterceptTouchEvent(false);invalidate();}
 View hit(String name,int x,int y,int w,int h,Runnable act){
  View v=new View(getContext());v.setContentDescription(name);v.setFocusable(true);
  v.setTag(new Rect(x,y,x+w,y+h));v.setOnClickListener(t->{t.performHapticFeedback(1);act.run();});
  addView(v);return v;
 }
 @Override protected void onLayout(boolean changed,int l,int t,int r,int b){
  float sx=getWidth()/400f,sy=getHeight()/740f;
  for(int i=0;i<getChildCount();i++){
   View v=getChildAt(i);Rect a=(Rect)v.getTag();
   v.layout(Math.round(a.left*sx),Math.round(a.top*sy),Math.round(a.right*sx),Math.round(a.bottom*sy));
  }
 }
 // Saudi mobile spectrum reference, separate from serving cell telemetry.
 static final int[][] catalog={{},{},{28,20,8,3,1,40,41,38},{28,20,8,3,1,40,41,78,77}};
 final TreeSet<Integer> draft=new TreeSet<>();
 final java.util.ArrayList<Integer> list=new java.util.ArrayList<>();
 int picker,legacy,pickStart,firstKey;
 final View[] picks=new View[12];
 View accept,advance;
 String badge(int g){
  if(g<4)return legacy==g?"✓":"";
  java.util.ArrayList<String> codes=new java.util.ArrayList<>();
  for(int n:g==4?lte:nr)codes.add((g==4?"B":"n")+n);
  if(codes.size()>4)return codes.size()+" نطاقات";
  return String.join(" + ",codes);
 }
 void installPicker(){
  pickStart=getChildCount();
  hit("إلغاء",0,0,400,740,()->openPicker(0));
  hit("إغلاق",25,115,56,55,()->openPicker(0));
  advance=hit("التالي",280,164,96,45,()->{firstKey=firstKey+12>=list.size()?0:firstKey+12;syncPicker();});
  for(int i=0;i<12;i++){
   final int j=i;
   picks[i]=hit("",34+i%3*112,213+i/3*72,108,68,()->{
    if(firstKey+j>=list.size()||!active)return;
    int n=list.get(firstKey+j);
    if(!draft.remove(n))draft.add(n);
    syncPicker();
   });
  }
  accept=hit("حفظ الاختيار",38,533,324,63,this::savePicker);
  openPicker(0);
 }
 void openPicker(int g){
  if(g==2||g==3){
   if(!active){android.widget.Toast.makeText(getContext(),"سجّل الدخول",0).show();return;}
   if(reading)return;
   cancelDrag();lte.clear();nr.clear();legacy=legacy==g?0:g;
   refresh();return;
  }
  cancelDrag();picker=g;firstKey=0;draft.clear();list.clear();
  if(g==0){menu(false);return;}
  for(int n:catalog[g-2])list.add(n);
  if(g>=4){
   for(int n:observed.values(g==4))if(!list.contains(n))list.add(n);
   draft.addAll(g==4?lte:nr);
  }
  for(int i=0;i<getChildCount();i++)getChildAt(i).setVisibility(i>=pickStart?VISIBLE:GONE);
  syncPicker();
 }
 String bandName(int n){return (picker==5?"n":"B")+n;}
 String frequency(int n){
  String[] parts=Network.show(""+n,picker==5?"n":"B").split("   ·   ");
  return parts.length==2?parts[1]:"";
 }
 void syncPicker(){
  advance.setVisibility(list.size()>12?VISIBLE:GONE);
  for(int i=0;i<12;i++){
   View v=picks[i];int k=i+firstKey;
   v.setVisibility(k<list.size()?VISIBLE:GONE);
   if(k>=list.size())continue;
   int n=list.get(k);
   v.setEnabled(active);v.setSelected(draft.contains(n));
   v.setContentDescription(bandName(n)+" "+frequency(n));
  }
  accept.setContentDescription(!active?"إغلاق":"حفظ الاختيار");
  invalidate();
 }
 void savePicker(){
  if(active&&!reading){
   {
    legacy=0;TreeSet<Integer> target=picker==4?lte:nr;
    target.clear();target.addAll(draft);
   }
  }
  openPicker(0);
 }
 void drawPicker(Canvas c){
  c.drawColor(0x900f0905);
  grad(100,519,0xfffffdfa,0xffe7dfd7,0xfffaf7f4);rect(c,18,100,364,519,28);
  key(c,35,121,40,34,13,false);label(c,"×",55,138,23,36);
  label(c,"ترددات ‎"+picker+"G",228,140,23,260);
  label(c,"الأخضر مرصود",200,186,14,218);
  if(list.size()>12)label(c,"التالي",332,185,13,62);
  for(int i=0;i<12&&i+firstKey<list.size();i++){
   int n=list.get(i+firstKey),x=38+i%3*112,y=215+i/3*72;
   key(c,x,y,100,60,15,draft.contains(n));
   label(c,bandName(n),x+50,y+19,20,77);label(c,frequency(n),x+50,y+43,13,91);
   if(observed.seen.contains(bandName(n))){fill(0xff078354);c.drawCircle(x+87,y+12,4,pen);}
  }
  key(c,38,536,324,55,18,true);
  label(c,!active?"إغلاق":"حفظ الاختيار",200,563,18,300);
 }
 String liveText(){if(cleared||paused)return "";
  if(sample!=null&&!sample.inferred&&("2G".equals(sample.gen)||"3G".equals(sample.gen)))return sample.gen;
  return String.join(" + ",observed.live);}
 void update(Sample s,String msg,boolean logged){
  sample=s;message=msg;active=logged;cleared=false;
  if(s!=null&&!s.configured.isEmpty()&&!verifiedMode.equals(s.configured))verified="";
  if(observed.accept(s)||!logged){
   verified="";
   lte.clear();nr.clear();legacy=0;
   if(picker!=0&&logged)openPicker(0);
  }
  String desc=s==null?msg:s.mode;
  if(s!=null)for(int i=0;i<2;i++)if(s.present[i])desc+=" "+Readout.field(s,0,i)+" "+Readout.field(s,2,i)+" "+Readout.field(s,1,i);
  details.setContentDescription(desc);refresh();
 }
 void clear(){legacy=0;lte.clear();nr.clear();refresh();}
 String combo(){
  if(legacy!=0)return legacy+"G";
  StringBuilder s=new StringBuilder();
  for(int n:lte){if(s.length()>0)s.append(" + ");s.append("B").append(n);}
  for(int n:nr){if(s.length()>0)s.append(" + ");s.append("n").append(n);}
  return s.toString();
 }
 boolean ready(){return active&&sample!=null&&!reading&&(legacy!=0||!lte.isEmpty()||!nr.isEmpty());}
 void refresh(){
  for(int i=0;i<4;i++){
   buttons[i].setSelected(!badge(i+2).isEmpty());
   buttons[i].setEnabled(!reading);
   buttons[i].setContentDescription((i<2?"":"ترددات ")+(i+2)+"G "+badge(i+2));
  }
  requestLayout();slide.setEnabled(ready());slide.setContentDescription("تطبيق "+combo());
  if(!ready()&&drag)cancelDrag();invalidate();
 }
 void submit(){if(ready())host.apply(Plan.choice(legacy!=0?legacy-1:nr.isEmpty()?3:lte.isEmpty()?5:4,lte,nr));}
 void fill(int c){pen.reset();pen.setAntiAlias(true);pen.setColor(c);}
 void grad(float y,float h,int...colors){fill(Color.WHITE);pen.setShader(new LinearGradient(0,y,0,y+h,colors,null,Shader.TileMode.CLAMP));}
 void rect(Canvas c,float x,float y,float w,float h,float r){c.drawRoundRect(x,y,x+w,y+h,r,r,pen);}
 void text(Canvas c,String s,float x,float y,float size,float width,int color,Typeface face){
  if(s==null||s.isEmpty())return;
  fill(color);pen.setTypeface(face);pen.setTextAlign(Paint.Align.CENTER);pen.setTextSize(size);
  float length=pen.measureText(s);
  if(length>width)pen.setTextSize(size*width/length);
  c.drawText(s,x,y-(pen.ascent()+pen.descent())/2,pen);
 }
 void label(Canvas c,String s,float x,float y,float z,float w){text(c,s,x,y,z,w,black,Typeface.DEFAULT_BOLD);}
 void key(Canvas c,float x,float y,float w,float h,float r,boolean on){
  for(int k=1;k<=6;k++){
   fill(on?0x0eff8500:0x06000000);rect(c,x-k,y+4-k,w+k*2,h+2*k,r+k);
  }
  fill(0x18000000);rect(c,x-2,y+3,w+4,h+4,r+2);
  fill(on?0xffbb5100:0xffac9f95);rect(c,x,y+3,w,h,r);
  if(on)grad(y,h,0xffffec94,0xffffad0e,0xffff9400,0xffffbf33);
  else grad(y,h,0xffffffff,0xfff9f5f1,0xffe6dfd9,0xfffcfaf7);
  rect(c,x,y,w,h,r);
  fill(0xcaffffff);pen.setStrokeWidth(1.6f);pen.setStyle(Paint.Style.STROKE);rect(c,x+1,y+1,w-2,h-2,r);
 }
 void generation(Canvas c,int i,float x){
  boolean on=sample!=null&&sample.present[i]&&!sample.inferred&&!paused;
  int tone=on?black:0xffa79d93;
  String title=i==0?"4G":"5G";
  fill(on?0x33e57808:0x22857e74);pen.setTypeface(italic);pen.setTextAlign(Paint.Align.CENTER);pen.setTextSize(86);
  c.drawText(title,x,191,pen);
  if(on)grad(117,74,0xffffc343,0xffff9200,0xffc75200);else fill(tone);
  pen.setTypeface(italic);pen.setTextAlign(Paint.Align.CENTER);pen.setTextSize(86);c.drawText(title,x,187,pen);
  String f=on?Readout.field(sample,2,i):"";
  if(!f.equals("—"))text(c,f,x,242,20,168,tone,Typeface.DEFAULT_BOLD);
 }
 boolean menuVisible;
 int overlayStart;
 final String[] items={"الشبكة والترددات","الإشارة والسجل","السرعة","الموقع","الأدوات","تحديث"};
 java.util.function.IntConsumer choose;
 void installMenu(){
  overlayStart=getChildCount();
  hit("إغلاق القائمة",0,0,400,740,()->menu(false));
  hit("إغلاق",24,83,64,56,()->menu(false));
  for(int i=0;i<items.length;i++){
   final int id=i;
   hit(items[i],i%2==0?206:38,150+i/2*103,156,94,()->{
    menu(false);if(choose!=null)choose.accept(id);
   });
  }
  menu(false);
 }
 void menu(boolean open){
  cancelDrag();menuVisible=open;picker=0;
  for(int i=0;i<getChildCount();i++)getChildAt(i).setVisibility((open?i>=overlayStart&&(pickStart==0||i<pickStart):i<overlayStart)?VISIBLE:GONE);
  refresh();
 }
 void icon(Canvas c,int id,float x,float y){
  c.save();c.translate(x,y);
  fill(0xffffaa17);c.drawCircle(0,0,18,pen);
  fill(black);pen.setStrokeWidth(2.3f);pen.setStrokeCap(Paint.Cap.ROUND);pen.setStyle(Paint.Style.STROKE);
  switch(id){
   case 0:for(int i=0;i<4;i++)c.drawLine(-8+i*5,7,-8+i*5,3-i*4,pen);break;
   case 1:c.drawLines(new float[]{-11,0,-5,0,-5,0,-2,-8,-2,-8,2,8,2,8,5,0,5,0,11,0},pen);break;
   case 2:c.drawArc(-10,-7,10,13,180,180,false,pen);c.drawLine(0,3,5,-2,pen);c.drawLine(-8,7,8,7,pen);break;
   case 3:Path pin=new Path();pin.moveTo(0,10);pin.cubicTo(-19,-15,19,-15,0,10);c.drawPath(pin,pen);c.drawCircle(0,-3,2,pen);break;
   case 4:for(int i=-1;i<=1;i++){c.drawLine(-9,i*6,9,i*6,pen);c.drawCircle(i==0?4:-4,i*6,2,pen);}break;
   default:c.drawArc(-8,-8,8,8,-45,300,false,pen);c.drawLine(6,-6,6,-11,pen);c.drawLine(6,-6,1,-6,pen);
  }
  c.restore();
 }
 void drawMenu(Canvas c){
  c.drawColor(0x850f0905);
  fill(0x55000000);rect(c,17,80,366,400,30);
  grad(75,395,0xfffffcf9,0xffe6ddd5,0xfff9f5f1);rect(c,18,75,364,395,28);
  key(c,36,94,41,35,13,false);
  label(c,"×",56,110,23,36);
  label(c,"نبض",318,108,27,76);
  fill(0xffff8500);rect(c,297,129,44,3,2);
  for(int i=0;i<items.length;i++){
   int x=i%2==0?206:38,y=150+i/2*103;
   key(c,x,y,156,89,19,false);
   icon(c,i,x+78,y+28);label(c,items[i],x+78,y+64,16,142);
  }
 }
 void display(Canvas c,String s){
  key(c,24,377,66,70,17,false);label(c,"مسح",57,412,16,56);
  grad(375,76,0xff0f0c0a,0xff30231a,0xff15100d);rect(c,100,375,277,76,18);
  if(cleared)return;
  if(s.isEmpty()){text(c,"لا توجد قراءة مؤكدة",238,413,19,249,0xffffbf48,Typeface.DEFAULT_BOLD);return;}
  if(s.length()>14){
   String[] parts=s.split(" [+] ");
   int split=(parts.length+1)/2;
   for(int row=0;row<2;row++){
    String line=String.join(" + ",java.util.Arrays.copyOfRange(parts,row==0?0:split,row==0?split:parts.length));
    text(c,line,238,397+row*31,21,250,0xffffc018,Typeface.DEFAULT_BOLD);
   }
   return;
  }
  text(c,s,238,413,31,250,0xffffc018,Typeface.create("monospace",Typeface.BOLD));
  if(s.length()<14){
   fill(0xcf21150e);pen.setStrokeWidth(1.1f);
   for(int i=114;i<364;i+=4)c.drawLine(i,393,i,433,pen);
   for(int i=393;i<=433;i+=4)c.drawLine(114,i,364,i,pen);
  }
 }
 @Override protected void onDraw(Canvas c){
  super.onDraw(c);c.save();c.scale(getWidth()/400f,getHeight()/740f);
  grad(0,740,0xfffaf7f4,0xfffffdfb,0xffffead1,0xffeee8e3);c.drawRect(0,0,400,740,pen);
  grad(0,55,0xffffffff,0xffe8e1dc,0xffffffff);rect(c,-5,-16,410,71,22);
  key(c,17,9,49,34,12,false);
  for(int i=0;i<3;i++){fill(black);pen.setStrokeWidth(2);c.drawLine(31,19+i*7,52,19+i*7,pen);c.drawCircle(i==1?37:46,19+i*7,3,pen);}
  key(c,96,8,158,38,14,true);label(c,"الدمج الذكي",175,27,18,145);label(c,"نبض",319,25,30,80);
  fill(0xffff8000);pen.setStrokeWidth(3);pen.setStrokeCap(Paint.Cap.ROUND);
  c.drawLines(new float[]{353,29,361,29,361,29,366,17,366,17,374,34,374,34,379,25,379,25,387,25},pen);
  if(sample!=null&&(sample.present[0]||sample.present[1])){
   generation(c,0,103);generation(c,1,297);
   grad(115,165,0x00b89974,0xffc6b9ac,0x00b89974);rect(c,199,115,2,165,1);
   String status=paused?"القراءة متوقفة":sample.inferred?"قراءة تقديرية":observed.name();
   text(c,status,200,verified.isEmpty()&&observed.extra.isEmpty()?316:276,17,315,black,heavy);
   if(!verified.isEmpty())label(c,"آخر حفظ   ‎"+verified,200,304,16,357);
   if(!observed.extra.isEmpty())label(c,"غير مؤكّد   ‎"+String.join(" + ",observed.extra),200,329,14,355);
  }else if(sample!=null&&("2G".equals(sample.gen)||"3G".equals(sample.gen))){
   text(c,sample.gen,200,190,90,305,0xffe57900,italic);
   label(c,observed.name(),200,295,17,310);
  }else label(c,sample==null?message:sample.mode,200,201,24,347);
  grad(350,390,0xfff7f3f0,0xffdad3ce,0xfffcfbfa,0xffe5dfd9);rect(c,7,349,386,387,24);
  fill(0x0c77665a);for(int j=365;j<720;j+=3)c.drawLine(15,j,385,j,pen);
  for(int x:new int[]{17,383})for(int y:new int[]{368,717}){
   grad(y-5,10,Color.WHITE,0xff746d67,0xffeee7dc);c.drawCircle(x,y,4,pen);
   fill(0xff675f56);c.drawLine(x-2,y,x+2,y,pen);c.drawLine(x,y-2,x,y+2,pen);
  }
  display(c,liveText());
  for(int i=0;i<4;i++){
   int g=i+2,x=22+i%2*182,y=465+i/2*89;
   String value=badge(g);
   key(c,x,y,174,77,19,!value.isEmpty());
   if(g<4){label(c,g+"G",x+87,y+38,28,150);continue;}
   label(c,"ترددات ‎"+g+"G",x+87,y+(value.isEmpty()?38:25),20,150);
   if(!value.isEmpty())label(c,value,x+87,y+54,14,155);
  }
  grad(652,65,0xff948982,0xffebe6e2,0xfffdfaf8,0xffb6ada6);rect(c,23,653,354,64,32);
  text(c,reading?"جارٍ التحقق":!active?"قراءة فقط":legacy>0?"اسحب لتجربة ‎"+legacy+"G":"اسحب للتطبيق",187,684,20,190,ready()?black:0xff746a62,Typeface.DEFAULT_BOLD);
  fill(ready()?0xffe57100:0xff9e948c);pen.setStrokeWidth(3);
  for(int j=0;j<3;j++){int x=44+j*10;c.drawLine(x,684,x+7,676,pen);c.drawLine(x,684,x+7,692,pen);}
  float x=312-282*progress;
  key(c,x,659,57,49,16,ready());fill(ready()?0xffb15500:0xff99938d);pen.setStrokeWidth(2);
  for(int j=0;j<6;j++)c.drawLine(x+11,670+j*5,x+46,670+j*5,pen);
  if(menuVisible)drawMenu(c);else if(picker!=0)drawPicker(c);
  c.restore();
 }
}
