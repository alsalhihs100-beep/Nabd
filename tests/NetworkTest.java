package local.mc;
import org.json.JSONObject;
public class NetworkTest {
 @org.junit.Test public void staleMeasurements() throws Exception {
  JSONObject x=new JSONObject().put("lte_ca_pcell_band","B3").put("lte_rsrp",-88).put("nr5g_action_band","n78");
  for(String code:new String[]{"DISCONNECTED","NO_SIGNAL","NO_SERVICE"}){
   Sample s=new Sample(x.put("network_type",code));
   assert !s.present[0]&&!s.present[1]&&!s.inferred;
  }
  assert "الجيل الثاني".equals(Readout.lead(new Sample(x.put("network_type","GERAN"))));
  assert "الجيل الثالث".equals(Readout.lead(new Sample(x.put("network_type","UTRAN"))));
 }
 @org.junit.Test public void transitions() throws Exception {
  JSONObject x=new JSONObject().put("network_type","LTE").put("wan_active_band","n78").put("lte_ca_pcell_band","B3");
  Sample s=new Sample(x);
  assert "B3".equals(s.band[0]);
  String mode="LTE_AND_5G";
  assert !new ScreenState(mode,mode,s).verified;
  assert !new ScreenState("AUTO","AUTO",new Sample(x.put("network_type","SEARCHING"))).verified;
  assert !new ScreenState(mode,mode,new Sample(x.put("network_type",""))).verified;
  assert new ScreenState(mode,mode,new Sample(x.put("network_type","ENDC"))).verified;
  assert new Sample(x.put("network_type","SA_NR").put("nr5g_action_band","B3")).band[1].isEmpty();
 }
}
