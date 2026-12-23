package local.mc;
import org.junit.Test;
import static org.junit.Assert.*;
public class SlideRuleTest {
 @Test public void requireFullSlide(){
  assertFalse(SlideRule.completed(SlideRule.progress(24,320,48),20,48));
  assertFalse(SlideRule.completed(SlideRule.progress(210,320,48),20,48));
  assertTrue(SlideRule.completed(SlideRule.progress(294,320,48),20,48));
  assertFalse(SlideRule.completed(1,-1,48));
  assertFalse(SlideRule.completed(1,49,48));
 }
}
