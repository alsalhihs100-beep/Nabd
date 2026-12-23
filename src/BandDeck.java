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
  addView(link,new LayoutParams(m.d(40),m.d(52)));
  addView(tiles[1]=new Tile(1),new LayoutParams(0,-1,1));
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
   setPadding(m.d(7),m.d(10),m.d(7),m.d(10));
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
   int color=Art.C[i];
   title.setText((i==0?"4G":"5G")+(verified?"   ✓":present?"   ?":"   +"));
   band.setText(present?Readout.field(s,0,i):"—");
   freq.setText(present?Readout.field(s,2,i):"غير نشط");
   level.setText(present?Readout.field(s,1,i):"");
   title.setTextColor(color);band.setTextColor(present?color:m.sub);bars.show(s.db[i]);
   setBackground(m.shape(!present?0xffffffff:i==0?0xffede3ff:0xffd9f4ff,!present?0xffeeeff5:i==0?0xffd5bfff:0xffb7dcff,25));
   setSelected(verified);
   setContentDescription(title.getText()+" "+band.getText()+" "+freq.getText()+" "+level.getText());
  }
 }
}
