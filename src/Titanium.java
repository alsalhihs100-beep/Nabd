package local.mc;
import android.graphics.*;
import android.view.*;
import android.widget.LinearLayout;
import android.view.accessibility.AccessibilityNodeInfo;

/** Live radio controls. A press proposes a change, only a new reading lights the key. */
final class Titanium extends LinearLayout {
 final Rocker[] keys=new Rocker[2];
 Titanium(Main m){
  super(m);
  setGravity(Gravity.CENTER);setLayoutDirection(LAYOUT_DIRECTION_LTR);
  for(int i=0;i<2;i++)addView(keys[i]=new Rocker(m,i),new LayoutParams(0,-1,1));
 }
 void show(Sample s){for(Rocker k:keys)k.bind(s);}
 static final class Rocker extends View {
  final Main m;final int i;
  final Paint p=new Paint(3);
  final RectF box=new RectF();
  boolean on;
  String band="",level="",frequency="";
  Rocker(Main m,int index){
   super(m);this.m=m;i=index;
   setFocusable(true);
   setOnClickListener(v->{performHapticFeedback(1);m.toggleRadio(i);});
   setOnLongClickListener(v->{m.plot.filter=i;m.chartTitle.setText(m.chartName());m.plot.invalidate();m.expand(true);return true;});
  }
  public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo n){
   super.onInitializeAccessibilityNodeInfo(n);n.setClassName("android.widget.Switch");n.setCheckable(true);n.setChecked(on);
  }
  void bind(Sample s){
   boolean active=s.present[i]&&!s.inferred;
   band=s.present[i]?(s.band[i].isEmpty()?"—":s.band[i]):"";
   level=Double.isNaN(s.db[i])?"":Sample.num(s.db[i])+" dBm";
   frequency=Readout.field(s,2,i).replace("‎","").trim();
   if(!s.present[i]||frequency.equals("—"))frequency="";
   setContentDescription((i==0?"4G ":"5G ")+(active?"متصل ":s.inferred?"تقديري ":"غير متصل ")+band+" "+level+" "+frequency);
   if(on!=active){on=active;setSelected(on);setAlpha(.72f);animate().alpha(1).setDuration(220).start();}
   invalidate();
  }
  void solid(int c){p.setStyle(Paint.Style.FILL);p.setShader(null);p.setColor(c);}
  void rect(Canvas c,float l,float t,float r,float b,int... cols){
   solid(cols[0]);box.set(l,t,r,b);float radius=(r-l)/2;
   if(cols.length>1)p.setShader(new LinearGradient(l,t,r,b,cols,null,Shader.TileMode.CLAMP));
   c.drawRoundRect(box,radius,radius,p);
  }
  void label(Canvas c,String value,float y,float size,int col,boolean bold){
   solid(col);p.setTypeface(bold?Typeface.DEFAULT_BOLD:Typeface.DEFAULT);p.setTextAlign(Paint.Align.CENTER);
   p.setTextSize(size);if(p.measureText(value)>114)p.setTextSize(size*114/p.measureText(value));
   c.drawText(value,80,y,p);
  }
  protected void onDraw(Canvas c){
   super.onDraw(c);
   float scale=Math.min(getWidth()/160f,getHeight()/344f);
   if(scale<=0)return;
   c.save();c.translate((getWidth()-160*scale)/2,(getHeight()-344*scale)/2);c.scale(scale,scale);
   for(int j=8;j>0;j--)rect(c,9-j,13-j,151+j,337+j,0x083a1d0e);
   rect(c,6,3,154,334,0xff855235,0xfffffefa,0xffab6a40,0xffffe6ce,0xff8d5531);
   rect(c,8,5,152,331,0xffffffff,0xffb8977e,0xfffff8ea,0xff724025);
   rect(c,11,8,149,329,0xff613821,0xffe8bf9e,0xff6c402b);
   rect(c,13,10,147,327,on?(i==0?0xffb94700:0xffbe4118):0xff887c73,on?(i==0?0xffff9900:0xffff804c):0xffc7bdb6,on?0xffffdf99:0xffe7ded6);
   int power=on?0xffffffff:0xff64574d;
   solid(power);p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeWidth(4);
   box.set(65,40,95,70);c.drawArc(box,-56,292,false,p);c.drawLine(80,35,80,52,p);
   float top=(on?88:24)+(isPressed()?4:0);
   float base=on?318:257;
   rect(c,13,top+4,147,base+6,0x7451220c);
   rect(c,13,top,147,base,0xfffffcf7,0xffd8bda7,0xfff9e9da,0xff956c4d);
   rect(c,15,top+2,145,base-4,0xfffffdfb,0xfff2e4d9,0xfffffaf5,0xffe7d4c4);
   float y=top+61;
   label(c,i==0?"4G":"5G",y,38,0xff321e17,true);
   label(c,band,y+32,25,0xff432920,true);
   label(c,level,y+59,16,0xff4e3328,true);
   label(c,frequency,y+82,14,0xff64493b,false);
   for(int j=0;j<3;j++){
    float h=top+159+j*6;
    rect(c,51,h,109,h+3,0xffc8ad99,0xfffffdf7);
   }
   solid(on?0xffff9700:0xff9c8879);c.drawCircle(80,base-24,5,p);
   if(on){solid(0xfffff6b9);c.drawCircle(80,base-24,2.8f,p);}
   else label(c,"غير نشط",299,15,0xff463329,true);
   if(isFocused()){solid(0xff863908);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2);box.set(3,1,157,338);c.drawRoundRect(box,77,77,p);}
   c.restore();
  }
 }
}
