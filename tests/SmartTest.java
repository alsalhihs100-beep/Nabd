package local.mc;
import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;
public class SmartTest {
 @Test public void mixedSelection(){
  Plan p=Smart.pick(Arrays.asList(1,3,8,40),Arrays.asList(41,78));
  assertTrue(Smart.usable(p,Arrays.asList("B3","n78")));
  assertFalse(Smart.usable(p,Arrays.asList("B3","n77")));
  assertFalse(Smart.usable(p,Arrays.asList("B20","n78")));
  assertFalse(Smart.usable(p,Collections.emptyList()));
  assertTrue(Smart.usable(Smart.pick(Arrays.asList(1,3),Collections.emptyList()),Arrays.asList("B3")));
 }
 @Test public void cancelBeforeWriting()throws Exception{
  AggregationTest.Modem r=new AggregationTest.Modem(){
   org.json.JSONObject read()throws Exception{return new org.json.JSONObject();}
  };
  Smart s=new Smart(r,m->{},p->{throw new AssertionError();});s.cancel();
  assertTrue(s.run(null,null).contains("أُلغي"));assertTrue(r.writes.isEmpty());
 }

 static class Fake extends Smart {
  @Override boolean verified(){return true;}
  boolean reject,slow;
  Fake(){
   super(new AggregationTest.Modem(),m->{},p->{});
   original=current=new Plan("Only_LTE",Bands.norm(1,"4"),"41");
   fullScan=true;lte.add(3);lte.add(8);
  }
  @Override boolean set(Plan p){
   if(reject&&p.codes().contains("B8"))return false;
   current=p;return true;
  }
  @Override void observe(){
   observed.live.clear();
   observed.live.add(current.codes().contains("B8")?"B8":"B3");
  }
  @Override boolean connected(Plan p){observe();return true;}
  @Override double speed(){
   if(current==original)return 10;
   if(slow&&measured>=3)return 4;
   return current.codes().equals("B8")?35:12;
  }
 }
 @Test public void retainSupportedSelection()throws Exception{
  Fake f=new Fake();f.reject=true;
  f.manual(Smart.pick(Arrays.asList(3,8),Collections.emptyList()));
  assertEquals("B3",f.result.codes());
 }
 @Test public void repeatBeforeCommitting()throws Exception{
  Fake f=new Fake();f.scan();assertEquals("B8",f.result.codes());
  Fake slow=new Fake();slow.slow=true;slow.scan();assertTrue(slow.result==slow.original);
 }

 @Test public void nsaFallbackKeepsLteMask()throws Exception{
  String mask=Bands.encode(1,Arrays.asList(1,3,8,40));
  Fake f=new Fake(){
   @Override boolean set(Plan p){
    assertEquals("LTE_AND_5G",p.want[0]);assertEquals(mask,p.want[1]);
    if(p.codes().contains("n1"))return false;
    current=p;return true;
   }
  };
  Plan sa=Smart.pick(Collections.emptyList(),Arrays.asList(1,78));
  f.manual(sa.anchored(mask));
  assertEquals("Only_5G",sa.want[0]);
  assertEquals("78",f.result.want[2]);assertEquals(mask,f.result.want[1]);
 }

 static class Idle extends Smart{
  int waitMs,writes,reads;
  Idle(){super(null,m->{},p->{});}
  @Override void waitForRadio(int ms){waitMs+=ms;}
  @Override boolean set(Plan p){writes++;return true;}
  @Override void radioSample(){observe();}
  @Override void observe(){reads++;observed.live.clear();observed.live.add("B3");}
 }
 @Test public void idleNsaKeepsAllNineWithoutSequentialRetries()throws Exception{
  Idle f=new Idle();
  Plan p=Smart.pick(Arrays.asList(3),Arrays.asList(1,3,8,20,28,40,41,77,78));
  f.manual(p);
  assertEquals(1,f.writes);assertTrue(f.pendingNR);assertEquals(1200,f.waitMs);
  assertEquals("1,3,8,20,28,40,41,77,78",f.result.want[2]);
 }
 @Test public void dualConfirmedEarly()throws Exception{
  Idle f=new Idle(){@Override void observe(){super.observe();observed.live.add("n78");}};
  f.manual(Smart.pick(Arrays.asList(3),Arrays.asList(78)));
  assertFalse(f.pendingNR);assertEquals(400,f.waitMs);
 }
 @Test public void noFalseServiceOnWrongAnchor()throws Exception{
  Idle f=new Idle();
  assertFalse(f.connected(Smart.pick(Arrays.asList(8),Arrays.asList(78))));
  assertFalse(f.pendingNR);
 }
}
