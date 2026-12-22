package local.mc;
import org.json.JSONObject;
public class NetworkTest {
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
