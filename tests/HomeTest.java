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
 private void swipe(View slider,float dest){
  for(int act:new int[]{MotionEvent.ACTION_DOWN,MotionEvent.ACTION_MOVE,MotionEvent.ACTION_UP}){
   MotionEvent e=MotionEvent.obtain(0,15,act,slider.getWidth()*(act==0?.91f:dest),slider.getHeight()/2f,0);
   slider.dispatchTouchEvent(e);e.recycle();
  }
 }
 @Test public void gesture(){
  Plan[] calls={null};
  AmberHome h=new AmberHome(RuntimeEnvironment.getApplication(),new AmberHome.Host(){
   public void menu(){}public void details(){}
   public void apply(Plan p){calls[0]=p;}
  });
  h.layout(0,0,400,740);h.update(null,"",true);
  h.toggle(2);h.toggle(5);swipe(h.slide,.5f);org.junit.Assert.assertNull(calls[0]);
  swipe(h.slide,.06f);org.junit.Assert.assertNotNull(calls[0]);
  org.junit.Assert.assertEquals("LTE_AND_5G",calls[0].want[0]);
  h.toggle(2);swipe(h.slide,.06f);org.junit.Assert.assertEquals("Only_5G",calls[0].want[0]);
 }
 @Test public void portrait() throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();
  AmberHome h=a.amber;
  a.visible=a.active=true;a.loginPage.setVisibility(8);a.go(0);
  JSONObject j=new JSONObject().put("network_type","ENDC").put("wan_active_band","B3").put("nr5g_action_band","n78").put("Z5g_rsrp","-113").put("lte_rsrp","-96");
  a.render(new Sample(j));
  h.buttons[2].performClick();h.buttons[5].performClick();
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
  h.getChildAt(0).performClick();org.junit.Assert.assertTrue(h.menuVisible);
  shell.measure(View.MeasureSpec.makeMeasureSpec(692,1073741824),View.MeasureSpec.makeMeasureSpec(1388,1073741824));
  shell.layout(0,0,692,1388);
  shell.draw(new Canvas(b));
  try(FileOutputStream stream=new FileOutputStream("build/preview/menu.png")){b.compress(Bitmap.CompressFormat.PNG,100,stream);}
  a.onBackPressed();org.junit.Assert.assertFalse(h.menuVisible);
  org.junit.Assert.assertEquals("B8 + n78",h.combo());
  h.clear();org.junit.Assert.assertFalse(h.ready());
  a.clearScreen("…");org.junit.Assert.assertNull(h.sample);
 }
}
