package local.mc;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import android.graphics.*;
import android.view.View;
import android.view.MotionEvent;
import org.json.JSONObject;
import java.io.*;
@RunWith(RobolectricTestRunner.class)
@Config(sdk=34,qualifiers="ar-rSA")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class HomeTest {
 private void choose(AmberHome h,int gen,int band){
  h.buttons[gen-2].performClick();
  org.junit.Assert.assertEquals(gen,h.picker);
  h.picks[h.list.indexOf(band)].performClick();h.accept.performClick();
 }
 private void swipe(View slider,float dest){
  for(int act:new int[]{MotionEvent.ACTION_DOWN,MotionEvent.ACTION_MOVE,MotionEvent.ACTION_UP}){
   MotionEvent e=MotionEvent.obtain(0,15,act,slider.getWidth()*(act==0?.91f:dest),slider.getHeight()/2f,0);
   slider.dispatchTouchEvent(e);e.recycle();
  }
 }
 Sample reading(String op,String b,String n)throws Exception{
  return new Sample(new JSONObject().put("rmcc","420").put("rmnc",op).put("network_type",n.isEmpty()?"LTE":"ENDC").put("wan_active_band",b).put("nr5g_action_band",n));
 }
 @Test public void networks()throws Exception{
  Observed o=new Observed();
  o.accept(reading("01","B8","n78"));o.accept(reading("1","B3",""));
  org.junit.Assert.assertEquals("[B3]",o.live.toString());
  org.junit.Assert.assertEquals(3,o.seen.size());
  o.accept(reading("04","B1",""));
  org.junit.Assert.assertEquals("[B1]",o.seen.toString());
  o.accept(reading("","B3",""));o.accept(reading("","B8",""));
  org.junit.Assert.assertEquals("[B8]",o.seen.toString());
 }
 @Test public void gesture()throws Exception{
  Plan[] calls={null};
  AmberHome h=new AmberHome(RuntimeEnvironment.getApplication(),new AmberHome.Host(){
   public void menu(){}public void details(){}
   public void apply(Plan p){calls[0]=p;}
  });
  h.layout(0,0,400,740);h.update(reading("01","B8","n78"),"",true);
  choose(h,4,8);choose(h,5,78);swipe(h.slide,.5f);org.junit.Assert.assertNull(calls[0]);
  swipe(h.slide,.06f);org.junit.Assert.assertNotNull(calls[0]);
  org.junit.Assert.assertEquals("LTE_AND_5G",calls[0].want[0]);
  choose(h,4,8);swipe(h.slide,.06f);org.junit.Assert.assertEquals("Only_5G",calls[0].want[0]);
 }
 @Test public void legacySwipe()throws Exception{
  Plan[] calls={null};
  AmberHome h=new AmberHome(RuntimeEnvironment.getApplication(),new AmberHome.Host(){
   public void menu(){}public void details(){}public void apply(Plan p){calls[0]=p;}
  });
  h.layout(0,0,400,740);h.update(reading("01","B3","n78"),"",true);
  choose(h,4,3);choose(h,5,78);
  for(int i=0;i<2;i++){
   h.buttons[i].performClick();swipe(h.slide,.04f);
   org.junit.Assert.assertArrayEquals(new String[]{i==0?"Only_GSM":"Only_WCDMA","",""},calls[0].want);
   org.junit.Assert.assertEquals("B3 + n78",h.liveText());
  }
 }
 @Test public void portrait() throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();
  AmberHome h=a.amber;
  a.visible=a.active=true;a.loginPage.setVisibility(8);a.go(0);
  JSONObject j=new JSONObject().put("network_type","ENDC").put("wan_active_band","B3").put("nr5g_action_band","n78").put("Z5g_rsrp","-113").put("lte_rsrp","-96");
  a.render(reading("01","B1","n28"));
  a.render(reading("01","B8","n41"));
  j.put("rmcc","420").put("rmnc","01");
  a.render(new Sample(j));
  choose(h,4,8);choose(h,5,78);
  org.junit.Assert.assertEquals("B8 + n78",h.combo());
  org.junit.Assert.assertEquals("B3",h.sample.band[0]);
  org.junit.Assert.assertEquals("n78",h.sample.band[1]);
  View shell=(View)h.getParent();
  shell.measure(View.MeasureSpec.makeMeasureSpec(692,1073741824),View.MeasureSpec.makeMeasureSpec(1388,1073741824));
  shell.layout(0,0,692,1388);
  org.junit.Assert.assertEquals(1388,h.getHeight());
  Bitmap b=Bitmap.createBitmap(692,1388,Bitmap.Config.ARGB_8888);shell.draw(new Canvas(b));
  File out=new File("build/preview/home.png");out.getParentFile().mkdirs();
  try(FileOutputStream stream=new FileOutputStream(out)){b.compress(Bitmap.CompressFormat.PNG,100,stream);}
  h.record(Plan.choice(4,java.util.Arrays.asList(1,3,8,40),java.util.Arrays.asList(41,78)));
  h.clear();
  j.put("wan_lte_ca","ca_activated").put("lte_multi_ca_scell_info","1,12,0,1,300,20;2,12,0,8,3700,10;3,12,0,40,39000,20;");
  a.render(new Sample(j));shell.draw(new Canvas(b));
  try(FileOutputStream stream=new FileOutputStream("build/preview/multi.png")){b.compress(Bitmap.CompressFormat.PNG,100,stream);}
  j.put("wan_lte_ca","ca_deactivated");a.render(new Sample(j));
  choose(h,4,8);choose(h,5,78);
  h.buttons[2].performClick();
  org.junit.Assert.assertTrue(h.list.contains(28));
  shell.measure(View.MeasureSpec.makeMeasureSpec(692,1073741824),View.MeasureSpec.makeMeasureSpec(1388,1073741824));
  shell.layout(0,0,692,1388);shell.draw(new Canvas(b));
  try(FileOutputStream stream=new FileOutputStream("build/preview/lte.png")){b.compress(Bitmap.CompressFormat.PNG,100,stream);}
  h.picks[0].performClick();a.onBackPressed();
  org.junit.Assert.assertEquals("B8 + n78",h.combo());
  h.getChildAt(0).performClick();org.junit.Assert.assertTrue(h.menuVisible);
  shell.measure(View.MeasureSpec.makeMeasureSpec(692,1073741824),View.MeasureSpec.makeMeasureSpec(1388,1073741824));
  shell.layout(0,0,692,1388);
  shell.draw(new Canvas(b));
  try(FileOutputStream stream=new FileOutputStream("build/preview/menu.png")){b.compress(Bitmap.CompressFormat.PNG,100,stream);}
  a.onBackPressed();org.junit.Assert.assertFalse(h.menuVisible);
  org.junit.Assert.assertEquals("B8 + n78",h.combo());
  org.junit.Assert.assertEquals("B3 + n78",h.liveText());
  h.getChildAt(2).performClick();org.junit.Assert.assertEquals("",h.liveText());
  h.update(new Sample(j),"",true);org.junit.Assert.assertEquals("B3 + n78",h.liveText());
  h.update(reading("04","B8",""),"",true);
  org.junit.Assert.assertTrue(h.combo().isEmpty());
  for(int i=0;i<2;i++){
   h.buttons[i].performClick();
   org.junit.Assert.assertEquals(0,h.picker);
   org.junit.Assert.assertEquals((i+2)+"G",h.combo());
   shell.draw(new Canvas(b));
   try(FileOutputStream stream=new FileOutputStream("build/preview/"+(i+2)+"G.png")){b.compress(Bitmap.CompressFormat.PNG,100,stream);}
  }
  h.buttons[1].performClick();
  org.junit.Assert.assertFalse(h.ready());
  h.clear();org.junit.Assert.assertFalse(h.ready());
  a.clearScreen("…");org.junit.Assert.assertNull(h.sample);
 }
}
