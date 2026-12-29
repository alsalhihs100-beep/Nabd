package local.mc;
import java.util.*;
import org.json.JSONObject;
import org.junit.Test;
import static org.junit.Assert.*;
public class AggregationTest{
 static class Modem extends Router{
  String mode="Only_LTE",lte="4",nr="41";
  ArrayList<String> writes=new ArrayList<>();
  JSONObject settings(String names)throws Exception{
   return new JSONObject().put("net_select",mode).put("lte_band_lock",lte)
     .put("nr5g_nsa_band_lock",nr).put("nr5g_sa_band_lock",nr)
     .put("wa_inner_version","v").put("cr_version","v").put("RD","r");
  }
  JSONObject request(String method,String form)throws Exception{
   Map<String,String> fields=new HashMap<>();
   for(String pair:form.split("&")){
    String[] kv=pair.split("=",2);fields.put(kv[0],java.net.URLDecoder.decode(kv[1],"UTF-8"));
   }
   writes.add(fields.get("goformId"));
   if(fields.containsKey("BearerPreference")){
    mode=fields.get("BearerPreference");lte="1";nr="1";
   }else if(fields.containsKey("lte_band_mask"))lte=fields.get("lte_band_mask");
   else nr=fields.get("nr5g_band_mask");
   return new JSONObject().put("result","success");
  }
 }
 @Test public void sixBandsPersistAfterModeReset()throws Exception{
  Modem r=new Modem();Plan plan=Plan.choice(4,Arrays.asList(1,3,8,40),Arrays.asList(41,78));
  assertTrue(plan.execute(r,Bands.read(r),()->{}).startsWith("تم التحقق"));
  assertEquals(Arrays.asList(1,3,8,40),Bands.numbers(1,r.lte));
  assertEquals("41,78",r.nr);assertEquals(3,r.writes.size());
  assertEquals("SET_BEARER_PREFERENCE",r.writes.get(0));
  assertFalse(new Plan(plan.want[0],Bands.encode(1,Arrays.asList(3)),plan.want[2]).matches(Bands.read(r)));
 }
 @Test public void singleGenerationAndPartialDualPlansSurviveReset()throws Exception{
  for(int index:new int[]{3,5,4}){
   Modem r=new Modem();r.mode="WL_AND_5G";
   Plan plan=Plan.choice(index,Arrays.asList(3,8),Arrays.asList(41,78));
   if(index==4)plan=new Plan(plan.want[0],plan.want[1],"");
   assertTrue(plan.execute(r,Bands.read(r),()->{}).startsWith("تم التحقق"));
   assertEquals("SET_BEARER_PREFERENCE",r.writes.get(0));
   assertEquals(2,r.writes.size());
   assertTrue(plan.matches(Bands.read(r)));
  }
 }
 @Test public void extraCarriers()throws Exception{
  JSONObject j=new JSONObject().put("network_type","ENDC").put("wan_active_band","B3").put("nr5g_action_band","n78")
    .put("lte_multi_ca_scell_info","1,12,0,1,300,20;2,12,0,8,3700,10;3,12,0,40,39000,20;4,12,0,0,0,0;");
  Observed o=new Observed();o.accept(new Sample(j));
  assertEquals("[B3, n78]",o.live.toString());assertEquals("[B1, B8, B40]",o.extra.toString());
  o.accept(new Sample(j.put("wan_lte_ca","ca_activated")));
  assertEquals("[B3, B1, B8, B40, n78]",o.live.toString());
  o.accept(new Sample(j.put("wan_lte_ca","ca_deactivated")));
  assertEquals(2,o.live.size());assertTrue(o.extra.isEmpty());
 }
}
