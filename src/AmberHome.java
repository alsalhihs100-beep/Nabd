package local.mc;

import android.content.Context;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import java.util.TreeSet;

/** Coordinates use a 400 x 740 portrait grid. No measured text children. */
final class AmberHome extends FrameLayout {
 interface Host {void menu();void details();void apply(Plan p);}
 final Host host;
 final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
 final TreeSet<Integer> lte=new TreeSet<>(),nr=new TreeSet<>();
 static final int[] bands={1,3,8,28,41,78};
 static final int black=0xff17120f, amber=0xffff9a00;
 final View[] buttons=new View[6];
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
  hit("مسح",8,345,94,55,this::clear);
  hit("كل النطاقات",298,345,94,55,host::menu);
  for(int i=0;i<6;i++){
   final int k=i;
   buttons[i]=hit(code(i),21+i%3*122,468+i/3*87,114,82,()->toggle(k));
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
  clear();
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
 String code(int i){return (i<3?"B":"n")+bands[i];}
 boolean selected(int i){return (i<3?lte:nr).contains(bands[i]);}
 void update(Sample s,String msg,boolean logged){
  sample=s;message=msg;active=logged;
  String desc=s==null?msg:s.mode;
  if(s!=null)for(int i=0;i<2;i++)if(s.present[i])desc+=" "+Readout.field(s,0,i)+" "+Readout.field(s,2,i)+" "+Readout.field(s,1,i);
  details.setContentDescription(desc);refresh();
 }
 void clear(){lte.clear();nr.clear();refresh();}
 void toggle(int i){
  if(!active||reading)return;
  TreeSet<Integer> set=i<3?lte:nr;
  if(!set.remove(bands[i]))set.add(bands[i]);
  refresh();
 }
 String combo(){
  StringBuilder s=new StringBuilder();
  for(int i=0;i<6;i++)if(selected(i)){if(s.length()>0)s.append(" + ");s.append(code(i));}
  return s.toString();
 }
 boolean ready(){return active&&!reading&&(!lte.isEmpty()||!nr.isEmpty());}
 void refresh(){
  for(int i=0;i<6;i++){buttons[i].setSelected(selected(i));buttons[i].setEnabled(active&&!reading);}
  slide.setEnabled(ready());slide.setContentDescription("تطبيق "+combo());
  if(!ready())cancelDrag();invalidate();
 }
 void submit(){if(ready())host.apply(Plan.choice(nr.isEmpty()?3:lte.isEmpty()?5:4,lte,nr));}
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
 void lens(Canvas c,int i,float x,float y){
  c.save();c.translate(x,y);
  Path a=new Path();a.moveTo(49,21);a.lineTo(207,1);a.quadTo(218,0,214,12);
  a.lineTo(169,138);a.quadTo(167,146,155,147);a.lineTo(9,166);
  a.quadTo(-3,167,1,154);a.lineTo(39,31);a.quadTo(42,22,49,21);
  for(int j=1;j<=9;j++){
   fill(0x0fff8100);c.save();c.translate(0,5+j);c.drawPath(a,pen);c.restore();
  }
  fill(0x35bb5500);c.translate(0,6);c.drawPath(a,pen);c.translate(0,-6);
  fill(Color.WHITE);pen.setShader(new LinearGradient(23,0,139,160,new int[]{0xfafff3d6,0xcfffc377,0xcaff9900,0xeaffb32c,0xffffe4a1},null,Shader.TileMode.CLAMP));
  c.drawPath(a,pen);fill(0xffff8700);pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(2.5f);c.drawPath(a,pen);
  c.save();c.scale(.966f,.958f,108,82);pen.setColor(0xbfffffff);pen.setStrokeWidth(1.4f);c.drawPath(a,pen);c.restore();
  c.save();c.clipPath(a);
  fill(Color.WHITE);pen.setShader(new LinearGradient(25,44,38,79,0x7fffffff,0x00ffffff,Shader.TileMode.CLAMP));
  c.drawRect(0,0,220,160,pen);c.restore();
  String band=Readout.field(sample,0,i);
  text(c,band.equals("—")||band.equals("غير متاح")?(i==0?"4G":"5G"):band,118,56,46,121,black,italic);
  text(c,Readout.field(sample,2,i),106,93,18,132,black,italic);
  text(c,Readout.field(sample,1,i),93,119,23,128,black,italic);
  c.restore();
 }
 void display(Canvas c,String s){
  grad(398,59,0xff0f0c0a,0xff30231a,0xff15100d);rect(c,23,398,354,59,18);
  if(s.isEmpty()){text(c,active?"اختر الترددات":"قراءة فقط",200,427,19,300,0xffffbf48,Typeface.DEFAULT_BOLD);return;}
  text(c,s,200,427,34,314,0xffffc018,Typeface.create("monospace",Typeface.BOLD));
  fill(0xcf21150e);pen.setStrokeWidth(1.15f);
  for(int i=51;i<350;i+=4)c.drawLine(i,406,i,448,pen);
  for(int i=406;i<=448;i+=4)c.drawLine(51,i,350,i,pen);
 }
 @Override protected void onDraw(Canvas c){
  super.onDraw(c);c.save();c.scale(getWidth()/400f,getHeight()/740f);
  grad(0,740,0xfffaf7f4,0xfffffdfb,0xffffead1,0xffeee8e3);c.drawRect(0,0,400,740,pen);
  grad(0,55,0xffffffff,0xffe8e1dc,0xffffffff);rect(c,-5,-16,410,71,22);
  key(c,17,9,49,34,12,false);
  for(int i=0;i<3;i++){fill(black);pen.setStrokeWidth(2);c.drawLine(31,19+i*7,52,19+i*7,pen);c.drawCircle(i==1?37:46,19+i*7,3,pen);}
  label(c,"MC801A",185,28,17,142);label(c,"نبض",319,25,30,80);
  fill(0xffff8000);pen.setStrokeWidth(3);pen.setStrokeCap(Paint.Cap.ROUND);
  c.drawLines(new float[]{353,29,361,29,361,29,366,17,366,17,374,34,374,34,379,25,379,25,387,25},pen);
  label(c,sample==null?message:paused?"قراءة متوقفة":sample.inferred?"قراءة تقديرية":"الاتصال الحالي",200,78,19,316);
  if(sample!=null){
   boolean both=sample.present[0]&&sample.present[1];
   label(c,both?"5G + 4G":sample.mode,200,111,32,340);
   fill(0xffff8700);rect(c,178,134,44,4,2);
   if(both){lens(c,0,26,138);lens(c,1,156,176);}
   else if(sample.present[0]||sample.present[1])lens(c,sample.present[0]?0:1,93,157);
   else label(c,sample.legacyBand,200,225,24,338);
   if(!paused&&!sample.inferred&&(sample.present[0]||sample.present[1])){fill(0xff079c49);c.drawCircle(278,78,6,pen);}
  }else label(c,"تحديث",200,215,19,260);
  grad(350,390,0xfff7f3f0,0xffdad3ce,0xfffcfbfa,0xffe5dfd9);rect(c,7,349,386,387,24);
  fill(0x0c77665a);for(int j=365;j<720;j+=3)c.drawLine(15,j,385,j,pen);
  for(int x:new int[]{17,383})for(int y:new int[]{368,717}){
   grad(y-5,10,Color.WHITE,0xff746d67,0xffeee7dc);c.drawCircle(x,y,4,pen);
   fill(0xff675f56);c.drawLine(x-2,y,x+2,y,pen);c.drawLine(x,y-2,x,y+2,pen);
  }
  key(c,24,359,69,27,13,false);label(c,"مسح",58,373,14,59);
  label(c,"الدمج الجديد",200,373,21,184);label(c,"المزيد",345,373,15,72);
  display(c,combo());
  for(int i=0;i<6;i++){
   int x=23+i%3*122,y=470+i/3*87;
   key(c,x,y,110,73,19,selected(i));
   label(c,code(i),x+55,y+25,26,90);
   String[] parts=Network.show(""+bands[i],i<3?"B":"n").split("   ·   ");
   if(parts.length>1)text(c,parts[1],x+55,y+53,15,98,black,Typeface.DEFAULT);
  }
  grad(652,65,0xff948982,0xffebe6e2,0xfffdfaf8,0xffb6ada6);rect(c,23,653,354,64,32);
  text(c,reading?"جارٍ التحقق":!active?"قراءة فقط":"اسحب للتطبيق",187,684,20,190,ready()?black:0xff746a62,Typeface.DEFAULT_BOLD);
  fill(ready()?0xffe57100:0xff9e948c);pen.setStrokeWidth(3);
  for(int j=0;j<3;j++){int x=44+j*10;c.drawLine(x,684,x+7,676,pen);c.drawLine(x,684,x+7,692,pen);}
  float x=312-282*progress;
  key(c,x,659,57,49,16,ready());fill(ready()?0xffb15500:0xff99938d);pen.setStrokeWidth(2);
  for(int j=0;j<6;j++)c.drawLine(x+11,670+j*5,x+46,670+j*5,pen);
  c.restore();
 }
}
