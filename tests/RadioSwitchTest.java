package local.mc;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
public class RadioSwitchTest {
 @Test public void toggles(){
  assertEquals(5,RadioSwitch.target(true,true,0));
  assertEquals(3,RadioSwitch.target(true,true,1));
  assertEquals(4,RadioSwitch.target(true,false,1));
  assertEquals(4,RadioSwitch.target(false,true,0));
  assertEquals(-1,RadioSwitch.target(true,false,0));
  assertEquals(-1,RadioSwitch.target(false,true,1));
 }
}
