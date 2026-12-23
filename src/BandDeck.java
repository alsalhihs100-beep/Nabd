package local.mc;

import android.graphics.*;
import android.view.*;
import android.widget.*;

final class BandDeck extends LinearLayout{
 final Main m;
 final Tile[] tiles=new Tile[2];
 final TextView link;
 BandDeck(Main m){
  super(m);this.m=m;
  setGravity(Gravity.CENTER);setLayoutDirection(LAYOUT_DIRECTION_LTR);
  addView(tiles[0]=new Tile(0),new LayoutParams(0,-1,1));
  link=new TextView(m);link.setGravity(Gravity.CENTER);link.setTextColor(m.mint);link.setTextSize(21);
  link.setContentDescription("ضبط الدمج");link.setOnClickListener(v->m.openRadio(4));
  addView(link,new LayoutParams(m.d(24),m.d(52)));
  addView(tiles[1]=new Tile(1),new LayoutParams(0,-1,1));
 }
 @Override public void setEnabled(boolean enabled){
  super.setEnabled(enabled);
  if(link!=null)link.setEnabled(enabled);
  if(tiles!=null)for(Tile tile:tiles)if(tile!=null)tile.setEnabled(enabled);
 }
 void show(Sample s){
  link.setText(s.present[0]&&s.present[1]?"＋":"↔");
  for(Tile t:tiles)t.bind(s);
 }
 final class Tile extends LinearLayout{
  final int i;final TextView title,band,freq,level;
  final Art.Meter bars;
  Tile(int k){
   super(BandDeck.this.m);i=k;setOrientation(VERTICAL);setGravity(Gravity.CENTER);
   setPadding(m.d(11),m.d(10),m.d(11),m.d(10));
   title=m.mid(this,k==0?"4G":"5G",14,m.white);
   band=m.mid(this,"—",32,m.white);band.setTypeface(Typeface.DEFAULT_BOLD);
   freq=m.mid(this,"",13,m.white);
   bars=new Art.Meter(m,k);m.slot(this,bars,m.d(7),m.d(0));
   level=m.mid(this,"",15,m.white);
   for(TextView v:new TextView[]{band,title,freq,level}){
    v.setSingleLine();v.setPadding(0,m.d(2),0,m.d(2));
    v.setAutoSizeTextTypeUniformWithConfiguration(10,v==band?34:v==freq?14:16,1,android.util.TypedValue.COMPLEX_UNIT_SP);
   }
   setFocusable(true);
   setOnClickListener(v->{performHapticFeedback(1);m.toggleRadio(i);});
   setOnLongClickListener(v->{m.plot.filter=i;m.chartTitle.setText(m.chartName());m.plot.invalidate();m.expand(true);return true;});
  }
  void bind(Sample s){
   boolean present=s.present[i],verified=present&&!s.inferred;
   int color=m.white;
   title.setText((i==0?"4G":"5G")+(verified?"   ✓":present?"   ?":"   +"));
   band.setText(present?Readout.field(s,0,i):"—");
   freq.setText(present?Readout.field(s,2,i):"غير نشط");
   level.setText(present?Readout.field(s,1,i):"");
   title.setTextColor(color);band.setTextColor(present?color:m.sub);bars.show(s.db[i]);
   if(!present)setBackground(m.glass(Glass.KEY,0,20));
   else if(!(getBackground() instanceof Lens))setBackground(new Lens());
   bars.setVisibility(GONE);
   band.setTypeface(Typeface.create("sans-serif-black",Typeface.ITALIC));
   level.setTypeface(Typeface.DEFAULT_BOLD);
   setSelected(verified);
   setContentDescription(title.getText()+" "+band.getText()+" "+freq.getText()+" "+level.getText());
  }
 }

 static final class Lens extends android.graphics.drawable.Drawable {
  final Path path=new Path();
  final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
  Shader gradient;
  protected void onBoundsChange(Rect bounds){
   float w=bounds.width(),h=bounds.height();
   if(w<=0||h<=0)return;
   path.reset();path.moveTo(.15f*w,2);path.lineTo(.93f*w,2);
   path.quadTo(w,2,w-2,.10f*h);path.lineTo(.92f*w,.9f*h);
   path.quadTo(.91f*w,h-2,.84f*w,h-2);path.lineTo(.07f*w,h-2);
   path.quadTo(2,h-2,2,.9f*h);path.lineTo(.08f*w,.1f*h);
   path.quadTo(.09f*w,2,.15f*w,2);path.close();
   gradient=new LinearGradient(0,0,w,h,new int[]{0xfffff6da,0xffffbd53,0xffffe2a2,0xffff9d1b,0xffffce79},new float[]{0,.38f,.4f,.82f,1},Shader.TileMode.CLAMP);
  }
  public void draw(Canvas canvas){
   pen.setShader(gradient);pen.setStyle(Paint.Style.FILL);canvas.drawPath(path,pen);
   pen.setShader(null);pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(3);pen.setColor(0xffed8200);canvas.drawPath(path,pen);
   canvas.save();canvas.scale(.976f,.968f,getBounds().exactCenterX(),getBounds().exactCenterY());
   pen.setColor(0xcaffffff);pen.setStrokeWidth(2);canvas.drawPath(path,pen);canvas.restore();
  }
  public int getOpacity(){return PixelFormat.TRANSLUCENT;}
  public void setAlpha(int a){pen.setAlpha(a);invalidateSelf();}
  public void setColorFilter(ColorFilter f){pen.setColorFilter(f);invalidateSelf();}
 }
}
